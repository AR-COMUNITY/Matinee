package my.id.arifzyn.matinee.library.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.thumbnail.VideoThumbnail

data class Video(
    val id: Long,
    /** The file name with its extension. Blank when MediaStore has none. */
    val fileName: String,
    val folderId: String,
    val folderName: String,
    val sizeBytes: Long,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
    val dateAddedSeconds: Long,
    val mimeType: String,
) {
    val title: String = fileName.substringBeforeLast('.').ifBlank { fileName }

    val uri: Uri get() = videoUri(id)
}

fun videoUri(id: Long): Uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

data class VideoFolder(val id: String, val name: String, val videoCount: Int, val cover: Video)

fun Video.thumbnail() = VideoThumbnail(id = id, uri = uri, version = sizeBytes)

fun Video.toPlayableItem(untitled: String): PlayableItem {
    val uri = uri
    return PlayableItem(
        id = uri.toString(),
        title = title.ifBlank { untitled },
        uri = uri,
        sourceType = SourceType.Local,
    )
}
