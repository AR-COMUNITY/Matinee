package my.id.arifzyn.matinee.player

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.ErrorState
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.theme.MatineeTheme

internal val ControlsFade = tween<Float>(durationMillis = 200)

data class PlayerActions(
    val onBack: () -> Unit = {},
    val onTogglePlay: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSpeed: (Float) -> Unit = {},
    val onPictureInPicture: () -> Unit = {},
    val onSelectQuality: (String?) -> Unit = {},
    val onSelectAudio: (String) -> Unit = {},
    val onSelectSubtitle: (String?) -> Unit = {},
    val onUseSubtitleFile: () -> Unit = {},
    val onPickSubtitle: () -> Unit = {},
    val onSubtitleSize: (Int) -> Unit = {},
    val onSubtitlePosition: (Int) -> Unit = {},
    val onSubtitleOffset: (Long) -> Unit = {},
    val onSleepTimer: (Int?) -> Unit = {},
    val onStartOver: () -> Unit = {},
    val onResumeNoticeShown: () -> Unit = {},
)

/** How the picture is shown. The subtitles need to know what covers it. */
data class PictureLayout(val fitMode: FitMode, val coveredHeight: Dp)

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    actions: PlayerActions,
    levels: PlayerLevels,
    video: @Composable (PictureLayout) -> Unit,
    modifier: Modifier = Modifier,
    canUsePictureInPicture: Boolean = false,
    inPictureInPicture: Boolean = false,
) {
    val playback = uiState.playback
    var fitMode by rememberSaveable { mutableStateOf(FitMode.Fit) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var panelOpen by rememberSaveable { mutableStateOf(false) }

    // An error needs its buttons, and the small window has no room for anything.
    LaunchedEffect(playback.error, inPictureInPicture) {
        if (playback.error != null) locked = false
        if (playback.error != null || inPictureInPicture) panelOpen = false
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background)
            .then(if (playback.isPlaying) Modifier.keepScreenOn() else Modifier),
    ) {
        val landscape = maxWidth > maxHeight
        val showPanel = panelOpen && playback.error == null && !inPictureInPicture
        val showControls = controlsVisible && !locked && !showPanel && !inPictureInPicture
        // Only the edges that the panel touches. A camera on the other side does not matter to it.
        val panelInsets = WindowInsets.safeDrawing.only(
            if (landscape) {
                WindowInsetsSides.End + WindowInsetsSides.Vertical
            } else {
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            },
        )
        val panelSize = if (landscape) {
            val behindCamera = panelInsets.asPaddingValues().calculateEndPadding(LocalLayoutDirection.current)
            minOf(PanelWidth + behindCamera, maxWidth * 0.6f)
        } else {
            maxHeight * 0.55f
        }

        // The picture moves next to the panel, so changes can be seen right away.
        val covered = animateDpAsState(if (showPanel) panelSize else 0.dp, tween(PANEL_MILLIS), label = "picture")
        Box(
            Modifier.fillMaxSize().layout { measurable, constraints ->
                // Read here, so the slide only repeats the layout.
                val taken = if (inPictureInPicture) 0 else covered.value.roundToPx()
                val width = constraints.maxWidth - if (landscape) taken else 0
                val height = constraints.maxHeight - if (landscape) 0 else taken
                val placeable = measurable.measure(Constraints.fixed(width.coerceAtLeast(0), height.coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(0, 0) }
            },
        ) {
            video(PictureLayout(fitMode, if (showControls) ControlsHeight else 0.dp))
        }
        when {
            inPictureInPicture -> if (playback.error != null) SmallError(playback.error)
            playback.error != null -> PlaybackErrorScreen(uiState.title, playback.error, actions)
            locked -> {
                LoadingIndicator(playback)
                LockOverlay(onUnlock = { locked = false })
            }
            else -> ControlsOverlay(
                uiState = uiState,
                actions = actions,
                levels = levels,
                fitMode = fitMode,
                visible = showControls,
                canUsePictureInPicture = canUsePictureInPicture,
                onVisibleChange = { controlsVisible = it },
                onFitModeChange = { fitMode = it },
                onLock = { locked = true },
                onOpenPanel = { panelOpen = true },
            )
        }
        if (uiState.resumedFromMs != null && playback.error == null && !inPictureInPicture && !locked) {
            ResumeNotice(
                positionMs = uiState.resumedFromMs,
                ready = playback.status == PlaybackStatus.Ready,
                onStartOver = actions.onStartOver,
                onTimeout = actions.onResumeNoticeShown,
                // Between the title and the play button.
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .playerSafeArea()
                    .padding(start = 20.dp, end = 20.dp, top = 72.dp),
            )
        }
        SettingsPanel(
            open = showPanel,
            landscape = landscape,
            size = panelSize,
            insets = panelInsets,
            uiState = uiState,
            actions = actions,
            onClose = { panelOpen = false },
        )
    }
}

@Composable
private fun ControlsOverlay(
    uiState: PlayerUiState,
    actions: PlayerActions,
    levels: PlayerLevels,
    fitMode: FitMode,
    visible: Boolean,
    canUsePictureInPicture: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    onFitModeChange: (FitMode) -> Unit,
    onLock: () -> Unit,
    onOpenPanel: () -> Unit,
) {
    val playback = uiState.playback
    var busy by remember { mutableStateOf(false) }
    // Every use of a control starts the countdown again.
    var interactions by remember { mutableIntStateOf(0) }
    val gestures = rememberGestureState(
        playback = playback,
        levels = levels,
        actions = actions,
        onTap = { onVisibleChange(!visible) },
    )
    val timeout = LocalAccessibilityManager.current.hideDelay()

    LaunchedEffect(visible, playback.isPlaying, busy, interactions) {
        if (visible && playback.isPlaying && !busy) {
            delay(timeout)
            onVisibleChange(false)
        }
    }
    LaunchedEffect(playback.status) {
        if (playback.status == PlaybackStatus.Ended) onVisibleChange(true)
    }
    LaunchedEffect(visible) {
        while (visible) {
            levels.refresh()
            delay(LEVEL_INTERVAL_MS)
        }
    }

    val toggleLabel = stringResource(
        if (visible) R.string.player_hide_controls else R.string.player_show_controls,
    )
    val lastTap = remember { LastTap() }
    Box(Modifier.fillMaxSize().doubleTaps(lastTap, gestures)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .playerGestures(gestures, lastTap)
                .semantics {
                    onClick(toggleLabel) {
                        onVisibleChange(!visible)
                        true
                    }
                },
        )
        FadingControls(visible = visible && gestures.feedback == null) {
            fun counted(action: () -> Unit): () -> Unit = {
                interactions++
                action()
            }
            PlayerControls(
                title = uiState.title,
                playback = playback,
                fitMode = fitMode,
                levels = levels,
                canUsePictureInPicture = canUsePictureInPicture,
                actions = actions.copy(
                    onTogglePlay = counted(actions.onTogglePlay),
                    onPrevious = counted(actions.onPrevious),
                    onNext = counted(actions.onNext),
                    onSkipBack = counted(actions.onSkipBack),
                    onSkipForward = counted(actions.onSkipForward),
                ),
                controls = ControlActions(
                    onNextFitMode = counted { onFitModeChange(fitMode.next()) },
                    onLock = onLock,
                    onOpenPanel = onOpenPanel,
                    onSeekingChange = { busy = it },
                    onMenuChange = { busy = it },
                ),
            )
        }
    }
    gestures.feedback?.let { GestureFeedbackOverlay(it, levels) }
    if (gestures.feedback == null || gestures.feedback == GestureFeedback.Fast) LoadingIndicator(playback)
}

@Composable
private fun BoxScope.SettingsPanel(
    open: Boolean,
    landscape: Boolean,
    size: Dp,
    insets: WindowInsets,
    uiState: PlayerUiState,
    actions: PlayerActions,
    onClose: () -> Unit,
) {
    BackHandler(enabled = open, onBack = onClose)
    if (open) {
        // A tap outside closes the panel.
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.action_close),
                onClick = onClose,
            ),
        )
    }
    val slide = tween<IntOffset>(PANEL_MILLIS)
    AnimatedVisibility(
        visible = open,
        enter = if (landscape) slideInHorizontally(slide) { it } else slideInVertically(slide) { it },
        exit = if (landscape) slideOutHorizontally(slide) { it } else slideOutVertically(slide) { it },
        modifier = Modifier.align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter),
    ) {
        PlayerPanel(
            uiState = uiState,
            actions = actions,
            onClose = onClose,
            insets = insets,
            modifier = Modifier
                .then(
                    if (landscape) {
                        Modifier.width(size).fillMaxHeight()
                    } else {
                        Modifier.height(size).fillMaxWidth()
                    },
                )
                // Taps between the rows must not reach the layer that closes the panel.
                .pointerInput(Unit) { detectTapGestures {} },
        )
    }
}

@Composable
private fun LoadingIndicator(playback: PlaybackState) {
    // Most jumps load faster than this, and a flashing circle would only disturb.
    var late by remember { mutableStateOf(false) }
    val loading = playback.status == PlaybackStatus.Loading
    LaunchedEffect(loading) {
        if (loading) delay(LOADING_DELAY_MS)
        late = loading
    }
    if (!loading || !late) return
    val description = stringResource(R.string.player_loading)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(88.dp).semantics { contentDescription = description },
            color = MatineeTheme.colors.textPrimary,
            strokeWidth = 2.dp,
        )
    }
}

/** How long controls stay. Accessibility services can ask for more time. */
internal fun AccessibilityManager?.hideDelay(): Long = this?.calculateRecommendedTimeoutMillis(
    originalTimeoutMillis = HIDE_DELAY_MS,
    containsIcons = true,
    containsText = true,
    containsControls = true,
) ?: HIDE_DELAY_MS

private const val HIDE_DELAY_MS = 3_000L
private const val LEVEL_INTERVAL_MS = 500L
private const val PANEL_MILLIS = 220
private const val LOADING_DELAY_MS = 300L
private val PanelWidth = 360.dp

/** The seek bar and the row below it. */
private val ControlsHeight = 110.dp

@Composable
private fun SmallError(error: PlaybackError) {
    Box(
        modifier = Modifier.fillMaxSize().background(MatineeTheme.colors.background).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(error.text().title),
            style = MatineeTheme.typography.badge,
            color = MatineeTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PlaybackErrorScreen(title: String, error: PlaybackError, actions: PlayerActions) {
    val text = error.text()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatineeTheme.colors.background)
            .playerSafeArea(),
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
