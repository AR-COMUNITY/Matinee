package my.id.arifzyn.matinee.core.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The color tokens from DESIGN.md. */
@Immutable
data class MatineeColors(
    val background: Color = Color(0xFF0A0A0A),
    val surface: Color = Color(0xFF181818),
    val divider: Color = Color(0xFF262626),
    val textPrimary: Color = Color(0xFFF5F5F3),
    val textSecondary: Color = Color(0xFFA6A6A2),
    /** Only for playback progress, active tab and nav item, selected check mark, and stream type. */
    val accent: Color = Color(0xFFFF5B2E),
    val onPrimary: Color = Color(0xFF0A0A0A),
    /** Pure white, drawn with a dark outline on the video. */
    val subtitle: Color = Color.White,
)

/**
 * Maps the tokens onto Material 3 so its components never fall back to the default purple palette.
 * The accent is left out on purpose: components must ask for it explicitly.
 */
internal fun MatineeColors.toMaterialColorScheme() = darkColorScheme(
    primary = textPrimary,
    onPrimary = onPrimary,
    primaryContainer = surface,
    onPrimaryContainer = textPrimary,
    inversePrimary = onPrimary,
    secondary = textPrimary,
    onSecondary = onPrimary,
    secondaryContainer = surface,
    onSecondaryContainer = textPrimary,
    tertiary = textPrimary,
    onTertiary = onPrimary,
    tertiaryContainer = surface,
    onTertiaryContainer = textPrimary,
    background = background,
    onBackground = textPrimary,
    surface = background,
    onSurface = textPrimary,
    surfaceVariant = surface,
    onSurfaceVariant = textSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = textPrimary,
    inverseOnSurface = onPrimary,
    error = textPrimary,
    onError = onPrimary,
    errorContainer = surface,
    onErrorContainer = textPrimary,
    outline = textSecondary,
    outlineVariant = divider,
    scrim = background,
    surfaceBright = surface,
    surfaceDim = background,
    surfaceContainerLowest = background,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,
)
