package my.id.arifzyn.matinee.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.sqlite.SQLiteException
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.backup.data.BackupContent
import my.id.arifzyn.matinee.backup.data.BackupFiles
import my.id.arifzyn.matinee.backup.data.BackupFormat
import my.id.arifzyn.matinee.backup.data.BackupReading
import my.id.arifzyn.matinee.backup.data.BackupRepository
import my.id.arifzyn.matinee.backup.data.BackupSummary
import my.id.arifzyn.matinee.backup.data.BackupTooLargeException
import my.id.arifzyn.matinee.backup.data.RestoreResult
import my.id.arifzyn.matinee.library.data.LibraryPreferences
import my.id.arifzyn.matinee.library.data.MediaAccess
import my.id.arifzyn.matinee.library.data.MediaAccessChecker
import my.id.arifzyn.matinee.library.data.VideoRepository

enum class BackupProblem { NotSaved, NotOpened, NotABackup, TooNew, NotRestored, NoPicker, DataUnreadable }

sealed interface BackupUiState {
    data object Closed : BackupUiState
    data object Working : BackupUiState
    data object NothingToSave : BackupUiState
    data class ChoosePassword(val summary: BackupSummary, val leftOut: Int) : BackupUiState
    data class Saved(val summary: BackupSummary) : BackupUiState
    data class AskPassword(val wasWrong: Boolean) : BackupUiState
    data class Review(val createdAtMs: Long, val summary: BackupSummary, val needsAccess: Boolean) : BackupUiState
    data class Restored(val result: RestoreResult, val hasFullAccess: Boolean) : BackupUiState
    data class Failed(val problem: BackupProblem) : BackupUiState
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: BackupRepository,
    private val files: BackupFiles,
    private val access: MediaAccessChecker,
    private val libraryPreferences: LibraryPreferences,
    private val videos: VideoRepository,
) : ViewModel() {

    private val state = MutableStateFlow<BackupUiState>(BackupUiState.Closed)
    val uiState: StateFlow<BackupUiState> = state.asStateFlow()

    private var job: Job? = null

    // Kept in memory only, so no link, header, or password ends up in saved instance state.
    private var toSave: BackupContent? = null
    private var password: String? = null
    private var opened: ByteArray? = null
    private var toRestore: BackupContent? = null

    fun startBackup() = work(BackupProblem.DataUnreadable) {
        val collected = repository.collect()
        val summary = collected.content.summary
        if (summary.isEmpty) {
            BackupUiState.NothingToSave
        } else {
            toSave = collected.content
            BackupUiState.ChoosePassword(summary, collected.leftOut)
        }
    }

    /** Called before the user picks a place for the file. Null leaves the file unencrypted. */
    fun setPassword(password: String?) {
        this.password = password
        state.value = BackupUiState.Closed
    }

    /** [uri] is null when the user went back. */
    fun save(uri: Uri?) {
        if (uri == null) return close()
        val content = toSave
        val password = password
        work(BackupProblem.NotSaved) {
            var complete = false
            try {
                // Android may have closed the app in the meantime. The password is gone then, and
                // writing without it would leave the file readable.
                if (content == null) throw IOException("Nothing to save")
                val bytes = withContext(Dispatchers.Default) { BackupFormat.write(content, password) }
                files.write(uri, bytes)
                complete = true
            } finally {
                if (!complete) withContext(NonCancellable) { files.delete(uri) }
            }
            forget()
            BackupUiState.Saved(checkNotNull(content).summary)
        }
    }

    fun open(uri: Uri?) {
        if (uri == null) return
        work(BackupProblem.NotOpened) {
            val bytes = files.read(uri)
            opened = bytes
            read(bytes, password = null)
        }
    }

    fun unlock(password: String) {
        val bytes = opened ?: return close()
        work(BackupProblem.NotOpened) { read(bytes, password) }
    }

    fun restore() {
        val content = toRestore ?: return close()
        work(BackupProblem.NotRestored) {
            val result = repository.restore(content)
            forget()
            BackupUiState.Restored(result, hasFullAccess = access.current() == MediaAccess.Full)
        }
    }

    /** The answer to Android's question, which the review asks when files have to be found again. */
    fun onAccessAnswered() {
        if (access.current() == MediaAccess.None) {
            viewModelScope.launch { libraryPreferences.setAccessRefused() }
        } else {
            videos.refresh()
        }
        restore()
    }

    fun pickerMissing() {
        forget()
        state.value = BackupUiState.Failed(BackupProblem.NoPicker)
    }

    fun close() {
        job?.cancel()
        forget()
        state.value = BackupUiState.Closed
    }

    private suspend fun read(bytes: ByteArray, password: String?): BackupUiState =
        when (val reading = withContext(Dispatchers.Default) { BackupFormat.read(bytes, password) }) {
            is BackupReading.Content -> {
                val content = reading.content
                toRestore = content
                if (content.summary.isEmpty) {
                    BackupUiState.Failed(BackupProblem.NotABackup)
                } else {
                    BackupUiState.Review(
                        createdAtMs = content.createdAtMs,
                        summary = content.summary,
                        needsAccess = content.hasLocalVideos && access.current() == MediaAccess.None,
                    )
                }
            }
            BackupReading.NeedsPassword -> BackupUiState.AskPassword(wasWrong = false)
            BackupReading.WrongPassword -> BackupUiState.AskPassword(wasWrong = true)
            BackupReading.NotABackup -> BackupUiState.Failed(BackupProblem.NotABackup)
            BackupReading.TooNew -> BackupUiState.Failed(BackupProblem.TooNew)
        }

    private fun work(problem: BackupProblem, block: suspend () -> BackupUiState) {
        job?.cancel()
        state.value = BackupUiState.Working
        job = viewModelScope.launch {
            state.value = try {
                block()
            } catch (_: BackupTooLargeException) {
                BackupUiState.Failed(BackupProblem.NotABackup)
            } catch (_: IOException) {
                BackupUiState.Failed(problem)
            } catch (_: SQLiteException) {
                BackupUiState.Failed(problem)
            }
        }
    }

    private fun forget() {
        toSave = null
        password = null
        opened = null
        toRestore = null
    }
}
