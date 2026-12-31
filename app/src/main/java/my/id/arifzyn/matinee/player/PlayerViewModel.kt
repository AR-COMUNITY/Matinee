package my.id.arifzyn.matinee.player

import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.network.NetworkMonitor
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlayQueue
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.toBundle
import my.id.arifzyn.matinee.core.playback.toPlayableItem

data class PlayerUiState(
    val title: String = "",
    val playback: PlaybackState = PlaybackState(),
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val connection: PlaybackConnection,
    private val externalVideos: ExternalVideoResolver,
    private val playQueue: PlayQueue,
    private val network: NetworkMonitor,
) : ViewModel() {

    private var queue: List<PlayableItem> = emptyList()
    private val current = MutableStateFlow<PlayableItem?>(null)
    private var resolving: Job? = null
    private var stopped = false

    /** True once a video was requested, so a recreated activity does not ask again. */
    val isOpen: Boolean get() = current.value != null || resolving?.isActive == true

    val player: StateFlow<Player?> = connection.player

    val uiState: StateFlow<PlayerUiState> = combine(current, connection.state) { item, playback ->
        PlayerUiState(title = item?.title.orEmpty(), playback = playback)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerUiState())

    init {
        followQueue()
        resumeWhenConnectionReturns()
    }

    fun openExternal(uri: Uri) {
        resolving?.cancel()
        resolving = viewModelScope.launch { load(externalVideos.resolve(uri), queue = null) }
    }

    /** Plays [item], together with the list it was picked from when there is one. */
    fun open(item: PlayableItem) = load(item, queue = playQueue.items)

    private fun load(requested: PlayableItem, queue: List<PlayableItem>?) {
        // A saved spot means the system closed the app, so come back to the same place, paused.
        val restored = takeSavedSpot()
        val item = restored?.item ?: requested
        this.queue = queue?.takeIf { items -> items.any { it.id == item.id } } ?: listOf(item)
        current.value = item
        connection.open(
            item = item,
            queue = this.queue,
            positionMs = restored?.positionMs ?: item.startPositionMs,
            playWhenReady = restored == null && !stopped,
        )
    }

    /** Forgets the restored spot, because a different video was asked for. */
    fun onNewRequest() {
        takeSavedSpot()
    }

    fun onStart() {
        stopped = false
        val item = current.value ?: return
        val saved = takeSavedSpot()
        // Another player screen, or the system, may have replaced what was loaded.
        if (!connection.isCurrent(item)) {
            connection.open(item, queue, saved?.positionMs ?: item.startPositionMs, playWhenReady = false)
        }
    }

    fun onStop() {
        stopped = true
        val item = current.value ?: return
        if (connection.isCurrent(item)) {
            savedState[KEY_ITEM] = item.toBundle()
            savedState[KEY_POSITION] = connection.state.value.positionMs
            connection.pause()
        }
    }

    fun previous() = connection.previous()

    fun next() = connection.next()

    fun togglePlay() = connection.togglePlay()

    fun skipBack() = connection.skipBack()

    fun skipForward() = connection.skipForward()

    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)

    fun retry() {
        val item = current.value ?: return
        if (connection.isCurrent(item)) connection.retry() else connection.open(item, queue)
    }

    override fun onCleared() {
        current.value?.let { if (connection.isCurrent(it)) connection.stop() }
        connection.release()
    }

    /** The player moves through the queue by itself, so the title follows it. */
    private fun followQueue() {
        viewModelScope.launch {
            connection.state.map { it.itemId }.distinctUntilChanged().collect { id ->
                queue.find { it.id == id }?.let { current.value = it }
            }
        }
    }

    private fun takeSavedSpot(): Spot? {
        val item = savedState.remove<Bundle>(KEY_ITEM)?.toPlayableItem()
        val position = savedState.remove<Long>(KEY_POSITION)
        return if (item != null && position != null) Spot(item, position) else null
    }

    private fun resumeWhenConnectionReturns() {
        viewModelScope.launch {
            connection.state
                .map { it.error == PlaybackError.NoConnection }
                .distinctUntilChanged()
                .collectLatest { failed ->
                    // While the phone is online the server is the problem, and only the user retries.
                    if (failed && !network.isOnline) {
                        network.awaitOnline()
                        connection.retry()
                    }
                }
        }
    }

    private class Spot(val item: PlayableItem, val positionMs: Long)

    private companion object {
        const val KEY_ITEM = "item"
        const val KEY_POSITION = "position"
    }
}
