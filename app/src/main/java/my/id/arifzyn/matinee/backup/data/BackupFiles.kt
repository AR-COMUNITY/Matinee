package my.id.arifzyn.matinee.backup.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and writes the file that the user picked. Every failure is an [IOException]. */
class BackupFiles @Inject constructor(@ApplicationContext context: Context) {

    private val resolver = context.contentResolver

    suspend fun write(uri: Uri, bytes: ByteArray) = attempt {
        // "wt" also empties a longer file that was there before.
        val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("No stream")
        out.use { it.write(bytes) }
    }

    suspend fun read(uri: Uri): ByteArray = attempt {
        val input = resolver.openInputStream(uri) ?: throw IOException("No stream")
        input.use {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = it.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
                if (out.size() > MAX_BYTES) throw BackupTooLargeException()
            }
            out.toByteArray()
        }
    }

    /** Removes a file that was not written completely. */
    suspend fun delete(uri: Uri) {
        try {
            attempt { DocumentsContract.deleteDocument(resolver, uri) }
        } catch (_: IOException) {
            // Not every storage app can delete. The incomplete file is refused when it is opened.
        }
    }

    private suspend fun <T> attempt(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: RuntimeException) {
            // Other apps' providers can throw anything.
            throw IOException(e)
        }
    }

    private companion object {
        /** Tens of thousands of entries. Someone may pick a video by mistake. */
        const val MAX_BYTES = 10_000_000
    }
}

class BackupTooLargeException : IOException("Too large for a backup")
