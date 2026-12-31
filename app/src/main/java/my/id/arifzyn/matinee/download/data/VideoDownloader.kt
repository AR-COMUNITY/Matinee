package my.id.arifzyn.matinee.download.data

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.hls.offline.HlsDownloader
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import androidx.media3.exoplayer.offline.DownloaderFactory
import androidx.media3.exoplayer.offline.ProgressiveDownloader
import java.io.IOException
import java.util.concurrent.Executors
import javax.inject.Inject
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.httpSourceFactory

/** Sends the headers of one download with its own requests only, never with those of another one. */
@OptIn(UnstableApi::class)
class VideoDownloaderFactory @Inject constructor(private val cache: DownloadCache) : DownloaderFactory {

    private val executor = Executors.newFixedThreadPool(PARALLEL_PARTS)

    override fun createDownloader(request: DownloadRequest): Downloader {
        val details = request.details()
        val source = cache.writer(request.id, downloadSourceFactory(details))
        val downloader = when (details.type) {
            SourceType.Hls -> HlsDownloader.Factory(source).setExecutor(executor).create(request.toMediaItem())
            else -> ProgressiveDownloader(request.toMediaItem(), source)
        }
        return VideoDownloader(request.id, downloader, cache)
    }

    private companion object {
        /** HLS videos consist of many small files. */
        const val PARALLEL_PARTS = 3
    }
}

/**
 * An expired link to a file often leads to a web page. That must not be saved as a video. Playlists
 * are checked when they are read, and some servers do send them as a web page.
 */
@OptIn(UnstableApi::class)
internal fun downloadSourceFactory(details: DownloadDetails): DataSource.Factory {
    val source = httpSourceFactory(details.headers)
    if (details.type == SourceType.Hls) return source
    return source.setContentTypePredicate { type -> type == null || !type.contains("html", ignoreCase = true) }
}

@OptIn(UnstableApi::class)
private class VideoDownloader(
    private val id: String,
    private val downloader: Downloader,
    private val cache: DownloadCache,
) : Downloader {

    override fun download(progressListener: Downloader.ProgressListener?) = try {
        downloader.download(progressListener)
    } catch (e: IOException) {
        if (e.isLinkExpired()) cache.removePlaylists(id)
        throw e
    }

    override fun cancel() = downloader.cancel()

    /** Also works for a download that stopped before its playlists were complete. */
    override fun remove() = cache.remove(id)
}
