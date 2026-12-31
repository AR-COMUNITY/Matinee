package my.id.arifzyn.matinee.online

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.core.content.getSystemService
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.download.StartDownload
import my.id.arifzyn.matinee.download.StartDownloadViewModel
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.player.PlayerActivity

/** [sharedLink] comes from another app. It fills the form, but never plays by itself. */
@Composable
fun OnlineRoute(
    sharedLink: String?,
    onSharedLinkTaken: () -> Unit,
    onOpenDownloads: () -> Unit,
    viewModel: OnlineViewModel = hiltViewModel(),
    downloader: StartDownloadViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val deleted = stringResource(R.string.online_deleted)
    val undo = stringResource(R.string.online_undo)

    LaunchedEffect(sharedLink) {
        if (sharedLink != null) {
            viewModel.openShared(sharedLink)
            onSharedLinkTaken()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is OnlineEvent.Play -> {
                    focus.clearFocus()
                    context.startActivity(PlayerActivity.intent(context, event.item))
                }
                is OnlineEvent.Download -> {
                    focus.clearFocus()
                    downloader.ask(event.item)
                }
                is OnlineEvent.Deleted -> launch {
                    // Only the last deletion can be undone, so a new one replaces the message.
                    snackbar.currentSnackbarData?.dismiss()
                    val result = snackbar.showSnackbar(deleted, undo, duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(event.link)
                }
                OnlineEvent.ShowForm -> launch { listState.animateScrollToItem(0) }
                OnlineEvent.NotSaved -> context.toast(R.string.online_not_saved)
            }
        }
    }

    OnlineScreen(
        uiState = uiState,
        form = viewModel.form,
        listState = listState,
        snackbar = snackbar,
        actions = OnlineActions(
            onPlay = viewModel::play,
            onSave = viewModel::save,
            onDownload = viewModel::download,
            onOpenDownloads = onOpenDownloads,
            onConfirmSave = viewModel::confirmSave,
            onCancelSave = viewModel::cancelSave,
            onPaste = {
                val text = context.clipboardText()
                if (text == null) context.toast(R.string.online_paste_empty) else viewModel.paste(text)
            },
            onClearUrl = viewModel::clearUrl,
            onChooseType = viewModel::chooseType,
            onToggleHeaders = viewModel::toggleHeaders,
            onAddHeader = viewModel::addHeader,
            onRemoveHeader = viewModel::removeHeader,
            onCancelEdit = viewModel::cancelEdit,
            onPlayLink = viewModel::play,
            onEditLink = viewModel::edit,
            onCopyLink = context::copy,
            onDownloadLink = viewModel::download,
            onDeleteLink = viewModel::delete,
            onRetryLinks = viewModel::retryLinks,
        ),
    )
    StartDownload(downloader, onOpenDownloads)
}

/** Only called from the paste button. The app never looks at the clipboard by itself. */
private fun Context.clipboardText(): String? = getSystemService<ClipboardManager>()
    ?.primaryClip
    ?.takeIf { it.itemCount > 0 }
    ?.getItemAt(0)
    ?.coerceToText(this)
    ?.toString()
    ?.takeIf { it.isNotBlank() }

private fun Context.copy(link: SavedLink) {
    val clip = ClipData.newPlainText(null, link.url)
    val systemConfirms = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (systemConfirms) {
        // The link can contain a token, so Android should not show it in its preview.
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    getSystemService<ClipboardManager>()?.setPrimaryClip(clip)
    if (!systemConfirms) toast(R.string.online_copied)
}

private fun Context.toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
