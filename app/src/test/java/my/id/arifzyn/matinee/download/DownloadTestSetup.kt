@file:Suppress("DEPRECATION") // Robolectric only simulates the older connectivity classes.

package my.id.arifzyn.matinee.download

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadService
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowNetworkInfo

/** Connects the simulated phone to Wi-Fi or mobile data, or to nothing when [type] is null. */
fun connect(context: Context, type: Int? = ConnectivityManager.TYPE_WIFI) {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val shadow = shadowOf(manager)
    if (type == null) {
        shadow.setDefaultNetworkActive(false)
        shadow.setActiveNetworkInfo(null)
        return
    }
    shadow.setActiveNetworkInfo(
        ShadowNetworkInfo.newInstance(
            NetworkInfo.DetailedState.CONNECTED,
            type,
            /* subType = */ 0,
            /* isAvailable = */ true,
            NetworkInfo.State.CONNECTED,
        ),
    )
    val capabilities = ShadowNetworkCapabilities.newInstance()
    shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    shadow.setNetworkCapabilities(manager.activeNetwork, capabilities)
    shadow.setDefaultNetworkActive(true)
}

/** Robolectric records started services, but does not run them. */
@androidx.annotation.OptIn(UnstableApi::class)
class DownloadServiceRunner(private val app: Application) {
    private var service = null as ServiceController<VideoDownloadService>?
    private var startId = 0

    /** The notification that is visible while the service runs. */
    val notification: Notification?
        get() = shadowOf(app.getSystemService(NotificationManager::class.java))
            .getNotification(DownloadNotifications.RUNNING_ID)

    fun deliver() {
        while (true) {
            val intent = shadowOf(app).nextStartedService ?: return
            if (intent.component?.className != VideoDownloadService::class.java.name) continue
            val controller = service ?: Robolectric.buildService(VideoDownloadService::class.java).create()
            service = controller
            controller.withIntent(intent).startCommand(0, ++startId)
        }
    }

    fun destroy() {
        service?.destroy()
        service = null
        // Media3 keeps the manager for the whole process, which spans several tests.
        DownloadService.clearDownloadManagerHelpers()
    }
}
