package my.id.arifzyn.matinee.core.playback

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.media3.session.MediaSessionService
import java.util.concurrent.TimeUnit
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** Robolectric does not start bound services by itself. */
fun startPlaybackService(context: Context): ServiceController<PlaybackService> {
    val service = Robolectric.buildService(PlaybackService::class.java).create()
    val binder = service.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
    shadowOf(context as Application).setComponentNameAndServiceForBindService(
        ComponentName(context, PlaybackService::class.java),
        binder,
    )
    return service
}

/** Runs the main thread until [condition] holds. */
fun awaitOnMain(describe: () -> String, condition: () -> Boolean) {
    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15)
    while (!condition()) {
        check(System.nanoTime() < deadline) { "Timed out in ${describe()}" }
        shadowOf(Looper.getMainLooper()).idleFor(20, TimeUnit.MILLISECONDS)
        Thread.sleep(2)
    }
}
