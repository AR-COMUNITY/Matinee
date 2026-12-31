package my.id.arifzyn.matinee.backup.data

import androidx.room3.withWriteTransaction
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.core.database.MatineeDatabase
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.library.data.Favorite
import my.id.arifzyn.matinee.library.data.MediaStoreVideos
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.videoUri

/** [leftOut] counts videos that are not on the phone, or that the app may not see. */
class CollectedBackup(val content: BackupContent, val leftOut: Int)

/** [added] also counts history entries that got a newer position. */
data class RestoreResult(val added: BackupSummary, val missingVideos: Int)

class BackupRepository @Inject constructor(
    private val database: MatineeDatabase,
    private val mediaStore: MediaStoreVideos,
) {

    suspend fun collect(): CollectedBackup {
        val history = database.history().list()
        val favorites = database.favorites().list()
        val videos = if (favorites.isEmpty() && history.none { it.type == SourceType.Local }) {
            emptyList()
        } else {
            videosOnPhone()
        }
        val byId = videos.associateBy { it.id }
        val byUri = videos.associateBy { it.uri.toString() }

        val watched = history.mapNotNull { video ->
            if (video.type == SourceType.Local) {
                byUri[video.uri]?.let { BackupWatch(video, it.toLocalFile()) }
            } else {
                BackupWatch(video, file = null)
            }
        }
        val favorite = favorites.mapNotNull { favorite ->
            byId[favorite.videoId]?.let { BackupFavorite(it.toLocalFile(), favorite.dateAddedMs) }
        }
        val lost = history.filter { it.type == SourceType.Local && it.uri !in byUri }.map { it.uri } +
            favorites.filter { it.videoId !in byId }.map { videoUri(it.videoId).toString() }
        return CollectedBackup(
            content = BackupContent(
                createdAtMs = System.currentTimeMillis(),
                links = database.savedLinks().list(),
                history = watched,
                favorites = favorite,
            ),
            leftOut = lost.distinct().size,
        )
    }

    /** Adds what is new. Nothing is deleted, and of two positions the later one stays. */
    suspend fun restore(content: BackupContent): RestoreResult {
        val finder = LocalFileFinder(if (content.hasLocalVideos) videosOnPhone() else emptyList())
        val missing = (content.favorites.map { it.file } + content.history.mapNotNull { it.file })
            .distinct()
            .count { finder.find(it) == null }
        val watched = content.history.mapNotNull { it.onThisPhone(finder) }
        val favorites = content.favorites.mapNotNull { favorite ->
            finder.find(favorite.file)?.let { Favorite(it.id, favorite.dateAddedMs) }
        }
        // All or nothing, so a full disk does not leave half of it behind.
        val added = database.withWriteTransaction {
            BackupSummary(
                links = addLinks(content),
                history = addHistory(watched),
                favorites = addFavorites(favorites),
            )
        }
        return RestoreResult(added, missing)
    }

    private suspend fun addLinks(content: BackupContent): Int {
        val dao = database.savedLinks()
        // The same link can be saved twice with other headers.
        val known = dao.list().mapTo(hashSetOf()) { it.url to it.headers }
        val new = content.links.filter { known.add(it.url to it.headers) }
        new.forEach { dao.save(it) }
        return new.size
    }

    private suspend fun addHistory(watched: List<WatchedVideo>): Int {
        val dao = database.history()
        val known = dao.list().associateBy { it.id }
        val now = System.currentTimeMillis()
        val new = watched
            // The clock of the other phone may have been ahead.
            .map { it.copy(watchedAtMs = it.watchedAtMs.coerceAtMost(now)) }
            .groupBy { it.id }
            .map { (_, same) -> same.maxBy { it.watchedAtMs } }
            .filter { video -> known[video.id].let { it == null || it.watchedAtMs < video.watchedAtMs } }
        new.forEach { dao.save(it) }
        return new.size
    }

    private suspend fun addFavorites(favorites: List<Favorite>): Int {
        val dao = database.favorites()
        val known = dao.list().mapTo(hashSetOf()) { it.videoId }
        val new = favorites.filter { known.add(it.videoId) }
        new.forEach { dao.add(it) }
        return new.size
    }

    private fun BackupWatch.onThisPhone(finder: LocalFileFinder): WatchedVideo? {
        if (file == null) return video
        val uri = finder.find(file)?.uri?.toString() ?: return null
        return video.copy(id = uri, uri = uri)
    }

    /** Empty without access. The videos then count as missing. */
    private suspend fun videosOnPhone(): List<Video> = withContext(Dispatchers.IO) {
        try {
            mediaStore.query()
        } catch (_: IOException) {
            emptyList()
        } catch (_: RuntimeException) {
            // No permission, or anything else the provider throws.
            emptyList()
        }
    }
}
