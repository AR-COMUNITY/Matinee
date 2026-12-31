package my.id.arifzyn.matinee.download.data

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.HlsManifest

private val KeyTag = Regex("^#EXT-X-(?:SESSION-)?KEY:(.*)$")
private val Method = Regex("""(?:^|,)METHOD=([^,]+)""")
private val KeyFormat = Regex("""(?:^|,)KEYFORMAT="([^"]*)"""")

/** AES-128 with a plain key link is part of ordinary HLS. Everything else belongs to a DRM system. */
@OptIn(UnstableApi::class)
internal fun HlsManifest.isProtected(): Boolean =
    (multivariantPlaylist.tags + mediaPlaylist.tags).any(::isProtectedKey)

internal fun isProtectedKey(tag: String): Boolean {
    val attributes = KeyTag.find(tag)?.groupValues?.get(1) ?: return false
    val method = Method.find(attributes)?.groupValues?.get(1)?.trim()
    val format = KeyFormat.find(attributes)?.groupValues?.get(1) ?: "identity"
    return method != "NONE" && (method != "AES-128" || format != "identity")
}

/** Protected MP4 files carry these boxes. Most files that are made for streaming have them at the start. */
internal fun isProtectedFile(start: ByteArray): Boolean {
    val text = String(start, Charsets.ISO_8859_1)
    return "pssh" in text || "encv" in text
}
