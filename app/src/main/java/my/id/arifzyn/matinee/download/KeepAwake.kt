package my.id.arifzyn.matinee.download

import android.content.Context
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.content.getSystemService
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import java.util.concurrent.TimeUnit

/** Keeps the processor running with the screen off, but only while something is downloading. */
@OptIn(UnstableApi::class)
internal class KeepAwake(context: Context) : DownloadManager.Listener {

    private val lock = context.getSystemService<PowerManager>()
        ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Matinee:download")
        ?.apply { setReferenceCounted(false) }

    override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) =
        update(manager)

    override fun onDownloadRemoved(manager: DownloadManager, download: Download) = update(manager)

    fun update(manager: DownloadManager) {
        if (manager.currentDownloads.any { it.state == Download.STATE_DOWNLOADING }) {
            lock?.acquire(LIMIT_MS)
        } else {
            release()
        }
    }

    fun release() {
        lock?.release()
    }

    private companion object {
        /** Android 15 stops the service after this time as well. */
        val LIMIT_MS = TimeUnit.HOURS.toMillis(6)
    }
}
