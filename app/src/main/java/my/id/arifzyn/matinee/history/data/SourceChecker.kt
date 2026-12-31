package my.id.arifzyn.matinee.history.data

import android.content.Context
import android.provider.BaseColumns
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.core.playback.SourceType

class SourceChecker @Inject constructor(@param:ApplicationContext private val context: Context) {

    /**
     * False when the file was deleted, or when this app may no longer read it. Links always count
     * as there: only playing them tells, and that would send a request nobody asked for.
     */
    suspend fun exists(video: WatchedVideo): Boolean = withContext(Dispatchers.IO) {
        if (video.type != SourceType.Local) return@withContext true
        val uri = video.uri.toUri()
        val column = if (uri.authority == MediaStore.AUTHORITY) BaseColumns._ID else OpenableColumns.DISPLAY_NAME
        try {
            context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { it.moveToFirst() } == true
        } catch (_: RuntimeException) {
            // Missing permission, or anything else another app's provider throws.
            false
        }
    }
}
