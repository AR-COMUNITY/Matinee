package my.id.arifzyn.matinee.player.subtitle

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.Subtitle
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

/** A subtitle file from the phone, read completely. */
@OptIn(UnstableApi::class)
class SubtitleFile internal constructor(val name: String, private val subtitle: Subtitle) {

    fun cuesAt(positionMs: Long): List<Cue> = subtitle.getCues(positionMs * 1_000)
}

/** Reads SRT, VTT, and ASS. Returns null when the content is none of them, or has no lines. */
@OptIn(UnstableApi::class)
internal fun parseSubtitle(name: String, bytes: ByteArray): SubtitleFile? {
    val data = bytes.toUtf8()
    val format = Format.Builder().setSampleMimeType(subtitleType(data) ?: return null).build()
    val subtitle = try {
        DefaultSubtitleParserFactory().create(format).parseToLegacySubtitle(data, 0, data.size)
    } catch (_: RuntimeException) {
        // The parsers throw all kinds of exceptions on broken files.
        return null
    }
    return if (subtitle.eventTimeCount == 0) null else SubtitleFile(name, subtitle)
}

/** The content decides, because file names and the types other apps report are often wrong. */
private fun subtitleType(data: ByteArray): String? {
    val start = data.decodeToString(endIndex = minOf(data.size, 4_096)).removePrefix("\uFEFF").trimStart()
    return when {
        start.startsWith("WEBVTT") -> MimeTypes.TEXT_VTT
        start.startsWith("[Script Info]", ignoreCase = true) -> MimeTypes.TEXT_SSA
        SrtTime.containsMatchIn(start) -> MimeTypes.APPLICATION_SUBRIP
        else -> null
    }
}

private val SrtTime = Regex("""\d+:\d{2}:\d{2}[,.]\d{1,3}\s*-->""")

/** Older files are often not in UTF-8, which would break every accented letter. */
private fun ByteArray.toUtf8(): ByteArray {
    val charset = when {
        startsWith(0xFF, 0xFE) -> Charsets.UTF_16LE
        startsWith(0xFE, 0xFF) -> Charsets.UTF_16BE
        isUtf8() -> return this
        else -> Charset.forName("windows-1252")
    }
    return toString(charset).removePrefix("\uFEFF").encodeToByteArray()
}

private fun ByteArray.startsWith(first: Int, second: Int) =
    size >= 2 && this[0] == first.toByte() && this[1] == second.toByte()

private fun ByteArray.isUtf8() = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(this))
    true
} catch (_: CharacterCodingException) {
    false
}
