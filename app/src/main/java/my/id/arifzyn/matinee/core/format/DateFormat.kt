package my.id.arifzyn.matinee.core.format

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun formatDate(epochMs: Long): String = DateTimeFormatter
    .ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(Locale.forLanguageTag("id-ID"))
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochMilli(epochMs))
