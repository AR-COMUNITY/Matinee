package my.id.arifzyn.matinee.player.subtitle

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SubtitleLoader @Inject constructor(@param:ApplicationContext private val context: Context) {

    /** Null when the file cannot be read, or is not a subtitle. */
    suspend fun load(uri: Uri): SubtitleFile? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readUpTo(MAX_BYTES) }
            bytes?.let { parseSubtitle(nameOf(uri), it) }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // Other apps' providers can throw anything.
            null
        }
    }

    /**
     * Finds a subtitle with the name of the video in the same folder. From Android 10 apps may only
     * see media files there, so this works on older versions only.
     */
    suspend fun findBeside(video: Uri): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return@withContext null
        val file = try {
            fileOf(video)
        } catch (_: RuntimeException) {
            null
        }
        file?.let(::subtitleBeside)?.let(Uri::fromFile)
    }

    private fun fileOf(video: Uri): File? {
        if (video.authority != MediaStore.AUTHORITY) return null
        @Suppress("DEPRECATION")
        val column = MediaStore.Video.Media.DATA
        return context.contentResolver.query(video, arrayOf(column), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?.let(::File)
    }

    private fun nameOf(uri: Uri): String {
        if (uri.scheme == "file") return uri.toFile().name
        return context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            .orEmpty()
    }

    private companion object {
        /** Even subtitles for very long films are far below this. */
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}

/** film.srt for film.mp4, or film.id.srt. The exact name wins. */
internal fun subtitleBeside(video: File): File? {
    val name = video.nameWithoutExtension
    return video.parentFile?.listFiles().orEmpty()
        .filter { it.extension.lowercase() in SubtitleExtensions && it.name.startsWith("$name.", ignoreCase = true) }
        .minWithOrNull(compareBy({ it.name.length }, { it.name }))
}

private val SubtitleExtensions = setOf("srt", "vtt", "ass", "ssa")

private fun InputStream.readUpTo(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) return out.toByteArray()
        out.write(buffer, 0, count)
        if (out.size() > limit) throw IOException("Too large for a subtitle")
    }
}
