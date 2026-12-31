package my.id.arifzyn.matinee.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * Fades [content] without building it again every time, so it appears without a hitch. While it is
 * hidden it is not placed, so it cannot be touched, and TalkBack does not find it.
 */
@Composable
internal fun FadingControls(visible: Boolean, content: @Composable () -> Unit) {
    val alpha = animateFloatAsState(if (visible) 1f else 0f, ControlsFade, label = "controls")
    val wanted by rememberUpdatedState(visible)
    val placed by remember { derivedStateOf { wanted || alpha.value > 0f } }
    Box(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (placed) placeable.placeWithLayer(0, 0) { this.alpha = alpha.value }
                }
            }
            .then(if (placed) Modifier else Modifier.clearAndSetSemantics {}),
    ) { content() }
}
