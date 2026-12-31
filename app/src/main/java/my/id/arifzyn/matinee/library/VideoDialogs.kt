package my.id.arifzyn.matinee.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.library.data.Video

@Composable
internal fun VideoDetailsDialog(video: Video, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(stringResource(R.string.action_close), onDismiss) },
        title = { DialogTitle(stringResource(R.string.video_details)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Detail(
                    stringResource(R.string.video_details_name),
                    video.fileName.ifBlank { stringResource(R.string.library_untitled) },
                )
                Detail(stringResource(R.string.video_details_folder), folderName(video.folderName))
                Detail(stringResource(R.string.video_details_size), formatSize(video.sizeBytes))
                video.durationMs?.let {
                    Detail(stringResource(R.string.video_details_duration), formatTime(it))
                }
                if (video.width != null && video.height != null) {
                    Detail(
                        stringResource(R.string.video_details_resolution),
                        stringResource(R.string.video_details_resolution_value, video.width, video.height),
                    )
                }
                Detail(stringResource(R.string.video_details_date), formatDate(video.dateAddedSeconds))
            }
        },
        shape = MatineeTheme.shapes.control,
        containerColor = MatineeTheme.colors.surface,
        tonalElevation = 0.dp,
    )
}

@Composable
internal fun DeleteDialog(video: Video, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(stringResource(R.string.video_delete), onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.action_cancel), onDismiss) },
        title = { DialogTitle(stringResource(R.string.video_delete_title)) },
        text = {
            Text(
                text = stringResource(
                    R.string.video_delete_message,
                    video.title.ifBlank { stringResource(R.string.library_untitled) },
                ),
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textSecondary,
            )
        },
        shape = MatineeTheme.shapes.control,
        containerColor = MatineeTheme.colors.surface,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        style = MatineeTheme.typography.sectionTitle,
        color = MatineeTheme.colors.textPrimary,
    )
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, shape = MatineeTheme.shapes.control) {
        Text(text = text, style = MatineeTheme.typography.button, color = MatineeTheme.colors.textPrimary)
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = label,
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
        )
        Text(
            text = value,
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
        )
    }
}

private fun formatDate(epochSeconds: Long): String = DateTimeFormatter
    .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(Locale.forLanguageTag("id-ID"))
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochSecond(epochSeconds))
