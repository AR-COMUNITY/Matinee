package my.id.arifzyn.matinee.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.util.Locale
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.playback.AudioOption
import my.id.arifzyn.matinee.core.playback.QualityOption
import my.id.arifzyn.matinee.core.playback.SubtitleOption

private val Indonesian = Locale.forLanguageTag("id-ID")

/** 1x or 1,25x. */
internal fun formatSpeed(speed: Float): String =
    "%.2f".format(Indonesian, speed).trimEnd('0').trimEnd(',') + "x"

@Composable
internal fun QualityOption.name(): String = when {
    lines != null -> stringResource(R.string.track_lines, lines)
    bitrate != null -> stringResource(R.string.track_bitrate, "%.1f".format(Indonesian, bitrate / 1_000_000f))
    else -> stringResource(R.string.track_unknown)
}

/** The language first, because labels from streams are often cryptic. */
@Composable
internal fun AudioOption.name(number: Int): String =
    languageName(language) ?: label ?: stringResource(R.string.track_audio_number, number)

/** The channel layout, plus the label when it says more than the language. */
@Composable
internal fun AudioOption.note(): String {
    val layout = when (channels) {
        null -> null
        1 -> stringResource(R.string.track_mono)
        2 -> stringResource(R.string.track_stereo)
        6 -> "5.1"
        8 -> "7.1"
        else -> stringResource(R.string.track_channels, channels)
    }
    return listOfNotNull(label.unlessSameAs(languageName(language)), layout).joinToString()
}

@Composable
internal fun SubtitleOption.name(number: Int): String =
    languageName(language) ?: label ?: stringResource(R.string.track_subtitle_number, number)

@Composable
internal fun SubtitleOption.note(): String =
    listOfNotNull(label.unlessSameAs(languageName(language)), format).joinToString()

internal fun languageName(tag: String?): String? {
    if (tag.isNullOrBlank()) return null
    val name = Locale.forLanguageTag(tag).getDisplayLanguage(Indonesian)
    // Java answers with the code itself when it does not know the language.
    return name.takeIf { it.isNotBlank() }?.replaceFirstChar { it.titlecase(Indonesian) }
}

private fun String?.unlessSameAs(name: String?) =
    this?.takeIf { it.isNotBlank() && name != null && !it.equals(name, ignoreCase = true) }
