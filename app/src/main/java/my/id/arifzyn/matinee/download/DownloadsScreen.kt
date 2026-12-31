package my.id.arifzyn.matinee.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.ErrorState
import my.id.arifzyn.matinee.core.components.LoadingState
import my.id.arifzyn.matinee.core.components.MatineeDialog
import my.id.arifzyn.matinee.core.components.SubScreenHeader
import my.id.arifzyn.matinee.core.components.SwitchRow
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.download.data.DownloadStatus
import my.id.arifzyn.matinee.download.data.VideoDownload
import my.id.arifzyn.matinee.download.data.toPlayableItem
import my.id.arifzyn.matinee.player.PlayerActivity

internal const val DOWNLOADS_ROUTE = "downloads"

data class DownloadsActions(
    val onBack: () -> Unit = {},
    val onPlay: (VideoDownload) -> Unit = {},
    val onPause: (VideoDownload) -> Unit = {},
    val onResume: (VideoDownload) -> Unit = {},
    val onRetry: (VideoDownload) -> Unit = {},
    val onDelete: (VideoDownload) -> Unit = {},
    val onWifiOnly: (Boolean) -> Unit = {},
    val onReload: () -> Unit = {},
)

@Composable
fun DownloadsRoute(onBack: () -> Unit, viewModel: DownloadsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    DownloadsScreen(
        uiState = uiState,
        actions = DownloadsActions(
            onBack = onBack,
            onPlay = { context.startActivity(PlayerActivity.intent(context, it.toPlayableItem())) },
            onPause = viewModel::pause,
            onResume = viewModel::resume,
            onRetry = viewModel::retry,
            onDelete = viewModel::delete,
            onWifiOnly = viewModel::setWifiOnly,
            onReload = viewModel::reload,
        ),
    )
}

@Composable
fun DownloadsScreen(uiState: DownloadsUiState, actions: DownloadsActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        SubScreenHeader(title = stringResource(R.string.downloads_title), onBack = actions.onBack)
        HorizontalDivider(color = MatineeTheme.colors.divider)
        when (uiState) {
            DownloadsUiState.Loading -> LoadingState(stringResource(R.string.downloads_loading))
            DownloadsUiState.Failed -> ErrorState(
                title = stringResource(R.string.downloads_failed_title),
                message = stringResource(R.string.downloads_failed_message),
                onRetry = actions.onReload,
            )
            is DownloadsUiState.Ready -> DownloadList(uiState, actions)
        }
    }
}

@Composable
private fun DownloadList(uiState: DownloadsUiState.Ready, actions: DownloadsActions) {
    var removing by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "wifi", contentType = "settings") {
            SwitchRow(
                title = stringResource(R.string.downloads_wifi_only),
                description = stringResource(R.string.downloads_wifi_only_description),
                checked = uiState.wifiOnly,
                onChange = actions.onWifiOnly,
            )
        }
        item(key = "storage", contentType = "storage") { Storage(uiState.usedBytes, uiState.freeBytes) }
        if (uiState.downloads.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyState(
                    icon = R.drawable.ic_download,
                    title = stringResource(R.string.downloads_empty_title),
                    message = stringResource(R.string.downloads_empty_message),
                    scrolls = false,
                )
            }
        } else {
            items(uiState.downloads, key = { it.id }, contentType = { "download" }) { download ->
                DownloadRow(download, actions, onRemove = { removing = download.id }, Modifier.animateItem())
            }
        }
    }
    uiState.downloads.find { it.id == removing }?.let { download ->
        RemoveDialog(
            download = download,
            onConfirm = {
                removing = null
                actions.onDelete(download)
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun Storage(usedBytes: Long, freeBytes: Long) {
    Column(
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding).padding(top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = stringResource(R.string.downloads_storage, formatSize(usedBytes), formatSize(freeBytes)),
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
        )
        Text(
            text = stringResource(R.string.downloads_private),
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun RemoveDialog(download: VideoDownload, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val finished = download.status == DownloadStatus.Finished
    MatineeDialog(
        title = stringResource(if (finished) R.string.download_delete_title else R.string.download_cancel_title),
        confirmLabel = stringResource(if (finished) R.string.video_delete else R.string.download_cancel_confirm),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.action_back),
        onDismiss = onDismiss,
    ) {
        Text(
            text = stringResource(
                if (finished) R.string.download_delete_message else R.string.download_cancel_message,
                download.details.title,
            ),
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textSecondary,
        )
    }
}
