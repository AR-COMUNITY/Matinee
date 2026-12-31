package my.id.arifzyn.matinee.download

import android.app.Notification
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.download.data.DownloadRepository

/** Keeps downloads running while the app is in the background. */
@OptIn(UnstableApi::class)
@AndroidEntryPoint
class VideoDownloadService : DownloadService(
    DownloadNotifications.RUNNING_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    DownloadNotifications.CHANNEL,
    R.string.downloads_title,
    /* channelDescriptionResourceId = */ 0,
) {
    @Inject lateinit var downloads: DownloadRepository

    @Inject lateinit var notifications: DownloadNotifications

    private val keepAwake by lazy { KeepAwake(this) }

    override fun onCreate() {
        super.onCreate()
        downloads.manager.addListener(keepAwake)
        keepAwake.update(downloads.manager)
    }

    override fun onDestroy() {
        downloads.manager.removeListener(keepAwake)
        keepAwake.release()
        super.onDestroy()
    }

    override fun getDownloadManager(): DownloadManager = downloads.manager

    /** Android 12 and above ignore schedulers. Without one the service simply waits for the network. */
    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(downloads: List<Download>, notMetRequirements: Int): Notification =
        notifications.running(downloads, notMetRequirements)
}
