package my.id.arifzyn.matinee.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.backup.data.BackupSummary
import my.id.arifzyn.matinee.core.components.MatineeDialog
import my.id.arifzyn.matinee.core.components.MatineeTextField
import my.id.arifzyn.matinee.core.format.formatDate
import my.id.arifzyn.matinee.core.theme.MatineeTheme

const val MIN_PASSWORD_LENGTH = 8

data class BackupActions(
    /** Null saves without a password. */
    val onPassword: (String?) -> Unit = {},
    val onUnlock: (String) -> Unit = {},
    val onRestore: (needsAccess: Boolean) -> Unit = {},
    val onClose: () -> Unit = {},
)

@Composable
fun BackupDialogs(uiState: BackupUiState, actions: BackupActions) {
    when (uiState) {
        BackupUiState.Closed -> Unit
        BackupUiState.Working -> MatineeDialog(
            title = stringResource(R.string.backup_section),
            confirmLabel = stringResource(R.string.action_cancel),
            onConfirm = actions.onClose,
            // A tap next to the dialog must not stop a file from being written.
            onDismiss = {},
        ) {
            WorkingMessage()
        }
        BackupUiState.NothingToSave ->
            Notice(R.string.backup_save, actions.onClose) { Message(stringResource(R.string.backup_nothing)) }
        is BackupUiState.ChoosePassword -> ChoosePasswordDialog(uiState, actions)
        is BackupUiState.Saved -> Notice(R.string.backup_saved_title, actions.onClose) {
            Message(uiState.summary.text(), color = MatineeTheme.colors.textPrimary)
            Message(stringResource(R.string.backup_saved_message))
        }
        is BackupUiState.AskPassword -> AskPasswordDialog(uiState.wasWrong, actions)
        is BackupUiState.Review -> ReviewDialog(uiState, actions)
        is BackupUiState.Restored -> RestoredDialog(uiState, actions.onClose)
        is BackupUiState.Failed ->
            Notice(R.string.backup_failed_title, actions.onClose) { Message(stringResource(uiState.problem.message())) }
    }
}

@Composable
private fun ChoosePasswordDialog(uiState: BackupUiState.ChoosePassword, actions: BackupActions) {
    val password = rememberUnsavedTextFieldState()
    val repeated = rememberUnsavedTextFieldState()
    var problem by remember { mutableStateOf<Int?>(null) }
    MatineeDialog(
        title = stringResource(R.string.backup_save),
        confirmLabel = stringResource(R.string.backup_choose_place),
        onConfirm = {
            val text = password.text.toString()
            problem = when {
                text != repeated.text.toString() -> R.string.backup_password_differs
                text.isNotEmpty() && text.length < MIN_PASSWORD_LENGTH -> R.string.backup_password_short
                else -> null
            }
            if (problem == null) actions.onPassword(text.ifEmpty { null })
        },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = actions.onClose,
    ) {
        Body {
            Message(uiState.summary.text(), color = MatineeTheme.colors.textPrimary)
            if (uiState.leftOut > 0) {
                Message(pluralStringResource(R.plurals.backup_left_out, uiState.leftOut, uiState.leftOut))
            }
            Message(stringResource(R.string.backup_without_downloads))
            // Above the fields, because the keyboard or a low screen hides what is below them.
            Message(
                stringResource(
                    if (password.text.isEmpty()) R.string.backup_unprotected else R.string.backup_password_hint,
                ),
            )
            PasswordField(password, stringResource(R.string.backup_password))
            PasswordField(
                state = repeated,
                label = stringResource(R.string.backup_password_repeat),
                errorText = problem?.let { stringResource(it, MIN_PASSWORD_LENGTH) },
            )
        }
    }
}

@Composable
private fun AskPasswordDialog(wasWrong: Boolean, actions: BackupActions) {
    val password = rememberUnsavedTextFieldState()
    MatineeDialog(
        title = stringResource(R.string.backup_locked_title),
        confirmLabel = stringResource(R.string.backup_unlock),
        confirmEnabled = password.text.isNotEmpty(),
        onConfirm = { actions.onUnlock(password.text.toString()) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = actions.onClose,
    ) {
        Body {
            PasswordField(
                state = password,
                label = stringResource(R.string.backup_password_enter),
                errorText = if (wasWrong) stringResource(R.string.backup_password_wrong) else null,
            )
        }
    }
}

@Composable
private fun ReviewDialog(uiState: BackupUiState.Review, actions: BackupActions) {
    MatineeDialog(
        title = stringResource(R.string.backup_restore),
        confirmLabel = stringResource(R.string.backup_restore_confirm),
        onConfirm = { actions.onRestore(uiState.needsAccess) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = actions.onClose,
    ) {
        Body {
            Message(uiState.summary.text(), color = MatineeTheme.colors.textPrimary)
            Message(stringResource(R.string.backup_created, formatDate(uiState.createdAtMs)))
            Message(stringResource(R.string.backup_merge))
            if (uiState.needsAccess) Message(stringResource(R.string.backup_needs_access))
        }
    }
}

@Composable
private fun RestoredDialog(uiState: BackupUiState.Restored, onClose: () -> Unit) {
    val (added, missing) = uiState.result
    Notice(R.string.backup_restored_title, onClose) {
        Message(
            text = if (added.isEmpty) {
                stringResource(R.string.backup_nothing_new)
            } else {
                stringResource(R.string.backup_added, added.text())
            },
            color = MatineeTheme.colors.textPrimary,
        )
        if (missing > 0) {
            Message(pluralStringResource(R.plurals.backup_missing, missing, missing))
            Message(
                stringResource(
                    if (uiState.hasFullAccess) R.string.backup_missing_hint else R.string.backup_missing_access,
                ),
            )
        }
    }
}

@Composable
private fun Notice(title: Int, onClose: () -> Unit, content: @Composable () -> Unit) {
    MatineeDialog(
        title = stringResource(title),
        confirmLabel = stringResource(R.string.action_close),
        onConfirm = onClose,
        onDismiss = onClose,
    ) {
        Body(content)
    }
}

@Composable
private fun Body(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun WorkingMessage() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = MatineeTheme.colors.textSecondary,
            strokeWidth = 2.dp,
        )
        Message(
            text = stringResource(R.string.backup_working),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Unlike rememberTextFieldState, this keeps passwords out of the saved instance state. */
@Composable
private fun rememberUnsavedTextFieldState() = remember { TextFieldState() }

@Composable
private fun PasswordField(
    state: TextFieldState,
    label: String,
    errorText: String? = null,
) {
    MatineeTextField(
        state = state,
        label = label,
        errorText = errorText,
        secure = true,
        containerColor = MatineeTheme.colors.background,
    )
}

@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MatineeTheme.colors.textSecondary,
) {
    Text(text = text, style = MatineeTheme.typography.metadata, color = color, modifier = modifier)
}

@Composable
private fun BackupSummary.text() = stringResource(R.string.backup_summary, links, history, favorites)

private fun BackupProblem.message(): Int = when (this) {
    BackupProblem.NotSaved -> R.string.backup_error_not_saved
    BackupProblem.NotOpened -> R.string.backup_error_not_opened
    BackupProblem.NotABackup -> R.string.backup_error_not_a_backup
    BackupProblem.TooNew -> R.string.backup_error_too_new
    BackupProblem.NotRestored -> R.string.backup_error_not_restored
    BackupProblem.NoPicker -> R.string.backup_error_no_picker
    BackupProblem.DataUnreadable -> R.string.history_failed_message
}
