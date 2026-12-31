package my.id.arifzyn.matinee.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

private const val SCRIM_ALPHA = 0.58f

@Composable
internal fun PlayerControls(
    title: String,
    playback: PlaybackState,
    fitMode: FitMode,
    actions: PlayerActions,
    onNextFitMode: () -> Unit,
    onSeekingChange: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background.copy(alpha = SCRIM_ALPHA)),
    ) {
        PlayerTopBar(
            title = title,
            onBack = actions.onBack,
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding(),
        )
        CenterControls(
            playback = playback,
            actions = actions,
            modifier = Modifier.align(Alignment.Center),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = 14.dp),
        ) {
            SeekRow(playback = playback, onSeek = actions.onSeek, onSeekingChange = onSeekingChange)
            FitModeButton(
                fitMode = fitMode,
                onClick = onNextFitMode,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
internal fun PlayerTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MatineeIconButton(
            icon = R.drawable.ic_chevron_left,
            description = stringResource(R.string.action_back),
            onClick = onBack,
        )
        Text(
            text = title,
            style = MatineeTheme.typography.sectionTitle,
            color = MatineeTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CenterControls(
    playback: PlaybackState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val inQueue = playback.hasPrevious || playback.hasNext
    Row(
        // Wide screens get the full gaps. Narrow ones share what is left.
        modifier = modifier
            .padding(horizontal = 8.dp)
            .widthIn(max = if (inQueue) 468.dp else 284.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (inQueue) {
            MatineeIconButton(
                icon = R.drawable.ic_skip_back,
                description = stringResource(R.string.player_previous),
                enabled = playback.hasPrevious,
                onClick = actions.onPrevious,
            )
        }
        SkipButton(
            label = stringResource(R.string.player_skip_back_label),
            description = stringResource(R.string.player_skip_back),
            enabled = playback.isSeekable,
            onClick = actions.onSkipBack,
        )
        PlayButton(playback = playback, onClick = actions.onTogglePlay)
        SkipButton(
            label = stringResource(R.string.player_skip_forward_label),
            description = stringResource(R.string.player_skip_forward),
            enabled = playback.isSeekable,
            onClick = actions.onSkipForward,
        )
        if (inQueue) {
            MatineeIconButton(
                icon = R.drawable.ic_skip_forward,
                description = stringResource(R.string.player_next),
                enabled = playback.hasNext,
                onClick = actions.onNext,
            )
        }
    }
}

@Composable
private fun PlayButton(playback: PlaybackState, onClick: () -> Unit) {
    val (icon, label) = when {
        playback.status == PlaybackStatus.Ended -> R.drawable.ic_rotate_ccw to R.string.player_replay
        playback.playRequested -> R.drawable.ic_pause to R.string.player_pause
        else -> R.drawable.ic_play to R.string.player_play
    }
    val description = stringResource(label)
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(MatineeTheme.colors.textPrimary)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = MatineeTheme.colors.onPrimary,
        )
    }
}

@Composable
private fun SkipButton(label: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MatineeTheme.typography.sectionTitle,
            color = if (enabled) MatineeTheme.colors.textPrimary else MatineeTheme.colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun FitModeButton(fitMode: FitMode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.TouchTarget)
            .clickable(
                onClickLabel = stringResource(R.string.player_fit_action),
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerIcon(R.drawable.ic_maximize, size = 20)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(fitMode.label),
            style = MatineeTheme.typography.time,
            color = MatineeTheme.colors.textPrimary,
        )
    }
}

@Composable
private fun PlayerIcon(icon: Int, size: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(size.dp),
        tint = MatineeTheme.colors.textPrimary,
    )
}
