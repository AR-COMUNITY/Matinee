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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.network.NetworkMonitor
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlayQueue
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlayerPreferences
import my.id.arifzyn.matinee.core.playback.PlayerSettings
import my.id.arifzyn.matinee.core.playback.RunningTimer
import my.id.arifzyn.matinee.core.playback.SleepTimer
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.SubtitleTiming
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.core.playback.toBundle
import my.id.arifzyn.matinee.core.playback.toPlayableItem
import my.id.arifzyn.matinee.history.data.HistoryRepository
import my.id.arifzyn.matinee.player.subtitle.SubtitleFile
import my.id.arifzyn.matinee.player.subtitle.SubtitleLoader

data class PlayerUiState(
    val title: String = "",
    val playback: PlaybackState = PlaybackState(),
    val tracks: TrackOptions = TrackOptions(),
    val settings: PlayerSettings = PlayerSettings(),
    val subtitleFile: ChosenSubtitleFile? = null,
    /** Set for a moment after the video continued from an earlier position. */
    val resumedFromMs: Long? = null,
    /** Above zero the subtitles come later. */
    val subtitleOffsetMs: Long = 0,
    val sleepTimer: RunningTimer? = null,
)

/** Stays in the list after another subtitle was picked. */
data class ChosenSubtitleFile(val file: SubtitleFile, val active: Boolean = true)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val connection: PlaybackConnection,
    private val externalVideos: ExternalVideoResolver,
    private val playQueue: PlayQueue,
    private val preferences: PlayerPreferences,
    private val subtitles: SubtitleLoader,
    private val history: HistoryRepository,
    private val network: NetworkMonitor,
    private val subtitleTiming: SubtitleTiming,
    private val sleepTimer: SleepTimer,
) : ViewModel() {

    private var queue: List<PlayableItem> = emptyList()
    private val current = MutableStateFlow<PlayableItem?>(null)
    private var resolving: Job? = null
    private var stopped = false
    private var replaced = false
    private var resumeAfterPicking = false

    private val settings = preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerSettings())
    private val subtitleFile = MutableStateFlow<ChosenSubtitleFile?>(null)
    private val resumedFrom = MutableStateFlow<Long?>(null)
    private val recorder = PlaybackRecorder(history) { id -> queue.find { it.id == id } }

    private val _subtitleFailed = Channel<Unit>(Channel.CONFLATED)

    /** Emits when a picked file is not a subtitle that can be read. */
    val subtitleFailed: Flow<Unit> = _subtitleFailed.receiveAsFlow()

    /** True once a video was requested, so a recreated activity does not ask again. */
    val isOpen: Boolean get() = current.value != null || resolving?.isActive == true

    val player: StateFlow<Player?> = connection.player

    val uiState: StateFlow<PlayerUiState> = combine(
        current,
        connection.state,
        connection.tracks,
        settings,
        subtitleFile,
    ) { item, playback, tracks, settings, file ->
        PlayerUiState(item?.title.orEmpty(), playback, tracks, settings, file)
    }.let { state ->
        combine(state, resumedFrom, subtitleTiming.offsetMs, sleepTimer.running) { ui, position, offset, timer ->
            ui.copy(resumedFromMs = position, subtitleOffsetMs = offset, sleepTimer = timer)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerUiState())

    init {
        followQueue()
        recordHistory()
        findSubtitles()
        resumeWhenConnectionReturns()
    }

    fun openExternal(uri: Uri) {
        resolving?.cancel()
        resolving = viewModelScope.launch { load(externalVideos.resolve(uri), queue = null) }
    }

    /** Plays [item], together with the list it was picked from when there is one. */
    fun open(item: PlayableItem) {
        resolving?.cancel()
        val queue = playQueue.items
        resolving = viewModelScope.launch { load(item, queue) }
    }

    private suspend fun load(requested: PlayableItem, queue: List<PlayableItem>?) {
        // A saved spot means the system closed the app, so come back to the same place, paused.
        val restored = takeSavedSpot()
        val item = restored?.item ?: requested
        // The player that is still open may be closer to the end than the history.
        recorder.save()
        val resumeMs = if (restored == null) history.positionOf(item.id) else 0
        this.queue = queue?.takeIf { items -> items.any { it.id == item.id } } ?: listOf(item)
        current.value = item
        resumedFrom.value = resumeMs.takeIf { it > 0 }
        connection.open(
            item = item,
            queue = this.queue,
            positionMs = restored?.positionMs ?: resumeMs,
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
            connection.open(item, queue, saved?.positionMs ?: 0, playWhenReady = false)
        }
    }

    /** The settings decide whether the sound goes on without the picture. */
    fun onStop() {
        stopped = !settings.value.backgroundAudio
        val item = current.value ?: return
        recorder.save()
        if (connection.isCurrent(item)) {
            savedState[KEY_ITEM] = item.toBundle()
            savedState[KEY_POSITION] = connection.state.value.positionMs
            if (stopped && !replaced) connection.pause()
        }
    }

    fun previous() = connection.previous()

    fun next() = connection.next()

    fun togglePlay() = connection.togglePlay()

    fun skipBack() = connection.skipBack()

    fun skipForward() = connection.skipForward()

    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)

    fun startOver() {
        resumedFrom.value = null
        connection.seekTo(0)
        connection.play()
    }

    fun onResumeNoticeShown() {
        resumedFrom.value = null
    }

    fun setSpeed(speed: Float) = connection.setSpeed(speed)

    fun selectQuality(id: String?) = connection.selectQuality(id)

    fun selectAudio(id: String) = connection.selectAudio(id)

    /** Null turns subtitles off. */
    fun selectSubtitle(id: String?) {
        subtitleFile.update { it?.copy(active = false) }
        connection.selectSubtitle(id)
    }

    fun useSubtitleFile() {
        subtitleFile.update { it?.copy(active = true) }
        connection.selectSubtitle(null)
    }

    /** The file picker covers the player, so wait for it. */
    fun onPickingSubtitle() {
        resumeAfterPicking = uiState.value.playback.playRequested
        connection.pause()
    }

    /** [uri] is null when nothing was picked. */
    fun onSubtitlePicked(uri: Uri?) {
        if (resumeAfterPicking) connection.play()
        resumeAfterPicking = false
        if (uri == null) return
        val item = current.value
        viewModelScope.launch {
            val file = subtitles.load(uri)
            when {
                file == null -> _subtitleFailed.send(Unit)
                current.value?.id == item?.id -> show(file)
            }
        }
    }

    fun setSubtitleSize(percent: Int) {
        viewModelScope.launch { preferences.setSubtitleSize(percent) }
    }

    fun setSubtitlePosition(percent: Int) {
        viewModelScope.launch { preferences.setSubtitlePosition(percent) }
    }

    fun setSubtitleOffset(offsetMs: Long) = subtitleTiming.set(offsetMs)

    /** Null turns the timer off. */
    fun setSleepTimer(minutes: Int?) {
        if (minutes == null) sleepTimer.cancel() else sleepTimer.start(minutes)
    }

    /** Another player screen takes over, so closing this one must not stop the video there. */
    fun onReplaced() {
        replaced = true
    }

    fun retry() {
        val item = current.value ?: return
        if (connection.isCurrent(item)) connection.retry() else connection.open(item, queue)
    }

    override fun onCleared() {
        recorder.save()
        if (!replaced) current.value?.let { if (connection.isCurrent(it)) connection.stop() }
        connection.release()
    }

    /** The player moves through the queue by itself, so the title follows it. */
    private fun followQueue() {
        viewModelScope.launch {
            connection.state.map { it.itemId }.distinctUntilChanged().collectLatest { id ->
                val item = queue.find { it.id == id }
                if (item == null || item.id == current.value?.id) return@collectLatest
                current.value = item
                resumedFrom.value = null
                val resumeMs = history.positionOf(item.id)
                if (resumeMs > 0) {
                    connection.seekTo(resumeMs)
                    resumedFrom.value = resumeMs
                }
            }
        }
    }

    private fun recordHistory() {
        viewModelScope.launch { connection.state.collect(recorder::onState) }
    }

    /** A file belongs to one video. Older Android versions may have one next to the video. */
    private fun findSubtitles() {
        viewModelScope.launch {
            current.map { it?.id }.distinctUntilChanged().collectLatest {
                if (subtitleFile.value?.active == true) connection.resetTracks()
                subtitleFile.value = null
                // The subtitles of another video are off by something else, or not at all.
                subtitleTiming.set(0)
                val item = current.value?.takeIf { it.sourceType == SourceType.Local } ?: return@collectLatest
                subtitles.findBeside(item.uri)?.let { subtitles.load(it) }?.let(::show)
            }
        }
    }

    private fun show(file: SubtitleFile) {
        subtitleFile.value = ChosenSubtitleFile(file)
        connection.selectSubtitle(null)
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
