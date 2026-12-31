package my.id.arifzyn.matinee.download

import android.app.Application
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.test.utils.robolectric.ShadowMediaCodecConfig
import androidx.test.core.app.ApplicationProvider
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.shadows.ShadowPowerManager
import my.id.arifzyn.matinee.core.playback.MediaServer
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlaybackConnection
import my.id.arifzyn.matinee.core.playback.PlaybackService
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.awaitOnMain
import my.id.arifzyn.matinee.core.playback.startPlaybackService
import my.id.arifzyn.matinee.download.data.DownloadCache
import my.id.arifzyn.matinee.download.data.DownloadCheck
import my.id.arifzyn.matinee.download.data.DownloadFailure
import my.id.arifzyn.matinee.download.data.DownloadFailures
import my.id.arifzyn.matinee.download.data.DownloadPlan
import my.id.arifzyn.matinee.download.data.DownloadPreferences
import my.id.arifzyn.matinee.download.data.DownloadPreparer
import my.id.arifzyn.matinee.download.data.DownloadProblem
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.download.data.DownloadStatus
import my.id.arifzyn.matinee.download.data.VideoDownload
import my.id.arifzyn.matinee.download.data.VideoDownloaderFactory
import my.id.arifzyn.matinee.download.data.defaultChoice

/** Runs the real services against a real local server. Only codecs and connectivity are simulated. */
@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class DownloadTest {

    @get:Rule
    val codecs = ShadowMediaCodecConfig.withAllDefaultSupportedCodecs()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val server = MediaServer()
    private val runner = DownloadServiceRunner(app)
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private lateinit var player: ServiceController<PlaybackService>
    private lateinit var downloads: DownloadRepository
    private lateinit var cache: DownloadCache
    private var list: List<VideoDownload>? = null

    @Before
    fun setUp() {
        connect(app)
        player = startPlaybackService(app)
        downloads = player.get().offlineVideos as DownloadRepository
        cache = downloads.cache
        scope.launch { downloads.downloads.collect { list = it } }
    }

    @After
    fun tearDown() {
        scope.cancel()
        runner.destroy()
        player.destroy()
        server.held.clear()
        server.close()
    }

    @Test
    fun anMp4PlaysWithoutTheServerUntilItIsDeleted() {
        val item = item("clip.mp4?token=x", SourceType.Mp4)
        val plan = ready(item)
        assertEquals(97_336L, plan.sizeOf(plan.options.defaultChoice()))
        downloads.start(plan.request(plan.options.defaultChoice()))
        val done = awaitStatus(DownloadStatus.Finished)
        assertEquals(97_336L, done.downloadedBytes)
        assertEquals("Tes", done.details.title)

        server.offline = true
        server.requests.clear()
        playToReady(item)
        assertEquals("Nothing was asked from the server", 0, server.requests.size)

        assertTrue(cache.usedBytes() >= 97_336L)
        downloads.delete(done.id)
        await { list?.isEmpty() == true && usedOnDisk() == 0L }
        server.offline = false
        playToReady(item)
        assertTrue("Streams again after the deletion", server.requests.isNotEmpty())
    }

    @Test
    fun hlsSavesOnlyTheChosenTracksAndPlaysThemOffline() {
        server.requiredHeader = "Referer" to "https://contoh.id/"
        val item = item("master.m3u8", SourceType.Hls).copy(headers = mapOf("Referer" to "https://contoh.id/"))
        val plan = ready(item)
        assertEquals(listOf(360, 180), plan.options.qualities.map { it.lines })
        assertEquals(listOf("id", "en"), plan.options.audio.map { it.language })
        val low = plan.options.defaultChoice().copy(
            quality = plan.options.qualities.last().id,
            audio = plan.options.audio.last().id,
            subtitle = plan.options.subtitles.single().id,
        )
        assertEquals("12 seconds at 300 kbps", 450_000L, plan.sizeOf(low))
        assertEquals(1_800_000L, plan.sizeOf(plan.options.defaultChoice()))
        val request = plan.request(low)
        plan.close()
        server.requests.clear()
        downloads.start(request)
        val done = awaitStatus(DownloadStatus.Finished)
        assertEquals(180, done.details.lines)
        val paths = server.requests.map { it.path }
        assertTrue(paths.toString(), "audio_en.aac" in paths && "subs_id.vtt" in paths && "seg2.ts" in paths)
        assertFalse("The other language stays out", "audio_id.aac" in paths)
        assertEquals("Every file once", paths.distinct(), paths)

        server.offline = true
        // The link alone is enough, without the headers and with the wrong type.
        val connection = playToReady(item.copy(headers = emptyMap(), sourceType = SourceType.Mp4)) {
            it.tracks.value.subtitles.isNotEmpty()
        }
        connection.release()
    }

    @Test
    fun anEncryptedStreamSavesItsKey() {
        val item = item("aes.m3u8", SourceType.Hls)
        download(item)
        awaitStatus(DownloadStatus.Finished)
        server.offline = true
        playToReady(item)
    }

    @Test
    fun liveProtectedAndBrokenLinksAreRefused() {
        assertEquals(DownloadProblem.Live, refused(item("live.m3u8", SourceType.Hls)))
        assertEquals(DownloadProblem.Protected, refused(item("protected.m3u8", SourceType.Hls)))
        assertEquals(DownloadProblem.LinkExpired, refused(item("tidak-ada.m3u8", SourceType.Hls)))
        assertEquals(DownloadProblem.LinkExpired, refused(item("tidak-ada.mp4", SourceType.Mp4)))
        assertEquals(DownloadProblem.Unsupported, refused(item("clip.mp4", SourceType.Hls)))
        server.aliases["halaman.mp4"] = "expired.html" to "text/html; charset=utf-8"
        assertEquals(DownloadProblem.LinkExpired, refused(item("halaman.mp4", SourceType.Mp4)))
        server.offline = true
        assertEquals(DownloadProblem.NoConnection, refused(item("clip.mp4", SourceType.Mp4)))
        assertEquals(DownloadProblem.NoConnection, refused(item("master.m3u8", SourceType.Hls)))
    }

    @Test
    fun pausesAndContinuesWhereItStopped() {
        server.held += "seg2.ts"
        val item = item("index.m3u8", SourceType.Hls)
        download(item)
        await { list?.singleOrNull()?.let { it.status == DownloadStatus.Downloading && (it.percent ?: 0f) > 50 } == true }
        await { runner.notification?.extras?.getString("android.title") == "Tes" }
        assertEquals(listOf("Jeda", "Batal"), runner.notification?.actions?.map { it.title })

        assertTrue("Runs with the screen off", ShadowPowerManager.getLatestWakeLock().isHeld)
        downloads.pause(list!!.single().id)
        awaitStatus(DownloadStatus.Paused)
        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
        server.held.clear()
        server.requests.clear()
        downloads.resume(list!!.single().id)
        awaitStatus(DownloadStatus.Finished)
        assertEquals(listOf("seg2.ts"), server.requests.map { it.path }.distinct())
        assertEquals(DownloadProblem.AlreadyListed, refused(item))
    }

    @Test
    fun anExpiredLinkIsExplainedAndARetryAsksForNewPlaylists() {
        server.statuses["seg2.ts"] = 403
        download(item("index.m3u8", SourceType.Hls))
        val failed = awaitStatus(DownloadStatus.Failed)
        assertEquals(DownloadFailure.LinkExpired, failed.failure)

        server.statuses.clear()
        server.requests.clear()
        scope.launch { downloads.retry(failed.id) }
        assertNull(awaitStatus(DownloadStatus.Finished).failure)
        assertEquals(setOf("index.m3u8", "seg2.ts"), server.requests.map { it.path }.toSet())
    }

    @Test
    fun aDroppedConnectionContinuesByItself() {
        val item = item("clip.mp4", SourceType.Mp4)
        val plan = ready(item)
        server.cutAfter = 30_000
        downloads.start(plan.request(plan.options.defaultChoice()))
        val done = awaitStatus(DownloadStatus.Finished)
        assertEquals(97_336L, done.downloadedBytes)
        assertTrue("Continues with a range", server.requests.last().headers["range"].orEmpty().startsWith("bytes=9"))
    }

    @Test
    @Suppress("DEPRECATION") // Robolectric only simulates the older classes.
    fun waitsForWifiUnlessTheUserAllowsMobileData() {
        connect(app, ConnectivityManager.TYPE_MOBILE)
        download(item("clip.mp4", SourceType.Mp4))
        awaitStatus(DownloadStatus.WaitingForWifi)
        assertTrue(downloads.waitsForWifi())
        await { runner.notification?.extras?.getString("android.text") == "Menunggu Wi-Fi" }

        scope.launch { downloads.setWifiOnly(false) }
        awaitStatus(DownloadStatus.Finished)
    }

    @Test
    fun losingTheNetworkOnlyPausesTheDownload() {
        server.held += "seg1.ts"
        download(item("index.m3u8", SourceType.Hls))
        await { list?.singleOrNull()?.status == DownloadStatus.Downloading }
        connect(app, type = null)
        awaitStatus(DownloadStatus.WaitingForWifi)
        server.held.clear()
        connect(app)
        awaitStatus(DownloadStatus.Finished)
    }

    @Test
    fun continuesAfterTheAppWasClosed() {
        server.held += "seg2.ts"
        download(item("index.m3u8", SourceType.Hls))
        // Once the last request has arrived, it cannot be counted again below.
        await { usedOnDisk() > 80_000 && server.requests.any { it.path == "seg2.ts" } }
        downloads.manager.release()
        cache.release()
        server.held.clear()
        server.requests.clear()

        val store = PreferenceDataStoreFactory.create(scope = scope) { File(app.filesDir, "lain.preferences_pb") }
        val reopened = DownloadCache(app)
        val next = DownloadRepository(
            app,
            reopened,
            VideoDownloaderFactory(reopened),
            DownloadFailures(store),
            DownloadPreferences(store),
            DownloadNotifications(app),
        )
        shadowOf(app).clearStartedServices()
        var started: Intent? = null
        scope.launch { next.resumeUnfinished() }
        awaitOnMain({ "resume" }) {
            started = started ?: shadowOf(app).nextStartedService
            started != null
        }
        assertEquals(VideoDownloadService::class.java.name, started?.component?.className)

        // What the service does when it starts.
        next.manager.resumeDownloads()
        var after: List<VideoDownload>? = null
        scope.launch { next.downloads.collect { after = it } }
        awaitOnMain({ after.toString() }) { after?.singleOrNull()?.status == DownloadStatus.Finished }
        assertEquals("Saved parts are kept", listOf("seg2.ts"), server.requests.map { it.path })
        next.manager.release()
    }

    @Test
    fun cancellingRemovesWhatWasSaved() {
        server.held += "seg2.ts"
        download(item("index.m3u8", SourceType.Hls))
        await { usedOnDisk() > 40_000 && list?.size == 1 }
        downloads.delete(list!!.single().id)
        await { list?.isEmpty() == true && usedOnDisk() == 0L }
    }

    @Test
    fun twoLinksToTheSameVideoDoNotShareFiles() {
        val first = item("index.m3u8?token=1", SourceType.Hls)
        val second = item("index.m3u8?token=2", SourceType.Hls)
        download(first)
        await { list?.count { it.status == DownloadStatus.Finished } == 1 }
        val firstId = list!!.single().id
        download(second)
        await { list?.count { it.status == DownloadStatus.Finished } == 2 }
        downloads.delete(firstId)
        await { list?.size == 1 }
        server.offline = true
        playToReady(second)
    }

    private fun download(item: PlayableItem) {
        val plan = ready(item)
        downloads.start(plan.request(plan.options.defaultChoice()))
        plan.close()
    }

    private fun ready(item: PlayableItem): DownloadPlan =
        (check(item) as? DownloadCheck.Ready)?.plan ?: error("Refused: ${(check(item) as DownloadCheck.Refused).problem}")

    private fun refused(item: PlayableItem) = (check(item) as? DownloadCheck.Refused)?.problem

    private fun check(item: PlayableItem): DownloadCheck {
        val result = AtomicReference<DownloadCheck>()
        val preparer = DownloadPreparer(app, downloads)
        scope.launch { result.set(preparer.check(item)) }
        await { result.get() != null }
        return result.get()
    }

    private fun playToReady(item: PlayableItem, condition: (PlaybackConnection) -> Boolean = { true }): PlaybackConnection {
        val connection = PlaybackConnection(app)
        connection.open(item)
        awaitOnMain({ connection.state.value.toString() }) {
            connection.state.value.let { it.isPlaying && it.positionMs > 500 } && condition(connection)
        }
        connection.stop()
        shadowOf(Looper.getMainLooper()).idle()
        return connection
    }

    private fun usedOnDisk(): Long = File(app.noBackupFilesDir, "downloads")
        .walk().filter { it.name.endsWith(".exo") }.sumOf { it.length() }

    private fun awaitStatus(status: DownloadStatus): VideoDownload {
        await { list?.singleOrNull()?.status == status }
        return list!!.single()
    }

    private fun await(condition: () -> Boolean) = awaitOnMain({ list.toString() }) {
        runner.deliver()
        condition()
    }

    private fun item(path: String, type: SourceType) =
        server.url(path).let { PlayableItem(id = it, title = "Tes", uri = Uri.parse(it), sourceType = type) }
}
