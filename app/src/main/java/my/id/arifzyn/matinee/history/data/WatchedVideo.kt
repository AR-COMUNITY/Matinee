package my.id.arifzyn.matinee.history.data

import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.thumbnail.VideoThumbnail

/** One video in the history. The ID is that of the [PlayableItem], so each video appears once. */
@Entity(tableName = "history")
data class WatchedVideo(
    @PrimaryKey val id: String,
    val title: String,
    val uri: String,
    val type: SourceType,
    val headers: Map<String, String>,
    /** Where to continue. Zero when the video should start from the beginning. */
    val positionMs: Long,
    /** Null for live streams. */
    val durationMs: Long?,
    val finished: Boolean,
    val watchedAtMs: Long,
) {
    // Links and headers can contain tokens, so the generated toString must never reach a log.
    override fun toString() = "WatchedVideo(type=$type)"
}

fun WatchedVideo.toPlayableItem() =
    PlayableItem(id = id, title = title, uri = uri.toUri(), sourceType = type, headers = headers)

/** Null for links, and for files that Android has no thumbnail of. */
fun WatchedVideo.thumbnail(): VideoThumbnail? {
    val uri = uri.toUri()
    if (type != SourceType.Local || uri.authority != MediaStore.AUTHORITY) return null
    return uri.lastPathSegment?.toLongOrNull()?.let { VideoThumbnail(id = it, uri = uri, version = 0) }
}
