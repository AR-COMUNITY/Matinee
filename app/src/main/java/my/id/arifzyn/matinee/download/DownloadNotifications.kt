package my.id.arifzyn.matinee.download

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.util.NotificationUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import my.id.arifzyn.matinee.MainActivity
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.download.data.DownloadFailure
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.download.data.details

/** One notification for the running download, and one for each that stopped or finished. */
@OptIn(UnstableApi::class)
class DownloadNotifications @Inject constructor(@param:ApplicationContext private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun running(downloads: List<Download>, notMetRequirements: Int): Notification {
        val active = downloads.firstOrNull { it.state == Download.STATE_DOWNLOADING }
        val waiting = downloads.filter { it.state == Download.STATE_QUEUED }
        val builder = base().setOngoing(true).setOnlyAlertOnce(true).setProgress(0, 0, false)
        when {
            active != null -> {
                val percent = active.percentDownloaded
                builder
                    .setContentTitle(active.request.details().title)
                    .setContentText(active.progressText(waiting.size))
                    .setProgress(MAX_PERCENT, percent.toInt().coerceAtLeast(0), percent < 0)
                    .addAction(pause(active))
                    .addAction(delete(active, R.string.action_cancel))
            }
            waiting.isNotEmpty() -> builder
                .setContentTitle(waiting.first().request.details().title)
                .setContentText(context.getString(waitingText(notMetRequirements)))
                .addAction(pause(waiting.first()))
                .addAction(delete(waiting.first(), R.string.action_cancel))
            else -> builder
                .setContentTitle(context.getString(R.string.downloads_title))
                .setContentText(context.getString(R.string.download_updating))
        }
        return builder.build()
    }

    /** [failure] says why a failed download stopped. */
    fun update(download: Download, failure: DownloadFailure?) {
        val builder = base().setContentTitle(download.request.details().title).setAutoCancel(true)
        when (download.state) {
            Download.STATE_STOPPED -> builder
                .setContentText(context.getString(R.string.download_paused))
                .addAction(resume(download))
                .addAction(delete(download, R.string.action_cancel))
            Download.STATE_FAILED -> {
                val reason = context.getString((failure ?: DownloadFailure.Unknown).message())
                builder
                    .setContentText(reason)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
                    .addAction(retry(download))
                    .addAction(delete(download, R.string.video_delete))
            }
            Download.STATE_COMPLETED -> builder.setContentText(context.getString(R.string.download_finished))
            else -> return cancel(download.request.id)
        }
        // The first download of a new installation can end here before the service made the channel.
        NotificationUtil.createNotificationChannel(
            context,
            CHANNEL,
            R.string.downloads_title,
            /* descriptionResourceId = */ 0,
            NotificationUtil.IMPORTANCE_LOW,
        )
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            manager.notify(download.request.id, STOPPED_ID, builder.build())
        }
    }

    fun cancel(id: String) = manager.cancel(id, STOPPED_ID)

    private fun base() = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_download)
        .setContentIntent(openDownloads())
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun Download.progressText(waiting: Int): String {
        val size = if (contentLength > 0) {
            context.getString(R.string.download_size_of, formatSize(bytesDownloaded), formatSize(contentLength))
        } else {
            formatSize(bytesDownloaded)
        }
        if (waiting == 0) return size
        return context.getString(R.string.download_more_waiting, size, waiting)
    }

    private fun waitingText(notMet: Int) = when {
        notMet and Requirements.NETWORK_UNMETERED != 0 -> R.string.download_waiting_wifi
        notMet and Requirements.NETWORK != 0 -> R.string.download_waiting_connection
        else -> R.string.download_queued
    }

    private fun openDownloads() = PendingIntent.getActivity(
        context,
        0,
        MainActivity.downloadsIntent(context),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun pause(download: Download) = action(
        R.string.player_pause,
        download,
        stopReasonIntent(download, DownloadRepository.STOP_REASON_PAUSED),
    )

    private fun resume(download: Download) = action(
        R.string.download_resume,
        download,
        stopReasonIntent(download, Download.STOP_REASON_NONE),
    )

    private fun retry(download: Download) = action(
        R.string.action_retry,
        download,
        DownloadService.buildAddDownloadIntent(context, SERVICE, download.request, true),
    )

    private fun delete(download: Download, label: Int) = action(
        label,
        download,
        DownloadService.buildRemoveDownloadIntent(context, SERVICE, download.request.id, true),
    )

    private fun stopReasonIntent(download: Download, reason: Int) =
        DownloadService.buildSetStopReasonIntent(context, SERVICE, download.request.id, reason, true)

    /** A tap on a notification may start the service, also while the app is in the background. */
    private fun action(label: Int, download: Download, intent: Intent): NotificationCompat.Action {
        val pending = PendingIntent.getForegroundService(
            context,
            // Intents that only differ in their extras would otherwise replace each other.
            (download.request.id + label).hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action.Builder(0, context.getString(label), pending).build()
    }

    companion object {
        const val CHANNEL = "downloads"

        /** The media notification of the player uses 1001. */
        const val RUNNING_ID = 2
        private const val STOPPED_ID = 3
        private const val MAX_PERCENT = 100
        private val SERVICE = VideoDownloadService::class.java
    }
}

internal fun DownloadFailure.message(): Int = when (this) {
    DownloadFailure.LinkExpired -> R.string.download_failed_expired
    DownloadFailure.NoSpace -> R.string.download_failed_space
    DownloadFailure.Connection -> R.string.download_failed_connection
    DownloadFailure.Unknown -> R.string.download_failed_unknown
}
