package my.id.arifzyn.matinee.download.data

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.OptIn
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The files of all downloads, in the private folder of the app.
 *
 * Every download has its own keys. Two links to the same video then never share files, and
 * deleting one can neither break the other nor leave anything behind.
 */
@OptIn(UnstableApi::class)
@Singleton
class DownloadCache @Inject constructor(@ApplicationContext context: Context) {

    /** Kept out of backups, see data_extraction_rules.xml. It holds links and headers. */
    val database = StandaloneDatabaseProvider(context)

    private val folder = File(context.noBackupFilesDir, "downloads")
    private val cache by lazy { SimpleCache(folder, NoOpCacheEvictor(), database) }

    /** Without the caches of other apps, because Android does not clear those for ordinary writes. */
    @get:SuppressLint("UsableSpace")
    val freeBytes: Long get() = (folder.takeIf { it.exists() } ?: folder.parentFile)?.usableSpace ?: 0

    @WorkerThread
    fun usedBytes(): Long = cache.cacheSpace

    /** Saves everything it loads from [upstream]. */
    fun writer(id: String, upstream: DataSource.Factory): CacheDataSource.Factory = source(id, upstream)

    /** Never saves anything. */
    fun reader(id: String, upstream: DataSource.Factory): CacheDataSource.Factory =
        source(id, upstream).setCacheWriteDataSinkFactory(null)

    @WorkerThread
    fun remove(id: String) = keys(id).forEach(cache::removeResource)

    /** Makes a retry ask the server for the playlists again. They can hold new links to the parts. */
    @WorkerThread
    fun removePlaylists(id: String) = keys(id).filter(::isPlaylist).forEach(cache::removeResource)

    /** Only for tests that act as if the app was closed. */
    @VisibleForTesting
    internal fun release() = cache.release()

    private fun source(id: String, upstream: DataSource.Factory) = CacheDataSource.Factory()
        .setCache(cache)
        .setCacheKeyFactory { spec -> prefix(id) + CacheKeyFactory.DEFAULT.buildCacheKey(spec) }
        .setUpstreamDataSourceFactory(upstream)

    private fun keys(id: String) = cache.keys.filter { it.startsWith(prefix(id)) }

    private fun prefix(id: String) = "$id|"

    private fun isPlaylist(key: String): Boolean {
        val file = cache.getCachedSpans(key).firstOrNull { it.position == 0L }?.file ?: return false
        return try {
            val start = ByteArray(PLAYLIST_START.length + 3)
            val read = file.inputStream().use { it.read(start) }
            // Some playlists start with a byte order mark.
            read > 0 && PLAYLIST_START in String(start, 0, read, Charsets.ISO_8859_1)
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val PLAYLIST_START = "#EXTM3U"
    }
}
