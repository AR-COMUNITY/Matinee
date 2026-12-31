package my.id.arifzyn.matinee.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.core.playback.PlaybackState

private const val SKIP_FEEDBACK_MS = 500L

/** A drag over the full width moves this far, or through the whole video when it is shorter. */
private const val SEEK_SPAN_MS = 120_000L

/** A drag over this part of the height goes from silent to full. */
private const val LEVEL_SPAN = 0.7f

internal const val HOLD_SPEED = 2f

/** Turns gestures into player actions, and remembers what to show for them. */
internal class GestureState : PlayerGestureListener {

    var feedback by mutableStateOf<GestureFeedback?>(null)
        private set

    /** Counts double taps, so each one shows its feedback for the full time. */
    var skips by mutableIntStateOf(0)
        private set

    lateinit var playback: PlaybackState
    lateinit var levels: PlayerLevels
    lateinit var actions: PlayerActions
    lateinit var tapAction: () -> Unit
    lateinit var holdStarted: () -> Unit

    private var startLevel = 0f

    /** The speed to go back to after a hold. */
    private var speedBefore: Float? = null

    override val canSeek: Boolean get() = playback.isSeekable && playback.durationMs != null

    override fun onTap() = tapAction()

    override fun onDoubleTap(right: Boolean) {
        // Takes back what the first tap did to the controls.
        tapAction()
        if (right) actions.onSkipForward() else actions.onSkipBack()
        feedback = GestureFeedback.Skip(forward = right)
        skips++
    }

    override val isHolding: Boolean get() = speedBefore != null

    override fun onHoldStart(): Boolean {
        // A live stream has nothing ahead to play faster.
        if (!playback.isPlaying || playback.isLive) return false
        speedBefore = playback.speed
        actions.onSpeed(HOLD_SPEED)
        feedback = GestureFeedback.Fast
        holdStarted()
        return true
    }

    override fun onHoldEnd() {
        val speed = speedBefore ?: return
        speedBefore = null
        feedback = null
        actions.onSpeed(speed)
    }

    override fun onDragStart(kind: DragKind) {
        levels.refresh()
        when (kind) {
            DragKind.Brightness -> {
                startLevel = levels.brightness
                feedback = GestureFeedback.Brightness
            }
            DragKind.Volume -> {
                startLevel = levels.volume
                feedback = GestureFeedback.Volume
            }
            DragKind.Seek -> feedback = GestureFeedback.Seek(playback.positionMs, playback.positionMs)
        }
    }

    override fun onDrag(kind: DragKind, fraction: Float) {
        when (kind) {
            DragKind.Brightness -> levels.changeBrightness(startLevel + fraction / LEVEL_SPAN)
            DragKind.Volume -> levels.changeVolume(startLevel + fraction / LEVEL_SPAN)
            DragKind.Seek -> {
                val duration = playback.durationMs ?: return
                val seek = feedback as? GestureFeedback.Seek ?: return
                val target = seek.fromMs + (fraction * minOf(duration, SEEK_SPAN_MS)).toLong()
                feedback = seek.copy(toMs = target.coerceIn(0, duration))
            }
        }
    }

    override fun onDragEnd(kind: DragKind, completed: Boolean) {
        val seek = feedback as? GestureFeedback.Seek
        feedback = null
        if (completed && seek != null) actions.onSeek(seek.toMs)
    }

    fun hideSkip() {
        if (feedback is GestureFeedback.Skip) feedback = null
    }
}

@Composable
internal fun rememberGestureState(
    playback: PlaybackState,
    levels: PlayerLevels,
    actions: PlayerActions,
    onTap: () -> Unit,
): GestureState {
    val state = remember { GestureState() }
    state.playback = playback
    state.levels = levels
    state.actions = actions
    state.tapAction = onTap
    val haptics = LocalHapticFeedback.current
    state.holdStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    LaunchedEffect(state.skips) {
        delay(SKIP_FEEDBACK_MS)
        state.hideSkip()
    }
    return state
}
