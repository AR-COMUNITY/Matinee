package my.id.arifzyn.matinee.core.playback

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.test.utils.robolectric.ShadowMediaCodecConfig
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** Runs the real service, session, and ExoPlayer. Only the codecs are simulated. */
@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class PlaybackConnectionTest {

    @get:Rule
    val codecs = ShadowMediaCodecConfig.withAllDefaultSupportedCodecs()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val server = MediaServer()
    private lateinit var service: ServiceController<PlaybackService>
    private lateinit var connection: PlaybackConnection

    @Before
    fun setUp() {
        // Robolectric does not start bound services by itself.
        service = Robolectric.buildService(PlaybackService::class.java).create()
        val binder = service.get().onBind(
            android.content.Intent(androidx.media3.session.MediaSessionService.SERVICE_INTERFACE),
        )
        shadowOf(context as android.app.Application).setComponentNameAndServiceForBindService(
            android.content.ComponentName(context, PlaybackService::class.java),
            binder,
        )
        connection = PlaybackConnection(context)
    }

    @After
    fun tearDown() {
        connection.release()
        shadowOf(Looper.getMainLooper()).idle()
        service.destroy()
        server.close()
    }

    @Test
    fun playsALocalFile() {
        val file = File(context.cacheDir, "clip.mp4")
        file.writeBytes(checkNotNull(javaClass.getResource("/media/clip.mp4")).readBytes())

        connection.open(item(Uri.fromFile(file).toString(), SourceType.Local))

        awaitState { it.isPlaying }
        assertEquals(12_000.0, connection.state.value.durationMs!!.toDouble(), 200.0)
        assertTrue(connection.state.value.isSeekable)
    }

    @Test
    fun playsMp4AndSeeks() {
        connection.open(item(server.url("clip.mp4?token=x"), SourceType.Mp4), playWhenReady = false)
        awaitState { it.status == PlaybackStatus.Ready }

        connection.seekTo(6_000)
        awaitState { it.status == PlaybackStatus.Ready && it.positionMs == 6_000L }
        connection.skipBack()
        awaitState { it.positionMs == 0L }
    }

    @Test
    fun playsHls() {
        connection.open(item(server.url("index.m3u8"), SourceType.Hls))
        awaitState { it.isPlaying && it.durationMs != null }
        assertFalse(connection.state.value.isLive)
    }

    @Test
    fun recognizesALiveStream() {
        connection.open(item(server.url("live.m3u8"), SourceType.Hls), playWhenReady = false)
        awaitState { it.isLive }
    }

    @Test
    fun recoversAfterTheConnectionDrops() {
        connection.open(item(server.url("index.m3u8"), SourceType.Hls), positionMs = 5_000, playWhenReady = false)
        server.offline = true
        awaitState { it.error == PlaybackError.NoConnection }

        server.offline = false
        connection.retry()
        awaitState { it.status == PlaybackStatus.Ready }
        assertEquals(5_000L, connection.state.value.positionMs)
    }

    @Test
    fun reportsBrokenAndRefusedLinks() {
        connection.open(item(server.url("missing.mp4"), SourceType.Mp4))
        awaitState { it.error == PlaybackError.NotFound }

        server.forcedStatus = 403
        connection.open(item(server.url("clip.mp4"), SourceType.Mp4))
        awaitState { it.error == PlaybackError.AccessRefused }
    }

    @Test
    fun reportsAMissingFile() {
        connection.open(item("file:///does/not/exist.mp4", SourceType.Local))
        awaitState { it.error == PlaybackError.FileMissing }
    }

    @Test
    fun movesThroughTheQueue() {
        val queue = (1..3).map { item(server.url("clip.mp4?n=$it"), SourceType.Mp4) }
        connection.open(queue[1], queue, playWhenReady = false)
        awaitState { it.status == PlaybackStatus.Ready && it.itemId == queue[1].id }
        assertTrue(connection.state.value.hasPrevious && connection.state.value.hasNext)

        connection.next()
        awaitState { it.itemId == queue[2].id && !it.hasNext }
        connection.previous()
        connection.previous()
        awaitState { it.itemId == queue[0].id && !it.hasPrevious }
    }

    @Test
    fun aStreamThatNeedsARefererPlaysOnlyWithIt() {
        server.requiredHeader = "Referer" to "https://contoh.id/"
        val item = item(server.url("index.m3u8"), SourceType.Hls)
        connection.open(item)
        awaitState { it.error == PlaybackError.AccessRefused }

        server.requests.clear()
        val headers = mapOf("Referer" to "https://contoh.id/", "User-Agent" to "Uji/1.0", "X-Kunci" to "a b")
        connection.open(item.copy(headers = headers))
        awaitState { it.isPlaying }
        assertTrue("Playlists and segments", server.requests.map { it.path }.distinct().size > 1)
        server.requests.forEach { request ->
            headers.forEach { (name, value) -> assertEquals(value, request.headers[name.lowercase()]) }
        }
    }

    @Test
    fun headersAreNotSentForTheNextItem() {
        val first = item(server.url("index.m3u8"), SourceType.Hls)
            .copy(headers = mapOf("Referer" to "https://contoh.id/", "X-Kunci" to "rahasia"))
        val second = item(server.url("clip.mp4"), SourceType.Mp4)
        connection.open(first, listOf(first, second))
        awaitState { it.isPlaying }

        connection.next()
        awaitState { it.isPlaying && it.itemId == second.id }
        val request = server.requests.last { it.path == "clip.mp4" }
        assertEquals(null, request.headers["referer"])
        assertEquals(null, request.headers["x-kunci"])
    }

    @Test
    fun stopUnloadsTheVideo() {
        val item = item(server.url("clip.mp4"), SourceType.Mp4)
        connection.open(item)
        awaitState { it.isPlaying }
        assertTrue(connection.isCurrent(item))

        connection.stop()
        awaitState { it.status == PlaybackStatus.Idle }
        assertFalse(connection.isCurrent(item))
    }

    private fun item(url: String, type: SourceType) =
        PlayableItem(id = url, title = "Tes", uri = Uri.parse(url), sourceType = type)

    private fun awaitState(condition: (PlaybackState) -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15)
        while (!condition(connection.state.value)) {
            check(System.nanoTime() < deadline) { "Timed out in ${connection.state.value}" }
            shadowOf(Looper.getMainLooper()).idleFor(20, TimeUnit.MILLISECONDS)
            Thread.sleep(2)
        }
    }
}
