package my.id.arifzyn.matinee.core.format

import java.util.Locale

/** 12:48, or 1:02:03 from one hour. */
fun formatTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}
