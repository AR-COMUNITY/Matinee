package my.id.arifzyn.matinee.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.download.data.DownloadCache
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.download.data.VideoDownload

sealed interface DownloadsUiState {
    data object Loading : DownloadsUiState
    data object Failed : DownloadsUiState
    data class Ready(
        val downloads: List<VideoDownload>,
        val usedBytes: Long,
        val freeBytes: Long,
        val wifiOnly: Boolean,
    ) : DownloadsUiState
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val repository: DownloadRepository,
    private val cache: DownloadCache,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DownloadsUiState> = attempt.flatMapLatest {
        combine(repository.downloads.map(::withStorage), repository.wifiOnly) { ready, wifiOnly ->
            ready.copy(wifiOnly = wifiOnly) as DownloadsUiState
        }.catch { if (it is IOException) emit(DownloadsUiState.Failed) else throw it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadsUiState.Loading)

    fun pause(download: VideoDownload) = repository.pause(download.id)

    fun resume(download: VideoDownload) = repository.resume(download.id)

    fun retry(download: VideoDownload) {
        viewModelScope.launch { repository.retry(download.id) }
    }

    fun delete(download: VideoDownload) = repository.delete(download.id)

    fun setWifiOnly(on: Boolean) {
        viewModelScope.launch { repository.setWifiOnly(on) }
    }

    fun reload() = attempt.update { it + 1 }

    private suspend fun withStorage(downloads: List<VideoDownload>) = withContext(Dispatchers.IO) {
        DownloadsUiState.Ready(downloads, cache.usedBytes(), cache.freeBytes, wifiOnly = true)
    }
}
