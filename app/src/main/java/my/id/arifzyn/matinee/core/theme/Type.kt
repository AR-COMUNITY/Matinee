package my.id.arifzyn.matinee.core.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import my.id.arifzyn.matinee.R

private val Archivo = FontFamily(
    Font(R.font.archivo_regular, FontWeight.Normal),
    Font(R.font.archivo_medium, FontWeight.Medium),
    Font(R.font.archivo_semibold, FontWeight.SemiBold),
    Font(R.font.archivo_bold, FontWeight.Bold),
)

/** The type scale from DESIGN.md. */
@Immutable
data class MatineeTypography(
    val screenTitle: TextStyle = archivo(30, 36, FontWeight.Bold).copy(letterSpacing = (-0.6).sp),
    val heroTitle: TextStyle = archivo(19, 24, FontWeight.SemiBold),
    val sectionTitle: TextStyle = archivo(18, 24, FontWeight.SemiBold),
    val button: TextStyle = archivo(16, 22, FontWeight.SemiBold),
    val tab: TextStyle = archivo(15, 20, FontWeight.SemiBold),
    val rowTitle: TextStyle = archivo(15, 20, FontWeight.Medium),
    val metadata: TextStyle = archivo(13, 18, FontWeight.Normal),
    val navLabel: TextStyle = archivo(12, 16, FontWeight.Medium),
    /** The duration on a thumbnail. */
    val badge: TextStyle = archivo(11, 14, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum"),
    /** Tabular figures, so digits do not shift while the time changes. */
    val time: TextStyle = archivo(14, 20, FontWeight.Medium).copy(fontFeatureSettings = "tnum"),
)

private fun archivo(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = Archivo,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

internal fun MatineeTypography.toMaterialTypography() = Typography(
    displayLarge = screenTitle,
    displayMedium = screenTitle,
    displaySmall = screenTitle,
    headlineLarge = screenTitle,
    headlineMedium = screenTitle,
    headlineSmall = heroTitle,
    titleLarge = heroTitle,
    titleMedium = sectionTitle,
    titleSmall = tab,
    bodyLarge = rowTitle,
    bodyMedium = rowTitle,
    bodySmall = metadata,
    labelLarge = button,
    labelMedium = navLabel,
    labelSmall = navLabel,
)
