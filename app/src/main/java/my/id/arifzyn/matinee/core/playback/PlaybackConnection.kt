package my.id.arifzyn.matinee.core.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.Util
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * One screen's link to [PlaybackService]. Create it per screen, use it on the main thread, and
 * call [release] at the end. The service stops by itself once nothing is connected.
 */
class PlaybackConnection @Inject constructor(@param:ApplicationContext private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pending: Request? = null
    private var ticker: Job? = null

    private val _player = MutableStateFlow<Player?>(null)

    /** For the video surface only. Use the functions here to control playback. */
    val player: StateFlow<Player?> = _player.asStateFlow()

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _tracks = MutableStateFlow(TrackOptions())
    val tracks: StateFlow<TrackOptions> = _tracks.asStateFlow()

    /** Loads [queue] and starts with [item], which must be part of it. */
    fun open(
        item: PlayableItem,
        queue: List<PlayableItem> = listOf(item),
        positionMs: Long = item.startPositionMs,
        playWhenReady: Boolean = true,
    ) {
        val request = Request(item, queue, positionMs, playWhenReady)
        val player = _player.value
        if (player == null) {
            pending = request
            _state.value = PlaybackState(status = PlaybackStatus.Loading, itemId = item.id)
            connect()
        } else {
            player.load(request)
        }
    }

    /** False when another screen has taken over the player, or when nothing is loaded. */
    fun isCurrent(item: PlayableItem): Boolean =
        pending?.item?.id == item.id || _player.value?.currentMediaItem?.mediaId == item.id

    /** Plays or pauses. Also restarts after the end, and prepares again after an error. */
    fun togglePlay() {
        _player.value?.let(Util::handlePlayPauseButtonAction)
    }

    fun play() {
        _player.value?.play()
    }

    fun pause() {
        pending = pending?.copy(playWhenReady = false)
        _player.value?.pause()
    }

    fun skipBack() {
        _player.value?.seekBack()
    }

    fun skipForward() {
        _player.value?.seekForward()
    }

    fun previous() {
        _player.value?.seekToPreviousMediaItem()
    }

    fun next() {
        _player.value?.seekToNextMediaItem()
    }

    fun seekTo(positionMs: Long) {
        _player.value?.seekTo(positionMs)
    }

    /** Keeps the pitch of voices. */
    fun setSpeed(speed: Float) {
        _player.value?.setPlaybackSpeed(speed)
    }

    /** Null follows the connection. */
    fun selectQuality(id: String?) {
        _player.value?.selectQuality(id)
    }

    fun selectAudio(id: String) {
        _player.value?.selectAudio(id)
    }

    /** Null turns subtitles from the video off. */
    fun selectSubtitle(id: String?) {
        _player.value?.selectSubtitle(id)
    }

    /** Lets the player choose the tracks itself again. */
    fun resetTracks() {
        _player.value?.resetTrackChoices()
    }

    /** Loads again from the position where playback failed. */
    fun retry() {
        _player.value?.prepare()
    }

    fun stop() {
        pending = null
        _player.value?.run {
            stop()
            clearMediaItems()
        }
    }

    fun release() {
        scope.cancel()
        pending = null
        _player.value?.removeListener(listener)
        _player.value = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
    }

    private fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) = onServiceGone(controller)
            })
            .buildAsync()
        controllerFuture = future
        future.addListener({ onConnected(future) }, ContextCompat.getMainExecutor(context))
    }

    private fun onConnected(future: ListenableFuture<MediaController>) {
        if (future !== controllerFuture) return
        val controller = try {
            future.get()
        } catch (_: ExecutionException) {
            null
        } catch (_: CancellationException) {
            null
        }
        if (controller == null) {
            controllerFuture = null
            _state.value = PlaybackState(status = PlaybackStatus.Error, error = PlaybackError.Unknown)
            return
        }
        controller.addListener(listener)
        _player.value = controller
        pending?.let { controller.load(it) }
        pending = null
        publish()
        publishTracks()
    }

    private fun onServiceGone(controller: MediaController) {
        if (_player.value !== controller) return
        controller.removeListener(listener)
        _player.value = null
        controllerFuture = null
        ticker?.cancel()
        _state.value = PlaybackState()
        _tracks.value = TrackOptions()
    }

    private fun Player.load(request: Request) {
        // Speed and tracks were chosen for the video before.
        setPlaybackSpeed(1f)
        resetTrackChoices()
        setMediaItems(
            request.queue.map(PlayableItem::toMediaItem),
            request.queue.indexOfFirst { it.id == request.item.id }.coerceAtLeast(0),
            request.positionMs,
        )
        this.playWhenReady = request.playWhenReady
        prepare()
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish()
            if (events.containsAny(
                    Player.EVENT_TRACKS_CHANGED,
                    Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED,
                )
            ) {
                publishTracks()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            _player.value?.let { if (it.hasUnsupportedVideo()) it.pause() }
        }
    }

    private fun publish() {
        val player = _player.value ?: return
        _state.value = player.toPlaybackState()
        updateTicker(active = player.isPlaying || player.isLoading)
    }

    private fun publishTracks() {
        _player.value?.let { _tracks.value = it.toTrackOptions() }
    }

    /** The player reports no events for its position, so read it regularly while it can change. */
    private fun updateTicker(active: Boolean) {
        if (!active) {
            ticker?.cancel()
            ticker = null
        } else if (ticker == null) {
            ticker = scope.launch {
                while (true) {
                    delay(POSITION_INTERVAL_MS)
                    _player.value?.let { _state.value = it.toPlaybackState() }
                }
            }
        }
    }

    private data class Request(
        val item: PlayableItem,
        val queue: List<PlayableItem>,
        val positionMs: Long,
        val playWhenReady: Boolean,
    )

    private companion object {
        const val POSITION_INTERVAL_MS = 500L
    }
}
