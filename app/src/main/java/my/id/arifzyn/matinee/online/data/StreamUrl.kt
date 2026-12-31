package my.id.arifzyn.matinee.online.data

import java.net.URLDecoder
import my.id.arifzyn.matinee.core.playback.SourceType

enum class UrlProblem { Empty, HasSpaces, NotHttp, NoHost }

sealed interface UrlCheck {
    data class Valid(val url: StreamUrl) : UrlCheck
    data class Invalid(val problem: UrlProblem) : UrlCheck
}

/** A checked http or https link, split into the parts the app needs. */
data class StreamUrl(val full: String, val host: String, val path: String) {

    /** Host and path. The query is left out because it often holds a token. */
    val address: String get() = host + path

    // The full link can contain a token, so it must never reach a log.
    override fun toString() = "StreamUrl"
}

private val HttpUrl = Regex("^(https?)://([^/?#]*)([^?#]*)(.*)$", RegexOption.IGNORE_CASE)
private val HostAndPort = Regex("""^(\[[0-9a-f:.]+]|[^:\[\]\\]+)(?::(\d{1,5}))?$""", RegexOption.IGNORE_CASE)

fun checkUrl(input: String): UrlCheck {
    val text = input.trim()
    if (text.isEmpty()) return UrlCheck.Invalid(UrlProblem.Empty)
    if (text.any { it.isWhitespace() }) return UrlCheck.Invalid(UrlProblem.HasSpaces)
    val (scheme, authority, path, rest) = HttpUrl.find(text)?.destructured
        ?: return UrlCheck.Invalid(UrlProblem.NotHttp)
    val (host, port) = HostAndPort.find(authority.substringAfterLast('@'))?.destructured
        ?: return UrlCheck.Invalid(UrlProblem.NoHost)
    if (port.isNotEmpty() && port.toInt() !in 1..65_535) return UrlCheck.Invalid(UrlProblem.NoHost)
    return UrlCheck.Valid(
        StreamUrl(full = "${scheme.lowercase()}://$authority$path$rest", host = host.lowercase(), path = path),
    )
}

/** The type the path promises, or null when only the server can tell. */
fun StreamUrl.typeFromPath(): SourceType? {
    val extension = fileName().substringAfterLast('.', "").lowercase()
    return when (extension) {
        "m3u8", "m3u" -> SourceType.Hls
        "mp4", "m4v" -> SourceType.Mp4
        else -> null
    }
}

/** The file name without its extension, or the host when the file name says nothing. */
fun StreamUrl.suggestedName(): String {
    val name = fileName().substringBeforeLast('.')
    val decoded = try {
        // URLDecoder is made for forms, where a plus is a space. In a path it is a plus.
        URLDecoder.decode(name.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        name
    }.trim()
    return if (decoded.isEmpty() || decoded.lowercase() in GenericNames) host.removePrefix("www.") else decoded
}

/** The first link in shared or pasted text, or null when there is none. */
fun firstLink(text: String): String? {
    val link = LinkInText.find(text)?.value ?: return null
    // Punctuation at the end belongs to the sentence around the link.
    val trimmed = link.trimEnd('.', ',', ';', ':', '!', '?', '"', '\'', '>', ']', '}', '*')
    return if (trimmed.endsWith(')') && '(' !in trimmed) trimmed.trimEnd(')') else trimmed
}

private fun StreamUrl.fileName() = path.trimEnd('/').substringAfterLast('/').substringBefore(';')

private val LinkInText = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
private val GenericNames = setOf("index", "master", "playlist", "manifest", "stream", "live", "video", "chunklist")
