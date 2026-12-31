package my.id.arifzyn.matinee.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** The last tap on the picture, which the next one can turn into a double tap. */
internal class LastTap {
    /** When any finger was lifted last. */
    var liftedAt = 0L
    private var position: Offset? = null

    fun onPictureTap(at: Offset) {
        position = at
    }

    /** Only the very next touch counts. */
    fun take(): Offset? = position.also { position = null }
}

/**
 * Catches the second tap of a double tap. The first one acts at once, so nobody waits for it, but
 * it can bring up a button right under the finger. That is why this looks at touches before the
 * buttons do. It belongs on the parent of both the picture and the buttons.
 */
@Composable
internal fun Modifier.doubleTaps(lastTap: LastTap, listener: PlayerGestureListener): Modifier {
    val current by rememberUpdatedState(listener)
    return pointerInput(lastTap) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val first = lastTap.take()
            val isSecond = first != null && current.canSeek &&
                down.uptimeMillis - lastTap.liftedAt <= viewConfiguration.doubleTapTimeoutMillis &&
                (down.position - first).getDistance() <= DoubleTapDistance.toPx() &&
                // The middle belongs to the play button.
                down.position.x / size.width !in MIDDLE
            if (isSecond) down.consume()
            // Ends early when the touch turns into a drag.
            val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
            lastTap.liftedAt = up.uptimeMillis
            if (isSecond && up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                up.consume()
                current.onDoubleTap(right = down.position.x > size.width / 2)
            }
        }
    }
}

/** As far apart as Android allows for a double tap. */
private val DoubleTapDistance = 100.dp
private val MIDDLE = 0.4f..0.6f
