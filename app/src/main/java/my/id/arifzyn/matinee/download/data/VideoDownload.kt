package my.id.arifzyn.matinee.download.data

import android.net.Uri
import my.id.arifzyn.matinee.core.playback.PlayableItem

enum class DownloadStatus { Queued, WaitingForWifi, WaitingForConnection, Downloading, Paused, Failed, Finished }

data class VideoDownload(
    val id: String,
    val link: Uri,
    val details: DownloadDetails,
    val status: DownloadStatus,
    val downloadedBytes: Long,
    /** Null while the server has not said how much there is. */
    val totalBytes: Long?,
    /** From 0 to 100, or null when unknown. */
    val percent: Float?,
    val failure: DownloadFailure? = null,
) {
    // The link can contain a token, so it must never reach a log.
    override fun toString() = "VideoDownload(status=$status, percent=$percent)"
}

fun VideoDownload.toPlayableItem() = PlayableItem(
    id = link.toString(),
    title = details.title,
    uri = link,
    sourceType = details.type,
    headers = details.headers,
)
