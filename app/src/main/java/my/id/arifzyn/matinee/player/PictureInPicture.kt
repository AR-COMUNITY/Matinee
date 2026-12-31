package my.id.arifzyn.matinee.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.util.Rational
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The small floating window. Android adds play, pause, previous, and next to it by itself, because
 * the player has an active media session.
 */
class PictureInPicture(private val activity: Activity) {

    val isSupported: Boolean =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** True while the player is in the small window. */
    var isActive by mutableStateOf(false)

    /** Opening the file picker also counts as leaving, but should not open the window. */
    var isPaused = false
        set(value) {
            field = value
            apply()
        }

    private var aspectRatio: Float? = null
    private var enterOnLeave = false

    init {
        // The place of the picture changes when the phone turns.
        activity.window.decorView.addOnLayoutChangeListener { _, _, _, right, bottom, _, _, oldRight, oldBottom ->
            if (!isActive && (right != oldRight || bottom != oldBottom)) apply()
        }
    }

    /** With [enterOnLeave] the window opens by itself when the user goes home. */
    fun update(aspectRatio: Float?, enterOnLeave: Boolean) {
        this.aspectRatio = aspectRatio
        this.enterOnLeave = enterOnLeave
        apply()
    }

    private fun apply() {
        if (!isSupported) return
        try {
            activity.setPictureInPictureParams(params())
        } catch (_: IllegalStateException) {
            // Some phones claim support and then refuse.
        }
    }

    /** Returns false when the user or the phone does not allow it. */
    fun enter(): Boolean = try {
        isSupported && activity.enterPictureInPictureMode(params())
    } catch (_: IllegalStateException) {
        false
    }

    /** Before Android 12 the app has to open the window itself. */
    fun onUserLeaveHint() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && enterOnLeave && !isPaused) enter()
    }

    private fun params() = PictureInPictureParams.Builder()
        .setAspectRatio(aspectRatio?.toPipRatio())
        .setSourceRectHint(pictureBounds())
        .apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setAutoEnterEnabled(enterOnLeave && !isPaused)
        }
        .build()

    /** Where the picture is now, so it can shrink from there without a jump. */
    private fun pictureBounds(): Rect? {
        val ratio = aspectRatio ?: return null
        val window = activity.window.decorView
        if (window.width == 0 || window.height == 0) return null
        val width = minOf(window.width, (window.height * ratio).toInt())
        val height = minOf(window.height, (window.width / ratio).toInt())
        val left = (window.width - width) / 2
        val top = (window.height - height) / 2
        return Rect(left, top, left + width, top + height)
    }
}

/** Android refuses windows that are wider or taller than 2.39 to 1. */
internal fun Float.toPipRatio(): Rational {
    val limit = 2.39f
    return Rational((coerceIn(1 / limit + 0.001f, limit - 0.001f) * 10_000).toInt(), 10_000)
}
