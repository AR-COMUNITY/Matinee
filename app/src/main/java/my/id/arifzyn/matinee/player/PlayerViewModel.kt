package my.id.arifzyn.matinee.player

import android.net.Uri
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
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState

data class PlayerUiState(
    val title: String = "",
    val playback: PlaybackState = PlaybackState(),
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val connection: PlaybackConnection,
    private val externalVideos: ExternalVideoResolver,
    private val network: NetworkMonitor,
) : ViewModel() {

    private val item = MutableStateFlow<PlayableItem?>(null)
    private var resolving: Job? = null
    private var stopped = false

    /** True once a video was requested, so a recreated activity does not ask again. */
    val isOpen: Boolean get() = item.value != null || resolving?.isActive == true

    val player: StateFlow<Player?> = connection.player

    val uiState: StateFlow<PlayerUiState> = combine(item, connection.state) { item, playback ->
        PlayerUiState(title = item?.title.orEmpty(), playback = playback)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerUiState())

    init {
        resumeWhenConnectionReturns()
    }

    fun openExternal(uri: Uri) {
        resolving?.cancel()
        resolving = viewModelScope.launch { open(externalVideos.resolve(uri)) }
    }

    fun open(newItem: PlayableItem) {
        item.value = newItem
        // A saved position means the system closed the app, so come back to the same spot, paused.
        val restored = savedState.remove<Long>(KEY_POSITION)
        connection.open(
            item = newItem,
            positionMs = restored ?: newItem.startPositionMs,
            playWhenReady = restored == null && !stopped,
        )
    }

    /** Forgets the restored position, because a different video was asked for. */
    fun onNewRequest() {
        savedState.remove<Long>(KEY_POSITION)
    }

    fun onStart() {
        stopped = false
        val current = item.value ?: return
        val position = savedState.remove<Long>(KEY_POSITION)
        // Another player screen, or the system, may have replaced what was loaded.
        if (!connection.isCurrent(current)) {
            connection.open(current, position ?: current.startPositionMs, playWhenReady = false)
        }
    }

    fun onStop() {
        stopped = true
        val current = item.value ?: return
        if (connection.isCurrent(current)) {
            savedState[KEY_POSITION] = connection.state.value.positionMs
            connection.pause()
        }
    }

    fun togglePlay() = connection.togglePlay()

    fun skipBack() = connection.skipBack()

    fun skipForward() = connection.skipForward()

    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)

    fun retry() {
        val current = item.value ?: return
        if (connection.isCurrent(current)) connection.retry() else connection.open(current)
    }

    override fun onCleared() {
        item.value?.let { if (connection.isCurrent(it)) connection.stop() }
        connection.release()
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

    private companion object {
        const val KEY_POSITION = "position"
    }
}
