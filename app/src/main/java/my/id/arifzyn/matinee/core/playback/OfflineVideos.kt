package my.id.arifzyn.matinee.core.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource

/** A finished download. [tracks] are the parts of an HLS stream that were saved. */
@OptIn(UnstableApi::class)
class OfflineCopy(val id: String, val type: SourceType, val tracks: List<StreamKey>)

/** What the player needs from the downloads. */
@OptIn(UnstableApi::class)
interface OfflineVideos {

    /** The finished download of this link, or null. */
    suspend fun find(link: Uri): OfflineCopy?

    /** Reads [copy] from the phone, and asks [upstream] only for parts that are missing. */
    fun sourceFactory(copy: OfflineCopy, upstream: DataSource.Factory): DataSource.Factory
}
