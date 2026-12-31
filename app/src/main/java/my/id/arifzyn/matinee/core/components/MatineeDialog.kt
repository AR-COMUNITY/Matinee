package my.id.arifzyn.matinee.core.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Composable
fun MatineeDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String? = null,
    confirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(confirmLabel, onConfirm, confirmEnabled) },
        dismissButton = dismissLabel?.let { { DialogButton(it, onDismiss) } },
        title = {
            Text(
                text = title,
                style = MatineeTheme.typography.sectionTitle,
                color = MatineeTheme.colors.textPrimary,
            )
        },
        text = content,
        shape = MatineeTheme.shapes.control,
        containerColor = MatineeTheme.colors.surface,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, shape = MatineeTheme.shapes.control) {
        Text(
            text = text,
            style = MatineeTheme.typography.button,
            color = if (enabled) MatineeTheme.colors.textPrimary else MatineeTheme.colors.textSecondary,
        )
    }
}
