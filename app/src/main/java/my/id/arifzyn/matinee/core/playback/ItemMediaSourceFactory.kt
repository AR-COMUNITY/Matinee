package my.id.arifzyn.matinee.core.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

/** Sends [headers] with every request. Links often start as http and redirect to https. */
@OptIn(UnstableApi::class)
internal fun httpSourceFactory(headers: Map<String, String>): DefaultHttpDataSource.Factory =
    DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setDefaultRequestProperties(headers)

/**
 * Gives every item with headers its own data source. They reach the playlists, segments, and keys
 * of that item, and can never be sent for another one.
 */
@OptIn(UnstableApi::class)
internal class ItemMediaSourceFactory(
    private val context: Context,
    private val offlineVideos: OfflineVideos,
) : MediaSource.Factory {

    private val withoutHeaders = factory(emptyMap())

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val headers = mediaItem.headers()
        mediaItem.offlineCopy()?.let { copy ->
            return DefaultMediaSourceFactory(offlineVideos.sourceFactory(copy, httpSourceFactory(headers)))
                .createMediaSource(mediaItem)
        }
        val factory = if (headers.isEmpty()) withoutHeaders else factory(headers)
        return factory.createMediaSource(mediaItem)
    }

    override fun getSupportedTypes(): IntArray = withoutHeaders.supportedTypes

    // The app plays unprotected streams and keeps the default retries, so nothing calls these.
    override fun setDrmSessionManagerProvider(provider: DrmSessionManagerProvider) = this

    override fun setLoadErrorHandlingPolicy(policy: LoadErrorHandlingPolicy) = this

    private fun factory(headers: Map<String, String>) =
        DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpSourceFactory(headers)))
}
