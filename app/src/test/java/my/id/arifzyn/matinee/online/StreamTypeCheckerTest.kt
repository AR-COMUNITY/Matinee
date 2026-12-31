package my.id.arifzyn.matinee.online

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.core.playback.MediaServer
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.online.data.StreamTypeChecker

@RunWith(RobolectricTestRunner::class)
class StreamTypeCheckerTest {

    private val server = MediaServer()
    private val checker = StreamTypeChecker()

    @After
    fun tearDown() = server.close()

    @Test
    fun readsTheContentType() {
        server.aliases["siaran"] = "index.m3u8" to "application/vnd.apple.mpegurl; charset=utf-8"
        server.aliases["film"] = "clip.mp4" to "video/mp4"
        assertEquals(SourceType.Hls, check("siaran?id=1"))
        assertEquals(SourceType.Mp4, check("film"))
    }

    @Test
    fun looksAtTheContentWhenTheContentTypeIsGeneral() {
        server.aliases["siaran"] = "index.m3u8" to "text/plain"
        server.aliases["film"] = "clip.mp4" to "application/octet-stream"
        assertEquals(SourceType.Hls, check("siaran"))
        assertEquals(SourceType.Mp4, check("film"))
    }

    @Test
    fun unknownWhenTheServerRefuses() {
        server.aliases["film"] = "clip.mp4" to "video/mp4"
        server.requiredHeader = "Referer" to "https://contoh.id/"
        assertEquals(null, check("film"))
        assertEquals(SourceType.Mp4, check("film", mapOf("Referer" to "https://contoh.id/")))
        server.offline = true
        assertEquals(null, check("film"))
    }

    private fun check(path: String, headers: Map<String, String> = emptyMap()) =
        runBlocking { checker.check(server.url(path), headers) }
}
