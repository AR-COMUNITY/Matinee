package my.id.arifzyn.matinee.library.data

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.provider.MediaStore.Video.Media
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Reads the phone's videos from MediaStore. */
class MediaStoreVideos @Inject constructor(@ApplicationContext context: Context) {

    private val resolver: ContentResolver = context.contentResolver

    /** Emits when videos were added, changed, or removed by any app. */
    fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(Media.EXTERNAL_CONTENT_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    /** Blocking. Throws [IOException] or [SecurityException] when MediaStore cannot be read. */
    fun query(): List<Video> {
        val cursor = resolver.query(Media.EXTERNAL_CONTENT_URI, COLUMNS, null, null, null)
            ?: throw IOException("MediaStore returned nothing")
        return cursor.use { it.readAll() }
    }

    private fun Cursor.readAll(): List<Video> {
        val id = getColumnIndexOrThrow(Media._ID)
        val name = getColumnIndexOrThrow(Media.DISPLAY_NAME)
        val folderId = getColumnIndexOrThrow(Media.BUCKET_ID)
        val folderName = getColumnIndexOrThrow(Media.BUCKET_DISPLAY_NAME)
        val size = getColumnIndexOrThrow(Media.SIZE)
        val duration = getColumnIndexOrThrow(Media.DURATION)
        val width = getColumnIndexOrThrow(Media.WIDTH)
        val height = getColumnIndexOrThrow(Media.HEIGHT)
        val dateAdded = getColumnIndexOrThrow(Media.DATE_ADDED)
        val mimeType = getColumnIndexOrThrow(Media.MIME_TYPE)
        return buildList(count) {
            while (moveToNext()) {
                // Any column but the ID can be null, for example while a file is still scanned.
                add(
                    Video(
                        id = getLong(id),
                        fileName = getString(name).orEmpty(),
                        folderId = getString(folderId) ?: ROOT_FOLDER,
                        folderName = getString(folderName).orEmpty(),
                        sizeBytes = getLong(size),
                        durationMs = getLong(duration).takeIf { it > 0 },
                        width = getInt(width).takeIf { it > 0 },
                        height = getInt(height).takeIf { it > 0 },
                        dateAddedSeconds = getLong(dateAdded),
                        mimeType = getString(mimeType) ?: "video/*",
                    ),
                )
            }
        }
    }

    private companion object {
        /** Files that lie outside any folder have no bucket. */
        const val ROOT_FOLDER = "root"

        val COLUMNS = arrayOf(
            Media._ID,
            Media.DISPLAY_NAME,
            Media.BUCKET_ID,
            Media.BUCKET_DISPLAY_NAME,
            Media.SIZE,
            Media.DURATION,
            Media.WIDTH,
            Media.HEIGHT,
            Media.DATE_ADDED,
            Media.MIME_TYPE,
        )
    }
}
