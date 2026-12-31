package my.id.arifzyn.matinee.backup.data

import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.online.data.SavedLink

/** Everything a backup file holds. */
class BackupContent(
    val createdAtMs: Long,
    val links: List<SavedLink>,
    val history: List<BackupWatch>,
    val favorites: List<BackupFavorite>,
) {
    val summary get() = BackupSummary(links.size, history.size, favorites.size)

    /** Videos on the phone have to be found again, which needs access to them. */
    val hasLocalVideos get() = favorites.isNotEmpty() || history.any { it.file != null }
}

data class BackupSummary(val links: Int, val history: Int, val favorites: Int) {
    val isEmpty get() = links + history + favorites == 0
}

/** [file] is null for links. For files, the ID and URI of [video] only count on the phone they came from. */
class BackupWatch(val video: WatchedVideo, val file: LocalFile?)

class BackupFavorite(val file: LocalFile, val dateAddedMs: Long)

/** What tells a video on the phone apart. [mediaId] can change, for example on another phone. */
data class LocalFile(val name: String, val sizeBytes: Long, val folder: String, val mediaId: Long)

fun Video.toLocalFile() = LocalFile(name = fileName, sizeBytes = sizeBytes, folder = folderName, mediaId = id)

/** Finds backed up files among the videos that are on this phone now. */
class LocalFileFinder(videos: List<Video>) {

    private val byNameAndSize = videos.groupBy { it.fileName to it.sizeBytes }

    /** Of several copies, the same entry comes first, and then the one in a folder of the same name. */
    fun find(file: LocalFile): Video? {
        val copies = byNameAndSize[file.name to file.sizeBytes] ?: return null
        return copies.find { it.id == file.mediaId }
            ?: copies.find { it.folderName == file.folder }
            ?: copies.first()
    }
}
