package my.id.arifzyn.matinee.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.playback.SubtitleTiming
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Moves the subtitles in large and small steps. */
@Composable
internal fun SubtitleTimingRow(offsetMs: Long, onChange: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(start = Dimens.ScreenPadding, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.subtitle_timing),
                    style = MatineeTheme.typography.rowTitle,
                    color = MatineeTheme.colors.textPrimary,
                )
                Text(
                    text = offsetText(offsetMs),
                    style = MatineeTheme.typography.metadata,
                    color = MatineeTheme.colors.textSecondary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (offsetMs != 0L) {
                MatineeIconButton(
                    icon = R.drawable.ic_rotate_ccw,
                    description = stringResource(R.string.subtitle_timing_reset),
                    onClick = { onChange(0) },
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Steps.forEach { step ->
                val target = offsetMs + step
                val description = stringResource(
                    if (step < 0) R.string.subtitle_earlier else R.string.subtitle_later,
                    formatSeconds(step),
                )
                SecondaryButton(
                    text = (if (step < 0) "-" else "+") + formatSeconds(step),
                    onClick = { onChange(target) },
                    enabled = abs(target) <= SubtitleTiming.LIMIT_MS,
                    // The panel already has the color of a secondary button.
                    containerColor = MatineeTheme.colors.divider,
                    sidePadding = 4.dp,
                    modifier = Modifier.weight(1f).semantics { contentDescription = description },
                )
            }
        }
    }
}

@Composable
private fun offsetText(offsetMs: Long): String = when {
    offsetMs == 0L -> stringResource(R.string.subtitle_timing_normal)
    offsetMs < 0 -> stringResource(R.string.subtitle_timing_earlier, formatSeconds(offsetMs))
    else -> stringResource(R.string.subtitle_timing_later, formatSeconds(offsetMs))
}

/** Without the sign: 1 or 0,1. */
private fun formatSeconds(ms: Long): String =
    "%.1f".format(Locale.forLanguageTag("id-ID"), abs(ms) / 1_000f).removeSuffix(",0")

private val Steps = listOf(-1_000L, -100L, 100L, 1_000L)
