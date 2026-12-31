package my.id.arifzyn.matinee.download

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.download.data.DownloadFailure
import my.id.arifzyn.matinee.download.data.DownloadStatus
import my.id.arifzyn.matinee.download.data.VideoDownload

@Composable
internal fun DownloadRow(
    download: VideoDownload,
    actions: DownloadsActions,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val finished = download.status == DownloadStatus.Finished
    Column(modifier) {
        Row(
            modifier = Modifier
                .clickable(enabled = finished) { actions.onPlay(download) }
                .heightIn(min = 74.dp)
                .padding(start = Dimens.ScreenPadding, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = download.details.title,
                    style = MatineeTheme.typography.rowTitle,
                    color = MatineeTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = download.meta(),
                    style = MatineeTheme.typography.metadata,
                    color = MatineeTheme.colors.textSecondary,
                )
                if (!finished && download.percent != null) Progress(download.percent)
            }
            MainAction(download, actions)
            MatineeIconButton(
                icon = if (finished) R.drawable.ic_trash else R.drawable.ic_x,
                description = stringResource(
                    if (finished) R.string.download_delete_named else R.string.download_cancel_named,
                    download.details.title,
                ),
                onClick = onRemove,
                tint = MatineeTheme.colors.textSecondary,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = Dimens.ScreenPadding),
            color = MatineeTheme.colors.divider,
        )
    }
}

/** Off-white, because the accent is kept for the progress of playback. */
@Composable
private fun Progress(percent: Float) = LinearProgressIndicator(
    progress = { percent / 100 },
    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 8.dp),
    color = MatineeTheme.colors.textPrimary,
    trackColor = MatineeTheme.colors.divider,
    strokeCap = StrokeCap.Butt,
    gapSize = 0.dp,
    drawStopIndicator = {},
)

@Composable
private fun MainAction(download: VideoDownload, actions: DownloadsActions) = when (download.status) {
    DownloadStatus.Finished -> Unit
    DownloadStatus.Paused -> ActionButton(
        R.drawable.ic_play,
        R.string.download_resume_named,
        download,
        actions.onResume,
    )
    DownloadStatus.Failed -> ActionButton(
        R.drawable.ic_rotate_ccw,
        R.string.download_retry_named,
        download,
        actions.onRetry,
    )
    else -> ActionButton(R.drawable.ic_pause, R.string.download_pause_named, download, actions.onPause)
}

@Composable
private fun ActionButton(icon: Int, label: Int, download: VideoDownload, onClick: (VideoDownload) -> Unit) =
    MatineeIconButton(
        icon = icon,
        description = stringResource(label, download.details.title),
        onClick = { onClick(download) },
    )

@Composable
private fun VideoDownload.meta(): String = when (status) {
    DownloadStatus.Failed -> stringResource((failure ?: DownloadFailure.Unknown).message())
    DownloadStatus.Finished -> listOfNotNull(
        details.lines?.let { stringResource(R.string.track_lines, it) },
        formatSize(downloadedBytes),
    ).joinToString()
    DownloadStatus.Downloading -> progress()
    DownloadStatus.Paused -> stringResource(R.string.download_paused) + ", " + progress()
    DownloadStatus.Queued -> stringResource(R.string.download_queued)
    DownloadStatus.WaitingForWifi -> stringResource(R.string.download_waiting_wifi)
    DownloadStatus.WaitingForConnection -> stringResource(R.string.download_waiting_connection)
}

@Composable
private fun VideoDownload.progress(): String = listOfNotNull(
    percent?.let { stringResource(R.string.download_percent, it.toInt()) },
    if (totalBytes == null) {
        formatSize(downloadedBytes)
    } else {
        stringResource(R.string.download_size_of, formatSize(downloadedBytes), formatSize(totalBytes))
    },
).joinToString()
