package my.id.arifzyn.matinee.core.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.Size
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Image request for the thumbnail that Android makes and caches for a video. */
data class VideoThumbnail(
    val id: Long,
    val uri: Uri,
    val version: Long,
    /** For a picture across the screen. */
    val large: Boolean = false,
)

class VideoThumbnailKeyer : Keyer<VideoThumbnail> {
    override fun key(data: VideoThumbnail, options: Options) = "video:${data.id}:${data.version}:${data.large}"
}

class VideoThumbnailFetcher(
    private val context: Context,
    private val data: VideoThumbnail,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bitmap = suspendCancellableCoroutine<Bitmap?> { continuation ->
            // Scrolling past a row should also stop the work in the system.
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            continuation.resume(load(signal))
        } ?: throw IOException("No thumbnail")
        return ImageFetchResult(bitmap.asImage(), isSampled = true, dataSource = DataSource.DISK)
    }

    private fun load(signal: CancellationSignal): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(data.uri, if (data.large) LargeSize else RowSize, signal)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Video.Thumbnails.getThumbnail(
                context.contentResolver,
                data.id,
                MediaStore.Video.Thumbnails.MINI_KIND,
                null,
            )
        }

    class Factory : Fetcher.Factory<VideoThumbnail> {
        override fun create(data: VideoThumbnail, options: Options, imageLoader: ImageLoader) =
            VideoThumbnailFetcher(options.context, data)
    }

    private companion object {
        /** The size of the system's own cached thumbnails. */
        val RowSize = Size(512, 384)
        val LargeSize = Size(1280, 960)
    }
}
