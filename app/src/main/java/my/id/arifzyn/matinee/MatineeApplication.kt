package my.id.arifzyn.matinee

import android.app.Application
import androidx.annotation.OptIn
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.Dispatchers
import my.id.arifzyn.matinee.core.thumbnail.VideoThumbnailFetcher
import my.id.arifzyn.matinee.core.thumbnail.VideoThumbnailKeyer

@HiltAndroidApp
class MatineeApplication : Application(), SingletonImageLoader.Factory {

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        // Media3 can put stream URLs in its messages, and those may contain tokens.
        Log.setLogLevel(Log.LOG_LEVEL_OFF)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(VideoThumbnailKeyer())
            add(VideoThumbnailFetcher.Factory())
        }
        // Each thumbnail can decode a video frame. More at once would starve scrolling and playback.
        .fetcherCoroutineContext(Dispatchers.IO.limitedParallelism(4))
        .build()
}
