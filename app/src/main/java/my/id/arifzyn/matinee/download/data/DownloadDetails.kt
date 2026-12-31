package my.id.arifzyn.matinee.download.data

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadRequest
import java.security.MessageDigest
import org.json.JSONException
import org.json.JSONObject
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType

/** What Media3 does not know about a download. It is stored together with it. */
data class DownloadDetails(
    val title: String,
    val type: SourceType,
    val headers: Map<String, String>,
    /** Lines of the chosen quality, or null when unknown. */
    val lines: Int? = null,
) {
    fun toBytes(): ByteArray = JSONObject()
        .put(TITLE, title)
        .put(TYPE, type.name)
        .put(HEADERS, JSONObject(headers))
        .putOpt(LINES, lines)
        .toString()
        .toByteArray()

    // Headers can hold tokens, so the generated toString must never reach a log.
    override fun toString() = "DownloadDetails(type=$type)"
}

@OptIn(UnstableApi::class)
internal fun DownloadRequest.details(): DownloadDetails = try {
    val json = JSONObject(String(data))
    val headers = json.getJSONObject(HEADERS)
    DownloadDetails(
        title = json.getString(TITLE),
        type = SourceType.valueOf(json.getString(TYPE)),
        headers = headers.keys().asSequence().associateWith(headers::getString),
        lines = json.optInt(LINES).takeIf { it > 0 },
    )
} catch (_: JSONException) {
    DownloadDetails(title = "", type = SourceType.Mp4, headers = emptyMap())
}

/** One download per link. The ID appears in notifications and settings, so it must not show the link. */
internal fun downloadId(link: Uri): String = MessageDigest.getInstance("SHA-256")
    .digest(link.toString().toByteArray())
    .joinToString("") { "%02x".format(it) }

internal fun PlayableItem.details(lines: Int?) = DownloadDetails(title, sourceType, headers, lines)

private const val TITLE = "title"
private const val TYPE = "type"
private const val HEADERS = "headers"
private const val LINES = "lines"
