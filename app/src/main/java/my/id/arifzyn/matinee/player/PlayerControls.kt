package my.id.arifzyn.matinee.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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
import java.util.Locale
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeMenu
import my.id.arifzyn.matinee.core.components.MatineeMenuItem
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

private const val SCRIM_ALPHA = 0.58f

/** What the control bar itself changes, as opposed to the player. */
internal class ControlActions(
    val onNextFitMode: () -> Unit,
    val onLock: () -> Unit,
    val onOpenPanel: () -> Unit,
    val onSeekingChange: (Boolean) -> Unit,
    val onMenuChange: (Boolean) -> Unit,
)

@Composable
internal fun PlayerControls(
    title: String,
    playback: PlaybackState,
    fitMode: FitMode,
    levels: PlayerLevels,
    canUsePictureInPicture: Boolean,
    actions: PlayerActions,
    controls: ControlActions,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background.copy(alpha = SCRIM_ALPHA)),
    ) {
        PlayerTopBar(
            title = title,
            onBack = actions.onBack,
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding(),
        ) {
            SpeedButton(playback.speed, actions.onSpeed, controls.onMenuChange)
            if (canUsePictureInPicture) {
                MatineeIconButton(
                    icon = R.drawable.ic_picture_in_picture,
                    description = stringResource(R.string.player_pip),
                    onClick = actions.onPictureInPicture,
                )
            }
            MatineeIconButton(
                icon = R.drawable.ic_settings_2,
                description = stringResource(R.string.player_settings),
                onClick = controls.onOpenPanel,
            )
        }
        // In a very low window, such as split screen, only the phone's own controls fit.
        if (maxHeight >= 340.dp) {
            // Next to the buttons when there is room, and above them in portrait.
            val height = if (maxWidth >= 600.dp) 0f else -0.5f
            BrightnessBar(levels, Modifier.align(BiasAlignment(-1f, height)).safeDrawingPadding())
            VolumeBar(levels, Modifier.align(BiasAlignment(1f, height)).safeDrawingPadding())
        }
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
            SeekRow(
                playback = playback,
                onSeek = actions.onSeek,
                onSeekingChange = controls.onSeekingChange,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LabelButton(
                    icon = R.drawable.ic_lock,
                    label = stringResource(R.string.player_lock),
                    onClick = controls.onLock,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(12.dp))
                LabelButton(
                    icon = R.drawable.ic_maximize,
                    label = stringResource(fitMode.label),
                    clickLabel = stringResource(R.string.player_fit_action),
                    onClick = controls.onNextFitMode,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

@Composable
private fun SpeedButton(speed: Float, onSpeed: (Float) -> Unit, onOpenChange: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.player_speed, formatSpeed(speed))
    fun setOpen(value: Boolean) {
        open = value
        onOpenChange(value)
    }
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.TouchTarget)
                .widthIn(min = Dimens.TouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = { setOpen(true) })
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatSpeed(speed),
                style = MatineeTheme.typography.tab,
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        MatineeMenu(expanded = open, onDismiss = { setOpen(false) }) {
            Speeds.forEach { choice ->
                MatineeMenuItem(
                    text = formatSpeed(choice),
                    selected = choice == speed,
                    onClick = {
                        setOpen(false)
                        onSpeed(choice)
                    },
                )
            }
        }
    }
}

private val Speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

@Composable
internal fun PlayerTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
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
        trailing()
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
private fun LabelButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.TouchTarget)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MatineeTheme.colors.textPrimary,
        )
        Spacer(Modifier.width(8.dp))
        Text(text = label, style = MatineeTheme.typography.time, color = MatineeTheme.colors.textPrimary)
    }
}

private val Indonesian = Locale.forLanguageTag("id-ID")

/** 1x or 1,25x. */
internal fun formatSpeed(speed: Float): String =
    "%.2f".format(Indonesian, speed).trimEnd('0').trimEnd(',') + "x"
