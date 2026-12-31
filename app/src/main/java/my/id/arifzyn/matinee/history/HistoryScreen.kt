package my.id.arifzyn.matinee.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.ErrorState
import my.id.arifzyn.matinee.core.components.LoadingState
import my.id.arifzyn.matinee.core.components.MatineeDialog
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.SubScreenHeader
import my.id.arifzyn.matinee.core.components.SwitchRow
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.core.thumbnail.ThumbnailRow
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.history.data.thumbnail
import my.id.arifzyn.matinee.history.data.toPlayableItem
import my.id.arifzyn.matinee.player.PlayerActivity

internal const val HISTORY_ROUTE = "history"

data class HistoryActions(
    val onBack: () -> Unit = {},
    val onPlay: (WatchedVideo) -> Unit = {},
    val onDelete: (WatchedVideo) -> Unit = {},
    val onClear: () -> Unit = {},
    val onPause: (Boolean) -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
fun HistoryRoute(onBack: () -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    HistoryScreen(
        uiState = uiState,
        actions = HistoryActions(
            onBack = onBack,
            onPlay = { context.startActivity(PlayerActivity.intent(context, it.toPlayableItem())) },
            onDelete = viewModel::delete,
            onClear = viewModel::clear,
            onPause = viewModel::setPaused,
            onRetry = viewModel::retry,
        ),
    )
}

@Composable
fun HistoryScreen(uiState: HistoryUiState, actions: HistoryActions, modifier: Modifier = Modifier) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val ready = uiState as? HistoryUiState.Ready

    Column(modifier.fillMaxSize()) {
        SubScreenHeader(title = stringResource(R.string.history_title), onBack = actions.onBack) {
            if (ready != null && ready.videos.isNotEmpty()) {
                MatineeIconButton(
                    icon = R.drawable.ic_trash,
                    description = stringResource(R.string.history_clear),
                    onClick = { confirmClear = true },
                )
            }
        }
        HorizontalDivider(color = MatineeTheme.colors.divider)
        when (uiState) {
            HistoryUiState.Loading -> LoadingState(stringResource(R.string.history_loading))
            HistoryUiState.Failed -> ErrorState(
                title = stringResource(R.string.history_failed_title),
                message = stringResource(R.string.history_failed_message),
                onRetry = actions.onRetry,
            )
            is HistoryUiState.Ready -> if (uiState.videos.isEmpty()) {
                PauseSwitch(uiState.paused, actions.onPause)
                EmptyState(
                    icon = R.drawable.ic_history,
                    title = stringResource(R.string.history_empty_title),
                    message = stringResource(R.string.history_empty_message),
                )
            } else {
                HistoryList(uiState, actions)
            }
        }
    }
    if (confirmClear) {
        MatineeDialog(
            title = stringResource(R.string.history_clear_title),
            confirmLabel = stringResource(R.string.video_delete),
            onConfirm = {
                confirmClear = false
                actions.onClear()
            },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { confirmClear = false },
        ) {
            Text(
                text = stringResource(R.string.history_clear_message),
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun HistoryList(uiState: HistoryUiState.Ready, actions: HistoryActions) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
        item(key = "pause", contentType = "pause") { PauseSwitch(uiState.paused, actions.onPause) }
        items(uiState.videos, key = { it.id }, contentType = { "video" }) { video ->
            ThumbnailRow(
                thumbnail = remember(video.id) { video.thumbnail() },
                title = video.title,
                meta = video.meta(),
                onClick = { actions.onPlay(video) },
                badge = video.durationMs?.let(::formatTime),
                icon = if (video.type == SourceType.Local) R.drawable.ic_square_play else R.drawable.ic_link,
                trailing = {
                    MatineeIconButton(
                        icon = R.drawable.ic_x,
                        description = stringResource(R.string.history_delete, video.title),
                        onClick = { actions.onDelete(video) },
                        tint = MatineeTheme.colors.textSecondary,
                    )
                },
            )
        }
    }
}

@Composable
private fun PauseSwitch(paused: Boolean, onChange: (Boolean) -> Unit) = SwitchRow(
    title = stringResource(R.string.history_pause),
    description = stringResource(R.string.history_pause_description),
    checked = paused,
    onChange = onChange,
)

@Composable
private fun WatchedVideo.meta(): String {
    val date = remember(watchedAtMs) { formatDate(watchedAtMs) }
    return when {
        finished -> stringResource(R.string.history_finished, date)
        positionMs > 0 -> stringResource(R.string.history_position, formatTime(positionMs), date)
        else -> date
    }
}

private fun formatDate(epochMs: Long): String = DateTimeFormatter
    .ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(Locale.forLanguageTag("id-ID"))
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochMilli(epochMs))
