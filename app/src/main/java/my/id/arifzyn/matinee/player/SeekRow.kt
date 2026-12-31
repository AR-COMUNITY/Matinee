package my.id.arifzyn.matinee.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Elapsed time, seek bar, and total time. Live streams show a label in place of the total. */
@Composable
internal fun SeekRow(
    playback: PlaybackState,
    onSeek: (Long) -> Unit,
    onSeekingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Follows the finger during a drag, and the player otherwise.
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    // The player needs a moment to report the new position. Until then the old one would flash up.
    var target by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(target, playback.positionMs) {
        if (target == playback.positionMs) target = null
        delay(TARGET_TIMEOUT_MS)
        target = null
    }
    val position = dragPosition?.toLong() ?: target ?: playback.positionMs

    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TimeText(formatTime(position))
        if (playback.durationMs != null) {
            SeekBar(
                positionMs = position,
                durationMs = playback.durationMs,
                bufferedMs = playback.bufferedPositionMs,
                enabled = playback.isSeekable,
                onDrag = {
                    dragPosition = it
                    onSeekingChange(true)
                },
                onDragEnd = {
                    dragPosition?.toLong()?.let {
                        target = it
                        onSeek(it)
                    }
                    dragPosition = null
                    onSeekingChange(false)
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        when {
            playback.isLive -> TimeText(stringResource(R.string.player_live))
            playback.durationMs != null -> TimeText(formatTime(playback.durationMs))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    enabled: Boolean,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MatineeTheme.colors
    val description = stringResource(R.string.player_position)
    val state = stringResource(R.string.player_position_state, formatTime(positionMs), formatTime(durationMs))
    val direction = LocalLayoutDirection.current
    // The slider works in fractions, because a live window changes its length during a drag.
    val slider = remember { SliderState() }
    slider.value = (positionMs / durationMs.toFloat()).coerceIn(0f, 1f)
    Slider(
        state = slider,
        onValueChange = { onDrag(it * durationMs) },
        onValueChangeFinished = onDragEnd,
        enabled = enabled,
        modifier = modifier.semantics {
            contentDescription = description
            stateDescription = state
        },
        thumb = { Spacer(Modifier.size(14.dp).background(colors.accent, CircleShape)) },
        track = {
            Spacer(
                Modifier.fillMaxWidth().height(4.dp).drawBehind {
                    val mirrored = direction == LayoutDirection.Rtl
                    drawPart(colors.textPrimary.copy(alpha = 0.3f), 1f, mirrored)
                    drawPart(colors.textPrimary.copy(alpha = 0.3f), bufferedMs / durationMs.toFloat(), mirrored)
                    drawPart(colors.accent, slider.value, mirrored)
                },
            )
        },
    )
}

private fun DrawScope.drawPart(color: Color, fraction: Float, mirrored: Boolean) {
    val width = size.width * fraction.coerceIn(0f, 1f)
    drawRoundRect(
        color = color,
        topLeft = Offset(if (mirrored) size.width - width else 0f, 0f),
        size = Size(width, size.height),
        cornerRadius = CornerRadius(size.height / 2),
    )
}

@Composable
private fun TimeText(text: String) {
    Text(
        text = text,
        style = MatineeTheme.typography.time,
        color = MatineeTheme.colors.textPrimary,
        maxLines = 1,
    )
}

private const val TARGET_TIMEOUT_MS = 300L
