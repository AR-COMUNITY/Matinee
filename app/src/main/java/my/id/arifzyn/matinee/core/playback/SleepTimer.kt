package my.id.arifzyn.matinee.core.playback

import android.os.SystemClock
import androidx.annotation.MainThread
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [endsAtMs] counts like [SystemClock.elapsedRealtime]. */
data class RunningTimer(val minutes: Int, val endsAtMs: Long) {
    /** Zero or less when the time is up. */
    fun remainingMs(): Long = endsAtMs - SystemClock.elapsedRealtime()
}

/** Goes on when another video is opened. [PlaybackService] pauses the player at the end. */
@MainThread
@Singleton
class SleepTimer @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdown: Job? = null

    private val _running = MutableStateFlow<RunningTimer?>(null)
    val running: StateFlow<RunningTimer?> = _running.asStateFlow()

    private val _ended = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the time is up. Nothing is kept for later, so it never pauses a video afterwards. */
    val ended: SharedFlow<Unit> = _ended.asSharedFlow()

    fun start(minutes: Int) {
        countdown?.cancel()
        val timer = RunningTimer(minutes, SystemClock.elapsedRealtime() + minutes * 60_000L)
        _running.value = timer
        countdown = scope.launch {
            // A single long delay would stand still while the phone sleeps during a pause.
            while (timer.remainingMs() > 0) delay(timer.remainingMs().coerceAtMost(CHECK_INTERVAL_MS))
            _running.value = null
            _ended.tryEmit(Unit)
        }
    }

    fun cancel() {
        countdown?.cancel()
        _running.value = null
    }

    private companion object {
        const val CHECK_INTERVAL_MS = 1_000L
    }
}

val SleepTimerMinutes = listOf(15, 30, 60)
