package my.id.arifzyn.matinee.online.data

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.httpSourceFactory

/** Asks the server what a link is, for links whose path does not say it. */
class StreamTypeChecker @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Null when the server does not answer in time, or answers with something else. */
    suspend fun check(url: String, headers: Map<String, String>): SourceType? {
        // A blocked socket cannot be cancelled, so stop waiting for it instead.
        val answer = scope.async { ask(url, headers) }
        return withTimeoutOrNull(TIMEOUT_MS) { answer.await() }
    }

    @OptIn(UnstableApi::class)
    private fun ask(url: String, headers: Map<String, String>): SourceType? {
        val source = httpSourceFactory(headers)
            .setConnectTimeoutMs(TIMEOUT_MS.toInt())
            .setReadTimeoutMs(TIMEOUT_MS.toInt())
            .createDataSource()
        return try {
            source.open(DataSpec(url.toUri()))
            typeFromContentType(source.contentType()) ?: typeFromStart(source.readStart())
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } finally {
            try {
                source.close()
            } catch (_: IOException) {
                // The answer is known already.
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun HttpDataSource.contentType(): String? = responseHeaders.entries
        .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
        ?.value?.firstOrNull()

    @OptIn(UnstableApi::class)
    private fun HttpDataSource.readStart(): ByteArray {
        val buffer = ByteArray(START_BYTES)
        var size = 0
        while (size < buffer.size) {
            val count = read(buffer, size, buffer.size - size)
            if (count == C.RESULT_END_OF_INPUT) break
            size += count
        }
        return buffer.copyOf(size)
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val START_BYTES = 12
    }
}

/** Every video that is a single file counts as MP4: the player reads its real format itself. */
internal fun typeFromContentType(contentType: String?): SourceType? {
    val mime = contentType?.substringBefore(';')?.trim()?.lowercase() ?: return null
    return when {
        mime.endsWith("mpegurl") -> SourceType.Hls
        mime.startsWith("video/") || mime == "application/mp4" -> SourceType.Mp4
        else -> null
    }
}

/** Many servers send a general content type, but both formats start in a recognizable way. */
internal fun typeFromStart(bytes: ByteArray): SourceType? {
    val text = bytes.toString(Charsets.ISO_8859_1)
    return when {
        text.removePrefix("\u00EF\u00BB\u00BF").startsWith("#EXTM3U") -> SourceType.Hls
        text.startsWith("ftyp", startIndex = 4) -> SourceType.Mp4
        else -> null
    }
}
