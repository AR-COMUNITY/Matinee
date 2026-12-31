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
import kotlinx.coroutines.flow.first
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
import my.id.arifzyn.matinee.core.database.DatabaseModule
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
import my.id.arifzyn.matinee.history.data.HistoryRepository
import my.id.arifzyn.matinee.player.subtitle.SubtitleLoader

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerViewModelTest {

    @get:Rule
    val codecs = ShadowMediaCodecConfig.withAllDefaultSupportedCodecs()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val server = MediaServer()
    private val queue = PlayQueue()
    private val store = DataStoreModule.providePreferences(context)
    private val preferences = PlayerPreferences(store)
    private val database = DatabaseModule.provideDatabase(context)
    private val history = HistoryRepository(database.history(), store)
    private lateinit var service: ServiceController<PlaybackService>
    private lateinit var connection: PlaybackConnection
    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        service = startPlaybackService(context)
        connection = PlaybackConnection(context)
        viewModel = newViewModel()
    }

    private fun newViewModel() = PlayerViewModel(
        savedState = SavedStateHandle(),
        connection = connection,
        externalVideos = ExternalVideoResolver(context),
        playQueue = queue,
        preferences = preferences,
        subtitles = SubtitleLoader(context),
        history = history,
        network = NetworkMonitor(context),
        subtitleTiming = service.get().subtitleTiming,
        sleepTimer = service.get().sleepTimer,
    )

    @After
    fun tearDown() {
        connection.release()
        shadowOf(Looper.getMainLooper()).idle()
        service.destroy()
        database.close()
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

    /**
     * long.mp4 has no sound. The simulated audio output takes everything at once, so with a long
     * soundtrack the player can run out of audio before it starts, which a phone cannot do.
     */
    @Test
    fun continuesWhereTheLastTimeEnded() {
        val video = item("long.mp4")
        viewModel.open(video)
        await { it.playback.isPlaying }
        assertEquals(null, viewModel.uiState.value.resumedFromMs)
        viewModel.seekTo(40_000)
        await { it.playback.positionMs > 41_000 }
        viewModel.togglePlay()
        awaitPosition(video) { it > 41_000 }

        // Closed and opened again.
        connection.stop()
        connection.release()
        connection = PlaybackConnection(context)
        viewModel = newViewModel()
        viewModel.open(video)
        await { it.playback.isPlaying }
        assertTrue(viewModel.uiState.value.playback.positionMs in 41_000..45_000)
        assertTrue(viewModel.uiState.value.resumedFromMs != null)

        viewModel.startOver()
        await { it.playback.positionMs < 5_000 && it.resumedFromMs == null }
    }

    @Test
    fun savesWhilePlayingAndForgetsTheSpotNearTheEnd() {
        val video = item("long.mp4")
        viewModel.open(video)
        await { it.playback.isPlaying }
        awaitPosition(video) { it in 5_000..12_000 }
        viewModel.seekTo(80_000)
        await { runBlocking { database.history().all().first().single().finished } }
        assertEquals(0L, runBlocking { history.positionOf(video.id) })
    }

    @Test
    fun theQueueKeepsThePositionOfEveryVideo() {
        val items = listOf(item("long.mp4?n=1"), item("long.mp4?n=2"))
        runBlocking { history.record(items[1], 30_000, 90_000, ended = false) }
        queue.items = items
        viewModel.open(items[0])
        await { it.playback.isPlaying }
        viewModel.seekTo(50_000)
        await { it.playback.positionMs > 50_500 }
        viewModel.next()
        await { it.playback.itemId == items[1].id && it.playback.positionMs >= 30_000 && it.resumedFromMs == 30_000L }
        awaitPosition(items[0]) { it > 50_000 }
    }

    @Test
    fun theSleepTimerPausesInTheBackground() {
        runBlocking { preferences.setBackgroundAudio(true) }
        await { it.settings.backgroundAudio }
        viewModel.open(item("long.mp4"))
        await { it.playback.isPlaying }
        service.get().sleepTimer.start(minutes = 1)
        viewModel.onStop()
        await { it.playback.positionMs > 50_000 }
        assertTrue(viewModel.uiState.value.playback.playRequested)
        await { !it.playback.playRequested && it.sleepTimer == null }
        assertTrue("${viewModel.uiState.value.playback.positionMs}", viewModel.uiState.value.playback.positionMs in 58_000..64_000)

        // Playing again is not interrupted.
        viewModel.togglePlay()
        await { it.playback.positionMs > 70_000 }
    }

    @Test
    fun theSleepTimerCanBeTurnedOff() {
        viewModel.setSleepTimer(15)
        await { it.sleepTimer?.minutes == 15 }
        viewModel.setSleepTimer(30)
        await { it.sleepTimer?.minutes == 30 }
        viewModel.setSleepTimer(null)
        await { it.sleepTimer == null }
    }

    @Test
    fun movedSubtitlesBelongToOneVideo() {
        val items = (1..2).map { item("clip.mp4?n=$it") }
        queue.items = items
        viewModel.open(items.first())
        await { it.playback.isPlaying }
        viewModel.setSubtitleOffset(-99_000)
        await { it.subtitleOffsetMs == -30_000L }
        viewModel.next()
        await { it.playback.itemId == items.last().id && it.subtitleOffsetMs == 0L }
    }

    @Test
    fun aPausedHistoryRecordsNothing() {
        runBlocking { history.setPaused(true) }
        play()
        viewModel.togglePlay()
        await { !it.playback.playRequested }
        // Waits for everything that was recorded before.
        assertEquals(0L, runBlocking { history.positionOf("x") })
        assertEquals(0, runBlocking { database.history().all().first().size })
    }

    private fun awaitPosition(item: PlayableItem, condition: (Long) -> Boolean) =
        await { condition(runBlocking { history.positionOf(item.id) }) }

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
