package my.id.arifzyn.matinee.player

import android.app.Activity
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.getSystemService
import kotlin.math.roundToInt

/** Brightness and volume, both from 0 to 1. */
interface PlayerLevels {
    val brightness: Float
    val volume: Float

    fun changeBrightness(value: Float)
    fun changeVolume(value: Float)

    /** Reads the volume again, because the phone's own buttons change it too. */
    fun refresh()
}

/** Changes the brightness of this window only, so it is gone when the player closes. */
class SystemPlayerLevels(private val activity: Activity) : PlayerLevels {

    private val audio = checkNotNull(activity.getSystemService<AudioManager>())
    private val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    override var brightness by mutableFloatStateOf(systemBrightness())
        private set

    // Keeps the exact value during a drag, although the phone only knows a few steps.
    override var volume by mutableFloatStateOf(currentVolume())
        private set

    override fun changeBrightness(value: Float) {
        brightness = value.coerceIn(0f, 1f)
        // Every change lays the window out again, which is too slow for each move of a finger.
        val shown = ((brightness * BRIGHTNESS_STEPS).roundToInt() / BRIGHTNESS_STEPS.toFloat())
            // At zero some phones switch the screen off.
            .coerceAtLeast(MIN_BRIGHTNESS)
        if (shown == activity.window.attributes.screenBrightness) return
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = shown }
    }

    override fun changeVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        // The phone only knows a few steps, and asking it takes time.
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == step(volume)) return
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, step(volume), 0)
        } catch (_: SecurityException) {
            // Do not disturb can forbid it.
            volume = currentVolume()
        }
    }

    override fun refresh() {
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) != step(volume)) volume = currentVolume()
    }

    private fun step(value: Float) = (value * maxVolume).roundToInt()

    private fun currentVolume() = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVolume.toFloat()

    private fun systemBrightness(): Float {
        val own = activity.window.attributes.screenBrightness
        if (own != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) return own
        val system = Settings.System.getInt(
            activity.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            SYSTEM_MAX / 2,
        )
        return (system / SYSTEM_MAX.toFloat()).coerceIn(0f, 1f)
    }

    private companion object {
        const val MIN_BRIGHTNESS = 0.01f
        const val BRIGHTNESS_STEPS = 100
        const val SYSTEM_MAX = 255
    }
}
