package my.id.arifzyn.matinee.player

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.ErrorState
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.theme.MatineeTheme

private const val HIDE_DELAY_MS = 3_000L
private const val FADE_MILLIS = 200

data class PlayerActions(
    val onBack: () -> Unit = {},
    val onTogglePlay: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    actions: PlayerActions,
    video: @Composable (FitMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playback = uiState.playback
    var fitMode by rememberSaveable { mutableStateOf(FitMode.Fit) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background)
            .then(if (playback.isPlaying) Modifier.keepScreenOn() else Modifier),
    ) {
        video(fitMode)
        if (playback.error != null) {
            PlaybackErrorScreen(uiState.title, playback.error, actions)
        } else {
            ControlsOverlay(
                uiState = uiState,
                actions = actions,
                fitMode = fitMode,
                onFitModeChange = { fitMode = it },
            )
        }
    }
}

@Composable
private fun ControlsOverlay(
    uiState: PlayerUiState,
    actions: PlayerActions,
    fitMode: FitMode,
    onFitModeChange: (FitMode) -> Unit,
) {
    val playback = uiState.playback
    var visible by rememberSaveable { mutableStateOf(true) }
    var seeking by remember { mutableStateOf(false) }
    // Every use of a control starts the countdown again.
    var interactions by remember { mutableIntStateOf(0) }
    val accessibility = LocalAccessibilityManager.current

    LaunchedEffect(visible, playback.isPlaying, seeking, interactions) {
        if (visible && playback.isPlaying && !seeking) {
            delay(
                accessibility?.calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis = HIDE_DELAY_MS,
                    containsIcons = true,
                    containsText = true,
                    containsControls = true,
                ) ?: HIDE_DELAY_MS,
            )
            visible = false
        }
    }
    LaunchedEffect(playback.status) {
        if (playback.status == PlaybackStatus.Ended) visible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(
                    if (visible) R.string.player_hide_controls else R.string.player_show_controls,
                ),
                onClick = { visible = !visible },
            ),
    )
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(FADE_MILLIS)),
        exit = fadeOut(tween(FADE_MILLIS)),
    ) {
        fun counted(action: () -> Unit): () -> Unit = {
            interactions++
            action()
        }
        PlayerControls(
            title = uiState.title,
            playback = playback,
            fitMode = fitMode,
            actions = actions.copy(
                onTogglePlay = counted(actions.onTogglePlay),
                onPrevious = counted(actions.onPrevious),
                onNext = counted(actions.onNext),
                onSkipBack = counted(actions.onSkipBack),
                onSkipForward = counted(actions.onSkipForward),
            ),
            onNextFitMode = counted { onFitModeChange(fitMode.next()) },
            onSeekingChange = { seeking = it },
        )
    }
    if (playback.status == PlaybackStatus.Loading) {
        val description = stringResource(R.string.player_loading)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(88.dp).semantics { contentDescription = description },
                color = MatineeTheme.colors.textPrimary,
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun PlaybackErrorScreen(title: String, error: PlaybackError, actions: PlayerActions) {
    val text = error.text()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        PlayerTopBar(title = title, onBack = actions.onBack)
        ErrorState(
            title = stringResource(text.title),
            message = stringResource(text.message),
            modifier = Modifier.weight(1f),
            onRetry = actions.onRetry.takeIf { error.canRetry },
        )
    }
}

private class ErrorText(@param:StringRes val title: Int, @param:StringRes val message: Int)

private fun PlaybackError.text() = when (this) {
    PlaybackError.NoConnection ->
        ErrorText(R.string.error_no_connection_title, R.string.error_no_connection_message)
    PlaybackError.NotFound ->
        ErrorText(R.string.error_not_found_title, R.string.error_not_found_message)
    PlaybackError.AccessRefused ->
        ErrorText(R.string.error_access_refused_title, R.string.error_access_refused_message)
    PlaybackError.Unsupported ->
        ErrorText(R.string.error_unsupported_title, R.string.error_unsupported_message)
    PlaybackError.FileMissing ->
        ErrorText(R.string.error_file_missing_title, R.string.error_file_missing_message)
    PlaybackError.Unknown ->
        ErrorText(R.string.error_unknown_title, R.string.error_unknown_message)
}
