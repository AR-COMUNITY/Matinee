package my.id.arifzyn.matinee.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class MatineeShapes(
    val thumbnail: Shape = RoundedCornerShape(8.dp),
    val control: Shape = RoundedCornerShape(12.dp),
)

internal val MaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

object Dimens {
    val ScreenPadding = 20.dp
    val TouchTarget = 48.dp
}
