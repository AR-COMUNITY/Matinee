package my.id.arifzyn.matinee.online

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.LinkRow
import my.id.arifzyn.matinee.core.components.MatineeDialog
import my.id.arifzyn.matinee.core.components.MatineeSnackbarHost
import my.id.arifzyn.matinee.core.components.MatineeTextField
import my.id.arifzyn.matinee.core.components.ScreenTitle
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.online.data.SavedLink

data class OnlineActions(
    val onPlay: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onOpenDownloads: () -> Unit = {},
    val onConfirmSave: (String) -> Unit = {},
    val onCancelSave: () -> Unit = {},
    val onPaste: () -> Unit = {},
    val onClearUrl: () -> Unit = {},
    val onChooseType: (SourceType) -> Unit = {},
    val onToggleHeaders: () -> Unit = {},
    val onAddHeader: () -> Unit = {},
    val onRemoveHeader: (HeaderField) -> Unit = {},
    val onCancelEdit: () -> Unit = {},
    val onPlayLink: (SavedLink) -> Unit = {},
    val onEditLink: (SavedLink) -> Unit = {},
    val onCopyLink: (SavedLink) -> Unit = {},
    val onDownloadLink: (SavedLink) -> Unit = {},
    val onDeleteLink: (SavedLink) -> Unit = {},
    val onRetryLinks: () -> Unit = {},
)

@Composable
fun OnlineScreen(
    uiState: OnlineUiState,
    form: LinkFormState,
    actions: OnlineActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    BackHandler(enabled = uiState.form.editing != null, onBack = actions.onCancelEdit)

    Box(modifier = modifier.fillMaxSize().imePadding()) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "form") {
                Column {
                    ScreenTitle(text = stringResource(R.string.nav_online))
                    LinkForm(uiState.form, form, actions)
                }
            }
            item(key = "downloads") {
                LinkRow(
                    title = stringResource(R.string.downloads_title),
                    description = stringResource(R.string.downloads_description),
                    onClick = actions.onOpenDownloads,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
            item(key = "heading") {
                Text(
                    text = stringResource(R.string.online_saved),
                    style = MatineeTheme.typography.sectionTitle,
                    color = MatineeTheme.colors.textPrimary,
                    modifier = Modifier
                        .padding(horizontal = Dimens.ScreenPadding)
                        .padding(top = 18.dp, bottom = 6.dp)
                        .semantics { heading() },
                )
            }
            when (val links = uiState.links) {
                // Reading a few rows is too quick for a loading indicator to be useful.
                LinksState.Loading -> Unit
                LinksState.Failed -> item(key = "failed") { LinksFailed(actions.onRetryLinks) }
                is LinksState.Ready -> if (links.links.isEmpty()) {
                    item(key = "empty") {
                        LinksMessage(
                            title = stringResource(R.string.online_empty_title),
                            message = stringResource(R.string.online_empty_message),
                        )
                    }
                } else {
                    items(items = links.links, key = { it.id }, contentType = { "link" }) { link ->
                        SavedLinkRow(link, actions, Modifier.animateItem())
                    }
                }
            }
        }
        MatineeSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    uiState.form.suggestedName?.let { name ->
        NameDialog(name, actions.onConfirmSave, actions.onCancelSave)
    }
}

@Composable
private fun NameDialog(suggested: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val name = rememberTextFieldState(suggested)
    MatineeDialog(
        title = stringResource(R.string.online_save_title),
        confirmLabel = stringResource(R.string.online_save),
        onConfirm = { onConfirm(name.text.toString()) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
    ) {
        MatineeTextField(
            state = name,
            label = stringResource(R.string.online_name),
            placeholder = suggested,
            onKeyboardAction = { onConfirm(name.text.toString()) },
            // The dialog has the same color as a field.
            containerColor = MatineeTheme.colors.background,
        )
    }
}

@Composable
private fun LinksFailed(onRetry: () -> Unit) {
    Column {
        LinksMessage(
            title = stringResource(R.string.online_links_failed_title),
            message = stringResource(R.string.online_links_failed_message),
        )
        SecondaryButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
        )
    }
}

@Composable
private fun LinksMessage(title: String, message: String) {
    Column(
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
        )
        Text(
            text = message,
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
        )
    }
}
