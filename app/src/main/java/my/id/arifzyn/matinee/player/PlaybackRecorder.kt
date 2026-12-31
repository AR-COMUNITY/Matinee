package my.id.arifzyn.matinee.player

import kotlin.math.abs
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.history.data.HistoryRepository

/**
 * Follows the player and decides when the position is worth saving: every few seconds, on pause, at
 * the end, and when another video takes over.
 */
internal class PlaybackRecorder(
    private val history: HistoryRepository,
    private val findItem: (String) -> PlayableItem?,
) {
    private var item: PlayableItem? = null
    private var last: PlaybackState? = null
    private var savedPositionMs = 0L

    fun onState(state: PlaybackState) {
        if (state.itemId != item?.id) {
            save()
            item = state.itemId?.let(findItem)
            last = null
        }
        // A video that never played was not watched.
        val before = last ?: if (state.isPlaying) state.also { savedPositionMs = it.positionMs } else return
        if (state.error != null || state.status == PlaybackStatus.Idle) return
        last = state
        val stoppedNow = before.isPlaying && !state.isPlaying
        if (stoppedNow || abs(state.positionMs - savedPositionMs) >= SAVE_INTERVAL_MS) save()
    }

    /** Call when the screen stops or closes. */
    fun save() {
        val item = item ?: return
        val state = last ?: return
        savedPositionMs = state.positionMs
        history.record(
            item = item,
            positionMs = state.positionMs,
            durationMs = state.durationMs.takeUnless { state.isLive },
            ended = state.status == PlaybackStatus.Ended,
        )
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
    }
}
