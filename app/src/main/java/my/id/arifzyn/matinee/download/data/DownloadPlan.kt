package my.id.arifzyn.matinee.download.data

import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.HlsManifest
import androidx.media3.exoplayer.offline.DownloadHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.TrackChoice
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.core.playback.bitrateOf
import my.id.arifzyn.matinee.core.playback.parametersFor
import my.id.arifzyn.matinee.core.playback.toTrackOptions

/** A checked link that is ready to download. Call [close] when it is no longer needed. */
@OptIn(UnstableApi::class)
sealed interface DownloadPlan {

    /** Empty when there is nothing to choose. */
    val options: TrackOptions

    /** Bytes, or null when it cannot be calculated. */
    fun sizeOf(choice: TrackChoice): Long?

    fun request(choice: TrackChoice): DownloadRequest

    fun close()
}

/** One file, so there is nothing to choose and the server knows the exact size. */
@OptIn(UnstableApi::class)
internal class FilePlan(private val item: PlayableItem, private val size: Long?) : DownloadPlan {

    override val options = TrackOptions()

    override fun sizeOf(choice: TrackChoice) = size

    override fun request(choice: TrackChoice): DownloadRequest =
        DownloadRequest.Builder(downloadId(item.uri), item.uri)
            .setData(item.details(lines = null).toBytes())
            .build()

    override fun close() = Unit
}

/** [helper] has read the playlists. It belongs to the main thread. */
@OptIn(UnstableApi::class)
internal class HlsPlan(
    private val item: PlayableItem,
    private val helper: DownloadHelper,
) : DownloadPlan {

    private val tracks = helper.getTracks(PERIOD)
    private val base = DownloadHelper.DEFAULT_TRACK_SELECTOR_PARAMETERS
    private val seconds = (helper.manifest as? HlsManifest)?.mediaPlaylist?.durationUs?.let { it / 1_000_000.0 }

    override val options = tracks.toTrackOptions()

    override fun sizeOf(choice: TrackChoice): Long? {
        val bitrate = tracks.bitrateOf(choice.quality) ?: return null
        return seconds?.let { (it * bitrate / 8).toLong() }
    }

    @MainThread
    override fun request(choice: TrackChoice): DownloadRequest {
        helper.replaceTrackSelections(PERIOD, tracks.parametersFor(choice, base))
        val lines = options.qualities.find { it.id == choice.quality }?.lines
        val request = helper.getDownloadRequest(downloadId(item.uri), item.details(lines).toBytes())
        // A stream can list the same track on several servers. One of them is enough.
        return DownloadRequest.Builder(request.id, request.uri)
            .setMimeType(request.mimeType)
            .setStreamKeys(request.streamKeys.distinctBy { it.groupIndex })
            .setData(request.data)
            .build()
    }

    override fun close() = helper.release()

    private companion object {
        /** HLS streams have one period. */
        const val PERIOD = 0
    }
}

/** Full HD at most, because larger videos take a lot of space on a phone. */
internal fun TrackOptions.defaultChoice() = TrackChoice(
    quality = (qualities.firstOrNull { (it.lines ?: 0) <= DEFAULT_LINES } ?: qualities.lastOrNull())?.id,
    audio = selectedAudio ?: audio.firstOrNull()?.id,
    subtitle = selectedSubtitle ?: subtitles.find { it.language == "id" }?.id,
)

/** Leaves some room, because a phone without any free space stops working well. */
internal fun hasSpaceFor(size: Long?, free: Long): Boolean = free >= (size ?: 0) + RESERVED_BYTES

private const val DEFAULT_LINES = 1080
private const val RESERVED_BYTES = 200_000_000L
