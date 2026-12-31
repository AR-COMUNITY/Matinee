package my.id.arifzyn.matinee.download

import android.Manifest.permission.POST_NOTIFICATIONS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.app.needsNotificationPermission
import my.id.arifzyn.matinee.core.components.MatineeDialog
import my.id.arifzyn.matinee.core.components.OptionRow
import my.id.arifzyn.matinee.core.components.name
import my.id.arifzyn.matinee.core.components.note
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.playback.TrackChoice
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.download.data.DownloadProblem

data class StartDownloadActions(
    val onChoose: (TrackChoice) -> Unit = {},
    val onStart: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onOpenDownloads: () -> Unit = {},
)

/** The dialogs between a tap on Unduh and the start of the download. */
@Composable
fun StartDownload(viewModel: StartDownloadViewModel, onOpenDownloads: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openDownloads by rememberUpdatedState(onOpenDownloads)
    // Downloads run without the permission too. Only the notification can be missing.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(viewModel) {
        viewModel.started.collect { started ->
            if (started.firstTime && context.needsNotificationPermission()) notifications.launch(POST_NOTIFICATIONS)
            openDownloads()
        }
    }
    StartDownloadDialog(
        uiState = uiState,
        actions = StartDownloadActions(
            onChoose = viewModel::choose,
            onStart = viewModel::start,
            onClose = viewModel::close,
            onRetry = viewModel::retry,
            onOpenDownloads = {
                viewModel.close()
                onOpenDownloads()
            },
        ),
    )
}

@Composable
fun StartDownloadDialog(uiState: StartDownloadUiState, actions: StartDownloadActions) {
    when (uiState) {
        StartDownloadUiState.Closed -> Unit
        is StartDownloadUiState.Checking -> MatineeDialog(
            title = stringResource(R.string.download_start_title),
            confirmLabel = stringResource(R.string.action_cancel),
            onConfirm = actions.onClose,
            onDismiss = actions.onClose,
        ) {
            CheckingMessage()
        }
        is StartDownloadUiState.Refused -> RefusedDialog(uiState.problem, actions)
        is StartDownloadUiState.Choosing -> MatineeDialog(
            title = stringResource(R.string.download_start_title),
            confirmLabel = stringResource(R.string.download_action),
            confirmEnabled = uiState.hasSpace,
            onConfirm = actions.onStart,
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = actions.onClose,
        ) {
            Choices(uiState, actions.onChoose)
        }
    }
}

@Composable
private fun CheckingMessage() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = MatineeTheme.colors.textSecondary,
            strokeWidth = 2.dp,
        )
        Message(stringResource(R.string.download_checking), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

@Composable
private fun RefusedDialog(problem: DownloadProblem, actions: StartDownloadActions) {
    val listed = problem == DownloadProblem.AlreadyListed
    // Trying again only helps when the server or the connection was the problem.
    val canRetry = problem == DownloadProblem.NoConnection || problem == DownloadProblem.LinkExpired
    MatineeDialog(
        title = stringResource(if (listed) R.string.download_listed_title else R.string.download_refused_title),
        confirmLabel = stringResource(
            when {
                listed -> R.string.download_open_list
                canRetry -> R.string.action_retry
                else -> R.string.action_close
            },
        ),
        onConfirm = when {
            listed -> actions.onOpenDownloads
            canRetry -> actions.onRetry
            else -> actions.onClose
        },
        dismissLabel = if (listed || canRetry) stringResource(R.string.action_close) else null,
        onDismiss = actions.onClose,
    ) {
        Message(stringResource(problem.message()), Modifier.verticalScroll(rememberScrollState()))
    }
}

@Composable
private fun Choices(uiState: StartDownloadUiState.Choosing, onChoose: (TrackChoice) -> Unit) {
    val options = uiState.options
    val choice = uiState.choice
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = uiState.title,
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Message(uiState.sizeText(), color = MatineeTheme.colors.textPrimary)
            Message(stringResource(R.string.download_free, formatSize(uiState.freeBytes)))
        }
        if (!uiState.hasSpace) {
            Message(
                text = stringResource(R.string.download_no_space),
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        // One quality or one language is no choice.
        if (options.qualities.size > 1) {
            Group(stringResource(R.string.panel_quality)) {
                options.qualities.forEach { quality ->
                    Option(quality.name(), "", choice.quality == quality.id) {
                        onChoose(choice.copy(quality = quality.id))
                    }
                }
            }
        }
        if (options.audio.size > 1) {
            Group(stringResource(R.string.panel_audio)) {
                options.audio.forEachIndexed { index, audio ->
                    Option(audio.name(index + 1), audio.note(), choice.audio == audio.id) {
                        onChoose(choice.copy(audio = audio.id))
                    }
                }
            }
        }
        if (options.subtitles.isNotEmpty()) {
            Group(stringResource(R.string.panel_subtitle)) {
                Option(stringResource(R.string.download_without_subtitle), "", choice.subtitle == null) {
                    onChoose(choice.copy(subtitle = null))
                }
                options.subtitles.forEachIndexed { index, subtitle ->
                    Option(subtitle.name(index + 1), subtitle.note(), choice.subtitle == subtitle.id) {
                        onChoose(choice.copy(subtitle = subtitle.id))
                    }
                }
            }
        }
        if (uiState.waitsForWifi) Message(stringResource(R.string.download_will_wait))
        Message(stringResource(R.string.downloads_private))
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.selectableGroup()) {
        Text(
            text = title,
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun Option(name: String, note: String, selected: Boolean, onClick: () -> Unit) =
    OptionRow(name = name, note = note, selected = selected, onClick = onClick, sidePadding = 0.dp)

@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MatineeTheme.colors.textSecondary,
) {
    Text(text = text, style = MatineeTheme.typography.metadata, color = color, modifier = modifier)
}

@Composable
private fun StartDownloadUiState.Choosing.sizeText(): String = when {
    sizeBytes == null -> stringResource(R.string.download_size_unknown)
    sizeIsExact -> stringResource(R.string.download_size, formatSize(sizeBytes))
    else -> stringResource(R.string.download_size_estimate, formatSize(sizeBytes))
}

private fun DownloadProblem.message(): Int = when (this) {
    DownloadProblem.Live -> R.string.download_refused_live
    DownloadProblem.Protected -> R.string.download_refused_protected
    DownloadProblem.LinkExpired -> R.string.download_refused_expired
    DownloadProblem.NoConnection -> R.string.download_refused_connection
    DownloadProblem.Unsupported -> R.string.download_refused_unsupported
    DownloadProblem.AlreadyListed -> R.string.download_listed_message
}
