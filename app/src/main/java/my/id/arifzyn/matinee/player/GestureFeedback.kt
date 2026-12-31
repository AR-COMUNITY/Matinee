package my.id.arifzyn.matinee.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** What the last gesture did, shown for as long as it matters. */
internal sealed interface GestureFeedback {
    data object Brightness : GestureFeedback
    data object Volume : GestureFeedback
    data class Seek(val fromMs: Long, val toMs: Long) : GestureFeedback
    data class Skip(val forward: Boolean) : GestureFeedback

    /** Plays faster while the finger stays down. */
    data object Fast : GestureFeedback
}

@Composable
internal fun GestureFeedbackOverlay(feedback: GestureFeedback, levels: PlayerLevels) {
    Box(Modifier.fillMaxSize()) {
        when (feedback) {
            GestureFeedback.Brightness -> BrightnessBar(levels, Modifier.align(Alignment.CenterStart).playerSafeArea())
            GestureFeedback.Volume -> VolumeBar(levels, Modifier.align(Alignment.CenterEnd).playerSafeArea())
            is GestureFeedback.Seek -> SeekPreview(feedback, Modifier.align(Alignment.Center))
            // At the top, because the picture is still being watched.
            GestureFeedback.Fast -> FeedbackBox(
                Modifier.align(Alignment.TopCenter).playerSafeArea().padding(top = 16.dp),
            ) {
                FeedbackLabel(formatSpeed(HOLD_SPEED))
            }
            is GestureFeedback.Skip -> FeedbackBox(
                Modifier.align(BiasAlignment(if (feedback.forward) 0.6f else -0.6f, 0f)),
            ) {
                FeedbackLabel(
                    stringResource(
                        if (feedback.forward) R.string.player_skip_forward_label else R.string.player_skip_back_label,
                    ),
                )
            }
        }
    }
}

@Composable
private fun FeedbackLabel(text: String) {
    Text(text = text, style = MatineeTheme.typography.sectionTitle, color = MatineeTheme.colors.textPrimary)
}

@Composable
private fun SeekPreview(seek: GestureFeedback.Seek, modifier: Modifier = Modifier) {
    val change = seek.toMs - seek.fromMs
    val sign = if (change < 0) "-" else "+"
    FeedbackBox(modifier) {
        Text(
            text = formatTime(seek.toMs),
            style = MatineeTheme.typography.screenTitle.copy(fontFeatureSettings = "tnum"),
            color = MatineeTheme.colors.textPrimary,
        )
        Text(
            text = sign + formatTime(abs(change)),
            style = MatineeTheme.typography.time,
            color = MatineeTheme.colors.textSecondary,
        )
    }
}

/** A flat dark backing, so the text stays readable on a bright picture. */
@Composable
private fun FeedbackBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .background(
                MatineeTheme.colors.background.copy(alpha = FEEDBACK_ALPHA),
                MatineeTheme.shapes.control,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
internal fun BrightnessBar(levels: PlayerLevels, modifier: Modifier = Modifier) = LevelBar(
    icon = R.drawable.ic_sun,
    description = stringResource(R.string.player_brightness),
    value = levels.brightness,
    onChange = levels::changeBrightness,
    modifier = modifier,
)

@Composable
internal fun VolumeBar(levels: PlayerLevels, modifier: Modifier = Modifier) = LevelBar(
    icon = R.drawable.ic_volume,
    description = stringResource(R.string.player_volume),
    value = levels.volume,
    onChange = levels::changeVolume,
    modifier = modifier,
)

/**
 * Shows a level. Touch goes through to the drag gesture behind it, and TalkBack can change it like
 * any other slider.
 */
@Composable
private fun LevelBar(
    icon: Int,
    description: String,
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            // In line with the buttons of the top bar.
            .padding(horizontal = 16.dp)
            .width(Dimens.TouchTarget)
            .progressSemantics(value.coerceIn(0f, 1f), steps = LEVEL_STEPS)
            .semantics {
                contentDescription = description
                setProgress {
                    onChange(it)
                    true
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 112.dp)
                .clip(CircleShape)
                .background(MatineeTheme.colors.textPrimary.copy(alpha = 0.3f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(value.coerceIn(0f, 1f))
                    .background(MatineeTheme.colors.textPrimary),
            )
        }
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.height(20.dp),
            tint = MatineeTheme.colors.textPrimary,
        )
    }
}

private const val FEEDBACK_ALPHA = 0.72f

/** Lets TalkBack change a level in steps of ten percent. */
private const val LEVEL_STEPS = 9
