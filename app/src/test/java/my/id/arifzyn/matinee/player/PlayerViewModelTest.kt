package my.id.arifzyn.matinee.player

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.util.UnstableApi
import androidx.media3.test.utils.robolectric.ShadowMediaCodecConfig
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.runBlocking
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
import my.id.arifzyn.matinee.core.app.DataStoreModule
import my.id.arifzyn.matinee.core.network.NetworkMonitor
import my.id.arifzyn.matinee.core.playback.MediaServer
import my.id.arifzyn.matinee.core.playback.PlayQueue
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackService
import my.id.arifzyn.matinee.core.playback.PlayerPreferences
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.awaitOnMain
import my.id.arifzyn.matinee.core.playback.startPlaybackService
import my.id.arifzyn.matinee.player.subtitle.SubtitleLoader

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerViewModelTest {

    @get:Rule
    val codecs = ShadowMediaCodecConfig.withAllDefaultSupportedCodecs()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val server = MediaServer()
    private val queue = PlayQueue()
    private val preferences = PlayerPreferences(DataStoreModule.providePreferences(context))
    private lateinit var service: ServiceController<PlaybackService>
    private lateinit var connection: PlaybackConnection
    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        service = startPlaybackService(context)
        connection = PlaybackConnection(context)
        viewModel = PlayerViewModel(
            savedState = SavedStateHandle(),
            connection = connection,
            externalVideos = ExternalVideoResolver(context),
            playQueue = queue,
            preferences = preferences,
            subtitles = SubtitleLoader(context),
            network = NetworkMonitor(context),
        )
    }

    @After
    fun tearDown() {
        connection.release()
        shadowOf(Looper.getMainLooper()).idle()
        service.destroy()
        server.close()
    }

    @Test
    fun leavingPausesByDefault() {
        play()
        viewModel.onStop()
        await { !it.playback.playRequested }
    }

    @Test
    fun backgroundAudioKeepsPlaying() {
        runBlocking { preferences.setBackgroundAudio(true) }
        await { it.settings.backgroundAudio }
        play()
        viewModel.onStop()
        val position = viewModel.uiState.value.playback.positionMs
        await { it.playback.positionMs > position + 1_000 }
        assertTrue(viewModel.uiState.value.playback.isPlaying)
    }

    @Test
    fun aSubtitleFileBelongsToOneVideo() {
        val items = (1..2).map { item("clip.mp4?n=$it") }
        queue.items = items
        viewModel.open(items.first())
        await { it.playback.isPlaying }

        val file = File(context.cacheDir, "film.srt")
        file.writeText("1\n00:00:00,000 --> 00:00:10,000\nHalo\n")
        viewModel.onPickingSubtitle()
        await { !it.playback.playRequested }
        viewModel.onSubtitlePicked(Uri.fromFile(file))
        await { it.subtitleFile?.active == true && it.playback.playRequested }
        assertEquals("film.srt", viewModel.uiState.value.subtitleFile?.file?.name)

        viewModel.selectSubtitle(null)
        await { it.subtitleFile?.active == false }
        viewModel.useSubtitleFile()
        viewModel.next()
        await { it.playback.itemId == items.last().id && it.subtitleFile == null }
    }

    private fun play() {
        viewModel.open(item("clip.mp4"))
        await { it.playback.isPlaying }
    }

    private fun item(path: String) = server.url(path).let {
        PlayableItem(id = it, title = "Tes", uri = Uri.parse(it), sourceType = SourceType.Mp4)
    }

    private fun await(condition: (PlayerUiState) -> Boolean) =
        awaitOnMain({ viewModel.uiState.value.toString() }) { condition(viewModel.uiState.value) }
}
