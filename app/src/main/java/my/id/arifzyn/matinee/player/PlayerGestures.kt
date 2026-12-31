package my.id.arifzyn.matinee.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal enum class DragKind { Brightness, Volume, Seek }

internal interface PlayerGestureListener {
    val canSeek: Boolean

    fun onTap()

    /** A double tap on the left or the right side. [onTap] was already called for the first tap. */
    fun onDoubleTap(right: Boolean)

    /** A finger stays in place. False when that does nothing right now. */
    fun onHoldStart(): Boolean

    /** The finger was lifted, or the gesture ended in another way. Also called without a hold. */
    fun onHoldEnd()

    /** While true, moving the finger does nothing else. */
    val isHolding: Boolean

    fun onDragStart(kind: DragKind)

    /** [fraction] of the width to the right, or of the height upwards, since the drag started. */
    fun onDrag(kind: DragKind, fraction: Float)

    /** Not [completed] when the system took the gesture over. */
    fun onDragEnd(kind: DragKind, completed: Boolean)
}

/** Taps, holds, and drags on the picture. Drags that start at the screen edges belong to the system. */
@Composable
internal fun Modifier.playerGestures(listener: PlayerGestureListener, lastTap: LastTap): Modifier {
    val current by rememberUpdatedState(listener)
    val edges by rememberUpdatedState(systemEdges())
    return this
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    try {
                        tryAwaitRelease()
                    } finally {
                        current.onHoldEnd()
                    }
                },
                onLongPress = { if (!current.onHoldStart()) current.onTap() },
                // Waiting for a second tap here would delay every first one. See [doubleTaps].
                onTap = {
                    lastTap.onPictureTap(it)
                    current.onTap()
                },
            )
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!edges.contains(down.position, size)) return@awaitEachGesture
                var kind: DragKind? = null
                val start = awaitTouchSlopOrCancellation(down.id) { change, over ->
                    kind = if (current.isHolding) null else dragKind(down.position, over, size, current.canSeek)
                    if (kind != null) change.consume()
                } ?: return@awaitEachGesture
                val dragged = kind ?: return@awaitEachGesture

                var total = Offset.Zero
                var completed = false
                current.onDragStart(dragged)
                try {
                    completed = drag(start.id) { change ->
                        total += change.positionChange()
                        change.consume()
                        val fraction = when (dragged) {
                            DragKind.Seek -> total.x / size.width
                            else -> -total.y / size.height
                        }
                        current.onDrag(dragged, fraction)
                    }
                } finally {
                    current.onDragEnd(dragged, completed)
                }
            }
        }
}

private fun dragKind(down: Offset, over: Offset, size: IntSize, canSeek: Boolean): DragKind? = when {
    abs(over.x) > abs(over.y) -> DragKind.Seek.takeIf { canSeek }
    down.x < size.width / 2 -> DragKind.Brightness
    else -> DragKind.Volume
}

/** How far the system gestures reach into the screen on each side. */
@Composable
private fun systemEdges(): Rect {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.systemGestures
    // Android reports nothing on some phones while the system bars are hidden.
    val minimum = with(density) { 24.dp.toPx() }
    return Rect(
        left = maxOf(insets.getLeft(density, direction).toFloat(), minimum),
        top = maxOf(insets.getTop(density).toFloat(), minimum),
        right = maxOf(insets.getRight(density, direction).toFloat(), minimum),
        bottom = maxOf(insets.getBottom(density).toFloat(), minimum),
    )
}

private fun Rect.contains(point: Offset, size: IntSize) =
    point.x >= left && point.x <= size.width - right && point.y >= top && point.y <= size.height - bottom
