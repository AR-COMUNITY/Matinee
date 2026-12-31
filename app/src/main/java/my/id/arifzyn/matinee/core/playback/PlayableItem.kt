package my.id.arifzyn.matinee.core.playback

import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes

enum class SourceType { Local, Mp4, Hls }

/**
 * Anything the player can open. The library and the online screen both produce this.
 *
 * [headers] are part of the model but are not sent yet: Phase 04 adds custom headers.
 */
data class PlayableItem(
    val id: String,
    val title: String,
    val uri: Uri,
    val sourceType: SourceType,
    val headers: Map<String, String> = emptyMap(),
    val startPositionMs: Long = 0,
) {
    // Links can contain tokens, so the generated toString must never reach a log.
    override fun toString() = "PlayableItem(sourceType=$sourceType)"
}

internal fun PlayableItem.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(uri)
    // Local files and MP4 links are recognized from their content. HLS has to be stated.
    .setMimeType(if (sourceType == SourceType.Hls) MimeTypes.APPLICATION_M3U8 else null)
    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
    .build()

fun PlayableItem.toBundle() = Bundle().apply {
    putString(KEY_ID, id)
    putString(KEY_TITLE, title)
    putString(KEY_URI, uri.toString())
    putString(KEY_SOURCE_TYPE, sourceType.name)
    putBundle(KEY_HEADERS, Bundle().apply { headers.forEach { (name, value) -> putString(name, value) } })
    putLong(KEY_START_POSITION, startPositionMs)
}

fun Bundle.toPlayableItem(): PlayableItem? {
    val headers = getBundle(KEY_HEADERS)
    return PlayableItem(
        id = getString(KEY_ID) ?: return null,
        title = getString(KEY_TITLE).orEmpty(),
        uri = getString(KEY_URI)?.toUri() ?: return null,
        sourceType = SourceType.entries.find { it.name == getString(KEY_SOURCE_TYPE) } ?: return null,
        headers = headers?.keySet().orEmpty().mapNotNull { name ->
            headers?.getString(name)?.let { name to it }
        }.toMap(),
        startPositionMs = getLong(KEY_START_POSITION),
    )
}

private const val KEY_ID = "id"
private const val KEY_TITLE = "title"
private const val KEY_URI = "uri"
private const val KEY_SOURCE_TYPE = "source_type"
private const val KEY_HEADERS = "headers"
private const val KEY_START_POSITION = "start_position"
