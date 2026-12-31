package my.id.arifzyn.matinee.library.data

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface VideosResult {
    data object Loading : VideosResult
    data object Failed : VideosResult
    data class Loaded(val videos: List<Video>) : VideosResult
}

@Singleton
class VideoRepository @Inject constructor(private val mediaStore: MediaStoreVideos) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshes = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** One shared list for every screen. Collect it only once access was granted. */
    @OptIn(FlowPreview::class)
    val videos: StateFlow<VideosResult> =
        // A download or a camera recording reports many changes in a row.
        merge(refreshes, mediaStore.changes().debounce(CHANGE_DELAY_MS))
            .onStart { emit(Unit) }
            .conflate()
            .map { load() }
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_DELAY_MS), VideosResult.Loading)

    /** Reads again. MediaStore does not announce changes to what this app may see. */
    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    private fun load(): VideosResult = try {
        VideosResult.Loaded(mediaStore.query())
    } catch (_: IOException) {
        VideosResult.Failed
    } catch (_: RuntimeException) {
        // The provider runs in another process and can fail in many ways. Retry covers them.
        VideosResult.Failed
    }

    private companion object {
        const val CHANGE_DELAY_MS = 300L
        const val STOP_DELAY_MS = 5_000L
    }
}
