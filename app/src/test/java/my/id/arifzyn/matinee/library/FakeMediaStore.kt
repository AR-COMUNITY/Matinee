package my.id.arifzyn.matinee.library

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore.Video.Media
import org.robolectric.Robolectric

/** Stands in for the system's MediaStore. Every row maps a column to its value, or to null. */
class FakeMediaStore : ContentProvider() {

    @Volatile private var rows: List<Map<String, Any?>> = emptyList()

    fun show(vararg rows: Map<String, Any?>) {
        this.rows = rows.toList()
        checkNotNull(context).contentResolver.notifyChange(Media.EXTERNAL_CONTENT_URI, null)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = checkNotNull(projection)
        return MatrixCursor(columns).apply {
            // A URI that ends in an ID asks for one video.
            val id = uri.lastPathSegment?.toLongOrNull()
            rows.filter { id == null || it[Media._ID] == id }.forEach { row -> addRow(columns.map { row[it] }) }
        }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0

    companion object {
        fun install(): FakeMediaStore =
            Robolectric.buildContentProvider(FakeMediaStore::class.java).create("media").get()

        fun row(id: Long, name: String?, folder: String? = "Kamera", durationMs: Long? = 61_000) = mapOf(
            Media._ID to id,
            Media.DISPLAY_NAME to name,
            Media.BUCKET_ID to folder?.hashCode()?.toString(),
            Media.BUCKET_DISPLAY_NAME to folder,
            Media.SIZE to 412_000_000L,
            Media.DURATION to durationMs,
            Media.DATE_ADDED to id,
            Media.MIME_TYPE to "video/mp4",
        )
    }
}
