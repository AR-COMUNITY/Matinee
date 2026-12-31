package my.id.arifzyn.matinee.player

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.test.utils.robolectric.ShadowMediaCodecConfig
import androidx.test.core.app.ApplicationProvider
import my.id.arifzyn.matinee.core.playback.MediaServer
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackService
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.awaitOnMain
import my.id.arifzyn.matinee.core.playback.startPlaybackService
import my.id.arifzyn.matinee.player.subtitle.CueHistory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** Lines from the stream run from 4 to 6 seconds, and from 9 until long after the video ended. */
@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class SubtitleTimingTest {

    @get:Rule
    val codecs = ShadowMediaCodecConfig.withAllDefaultSupportedCodecs()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val server = MediaServer()
    private lateinit var service: ServiceController<PlaybackService>
    private lateinit var connection: PlaybackConnection

    @Before
    fun setUp() {
        server.aliases["subs_id.vtt"] = "subs_late.vtt" to "text/vtt"
        service = startPlaybackService(app)
        connection = PlaybackConnection(app)
    }

    @After
    fun tearDown() {
        connection.release()
        shadowOf(Looper.getMainLooper()).idle()
        service.destroy()
        server.close()
    }

    @Test
    fun linesComeOnTimeAndDoNotHoldUpTheEnd() {
        val player = play(offsetMs = 0)
        assertStartsAt(4_000, awaitLine(player, "Baris tengah"))
        awaitOnMain({ "end" }) { connection.state.value.status == PlaybackStatus.Ended }
        assertTrue(connection.state.value.positionMs < 13_000)
    }

    @Test
    fun linesCanComeEarlier() {
        val player = play(offsetMs = -2_500)
        assertStartsAt(1_500, awaitLine(player, "Baris tengah"))
        awaitOnMain({ "gap" }) { player.currentCues.cues.isEmpty() }
        assertStartsAt(3_500, player.currentPosition)
        assertStartsAt(6_500, awaitLine(player, "Baris panjang"))
        awaitOnMain({ "end" }) { connection.state.value.status == PlaybackStatus.Ended }
    }

    @Test
    fun linesCanComeLater() {
        val player = play(offsetMs = 1_500)
        val history = CueHistory(player)
        player.addListener(history)
        fun lines() = history.cues(1_500).map { it.text.toString() }
        awaitOnMain({ "line" }) { lines() == listOf("Baris tengah") }
        assertStartsAt(5_500, player.currentPosition)
        awaitOnMain({ "gap" }) { lines().isEmpty() }
        assertStartsAt(7_500, player.currentPosition)

        // Nothing from before a jump stays on the screen.
        awaitOnMain({ "line" }) { lines() == listOf("Baris panjang") }
        connection.seekTo(1_000)
        assertEquals(emptyList<String>(), lines())
    }

    private fun play(offsetMs: Long): Player {
        service.get().subtitleTiming.set(offsetMs)
        val uri = server.url("master.m3u8")
        connection.open(PlayableItem(uri, "Tes", Uri.parse(uri), SourceType.Hls), playWhenReady = false)
        awaitOnMain({ "tracks" }) { connection.tracks.value.subtitles.isNotEmpty() }
        connection.selectSubtitle(connection.tracks.value.subtitles.single().id)
        awaitOnMain({ "ready" }) {
            connection.tracks.value.selectedSubtitle != null && connection.state.value.status == PlaybackStatus.Ready
        }
        connection.play()
        return checkNotNull(connection.player.value)
    }

    private fun awaitLine(player: Player, text: String): Long {
        awaitOnMain({ text }) { player.currentCues.cues.any { it.text.toString() == text } }
        return player.currentPosition
    }

    private fun assertStartsAt(expectedMs: Long, positionMs: Long) =
        assertTrue("$positionMs instead of $expectedMs", positionMs in expectedMs - 100..expectedMs + 600)
}
