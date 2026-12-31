package my.id.arifzyn.matinee.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { MatineeColors() }
private val LocalTypography = staticCompositionLocalOf { MatineeTypography() }
private val LocalShapes = staticCompositionLocalOf { MatineeShapes() }

private val MaterialColors = MatineeColors().toMaterialColorScheme()
private val MaterialTypography = MatineeTypography().toMaterialTypography()

/** Dark only, with no dynamic color. */
@Composable
fun MatineeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialColors,
        typography = MaterialTypography,
        shapes = MaterialShapes,
        content = content,
    )
}

object MatineeTheme {
    val colors: MatineeColors
        @Composable @ReadOnlyComposable get() = LocalColors.current
    val typography: MatineeTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current
    val shapes: MatineeShapes
        @Composable @ReadOnlyComposable get() = LocalShapes.current
}
