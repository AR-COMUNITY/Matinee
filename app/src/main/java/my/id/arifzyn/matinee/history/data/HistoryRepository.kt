package my.id.arifzyn.matinee.history.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.sqlite.SQLiteException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.core.playback.PlayableItem

@Singleton
class HistoryRepository @Inject constructor(
    private val dao: HistoryDao,
    private val store: DataStore<Preferences>,
) {
    // Outlives the player screen, because the last position is saved while it closes.
    private val worker = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + worker)

    /** Keeps the positions in the order they were recorded. */
    private val saving = Mutex()

    val videos: Flow<List<WatchedVideo>> = dao.all()

    /** Several, because the latest one may no longer exist. */
    val unfinished: Flow<List<WatchedVideo>> = dao.unfinished(UNFINISHED_LIMIT)

    /** While paused nothing is written. What is already there can still be continued. */
    val paused: Flow<Boolean> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PAUSED] == true }
        .distinctUntilChanged()

    suspend fun setPaused(paused: Boolean) {
        store.edit { it[PAUSED] = paused }
    }

    /** [durationMs] is null for live streams. Returns at once and saves in the background. */
    fun record(item: PlayableItem, positionMs: Long, durationMs: Long?, ended: Boolean) {
        val finished = durationMs != null && (ended || isFinished(positionMs, durationMs))
        val video = WatchedVideo(
            id = item.id,
            title = item.title,
            uri = item.uri.toString(),
            type = item.sourceType,
            headers = item.headers,
            positionMs = if (finished) 0 else resumePosition(positionMs, durationMs),
            durationMs = durationMs,
            finished = finished,
            watchedAtMs = System.currentTimeMillis(),
        )
        scope.launch {
            saving.withLock {
                try {
                    if (!paused.first()) dao.save(video)
                } catch (_: SQLiteException) {
                    // Most likely a full disk. Playback matters more than the history.
                }
            }
        }
    }

    /** Where to continue [id], or zero. */
    suspend fun positionOf(id: String): Long = withContext(worker) {
        saving.withLock {
            try {
                dao.position(id) ?: 0
            } catch (_: SQLiteException) {
                0
            }
        }
    }

    suspend fun delete(id: String) = saving.withLock { dao.delete(id) }

    suspend fun clear() = saving.withLock { dao.clear() }

    private companion object {
        const val UNFINISHED_LIMIT = 10
        val PAUSED = booleanPreferencesKey("history_paused")
    }
}
