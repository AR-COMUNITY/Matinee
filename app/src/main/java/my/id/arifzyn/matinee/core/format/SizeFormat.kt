package my.id.arifzyn.matinee.core.format

import java.util.Locale

private val Indonesian = Locale.forLanguageTag("id-ID")
private val Units = listOf("KB", "MB", "GB", "TB")

/** 412 MB or 1,2 GB, in steps of 1000 like the system file manager. */
fun formatSize(bytes: Long): String {
    if (bytes < 1000) return "${bytes.coerceAtLeast(0)} B"
    var value = bytes / 1000.0
    var unit = 0
    while (value >= 1000 && unit < Units.lastIndex) {
        value /= 1000
        unit++
    }
    val pattern = if (value < 9.95) "%.1f %s" else "%.0f %s"
    return String.format(Indonesian, pattern, value, Units[unit])
}
