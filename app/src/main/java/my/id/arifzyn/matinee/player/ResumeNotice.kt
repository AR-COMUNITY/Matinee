package my.id.arifzyn.matinee.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Tells that the video continued, with the way back to its start. Goes away by itself. */
@Composable
internal fun ResumeNotice(
    positionMs: Long,
    ready: Boolean,
    onStartOver: () -> Unit,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timedOut by rememberUpdatedState(onTimeout)
    val timeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        originalTimeoutMillis = NOTICE_MS,
        containsText = true,
        containsControls = true,
    ) ?: NOTICE_MS
    // The time to react starts with the picture, not while the video still loads.
    LaunchedEffect(positionMs, ready) {
        if (ready) {
            delay(timeout)
            timedOut()
        }
    }
    Row(
        modifier = modifier
            .background(MatineeTheme.colors.surface, MatineeTheme.shapes.control)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.player_resumed, formatTime(positionMs)),
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
            modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
        )
        TextButton(onClick = onStartOver, shape = MatineeTheme.shapes.control) {
            Text(
                text = stringResource(R.string.player_start_over),
                style = MatineeTheme.typography.tab,
                color = MatineeTheme.colors.textPrimary,
            )
        }
    }
}

private const val NOTICE_MS = 6_000L
