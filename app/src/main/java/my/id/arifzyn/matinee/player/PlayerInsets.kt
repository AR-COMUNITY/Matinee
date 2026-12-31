package my.id.arifzyn.matinee.player

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Keeps controls away from a camera cutout. In landscape the cutout is on one side only, so the
 * other side gets the same space. Otherwise nothing would be centered on the picture.
 */
@Composable
internal fun Modifier.playerSafeArea(): Modifier = windowInsetsPadding(EvenSides(WindowInsets.safeDrawing))

private data class EvenSides(private val insets: WindowInsets) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection) = widest(density, layoutDirection)
    override fun getRight(density: Density, layoutDirection: LayoutDirection) = widest(density, layoutDirection)
    override fun getTop(density: Density) = insets.getTop(density)
    override fun getBottom(density: Density) = insets.getBottom(density)

    private fun widest(density: Density, direction: LayoutDirection) =
        maxOf(insets.getLeft(density, direction), insets.getRight(density, direction))
}
