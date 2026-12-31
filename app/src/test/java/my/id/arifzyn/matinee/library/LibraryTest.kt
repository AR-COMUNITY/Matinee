package my.id.arifzyn.matinee.library

import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.app.Application
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
import my.id.arifzyn.matinee.core.database.DatabaseModule
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.MainActivity
import my.id.arifzyn.matinee.library.FakeMediaStore.Companion.row
import my.id.arifzyn.matinee.player.PlayerActivity

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class LibraryTest {

    @get:Rule
    val rule = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val mediaStore = FakeMediaStore.install()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun setUp() {
        mediaStore.show(
            row(1, "Sunset.mp4"),
            row(2, "Tutorial.mkv", folder = "Download"),
            row(3, "Bandung.mp4", folder = "Download"),
        )
    }

    @After
    fun tearDown() = scenario.close()

    @Test
    fun explainsWhyBeforeAsking() {
        launch()
        waitFor("Izinkan akses video")
        rule.onNodeWithText("Izinkan").assertExists()
        rule.onNodeWithContentDescription("Cari video").assertDoesNotExist()
    }

    @Test
    fun partialAccessOffersToChooseMore() {
        launch(READ_MEDIA_VISUAL_USER_SELECTED)
        waitFor("Sunset")
        rule.onNodeWithText("Pilih lagi").assertExists()
    }

    @Test
    fun showsVideosAndFollowsChanges() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        rule.onNodeWithText("Kamera, 412 MB").assertExists()

        mediaStore.show(row(4, "Baru.mp4"))
        waitFor("Baru")
        rule.onNodeWithText("Sunset").assertDoesNotExist()
    }

    @Test
    fun missingDetailsDoNotBreakTheList() {
        mediaStore.show(row(5, name = null, folder = null, durationMs = null))
        launch(READ_MEDIA_VIDEO)
        waitFor("Video tanpa nama")
        rule.onNodeWithText("Penyimpanan utama, 412 MB").assertExists()
    }

    @Test
    fun searchFiltersByName() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        rule.onNodeWithContentDescription("Cari video").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("band")
        rule.waitUntilDoesNotExist(hasText("Sunset"), TIMEOUT_MS)
        rule.onNodeWithText("Bandung").assertExists()

        rule.onNodeWithContentDescription("Tutup pencarian").performClick()
        waitFor("Sunset")
    }

    @Test
    fun folderStaysOpenAcrossTabsAndClosesOnBack() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        tab("Folder").performClick()
        rule.onNodeWithText("2 video").performClick()
        waitFor("Tutorial")
        rule.onNodeWithText("Sunset").assertDoesNotExist()

        tab("Online").performClick()
        waitFor("Header khusus")
        tab("Video").performClick()
        waitFor("Tutorial")

        rule.onNodeWithContentDescription("Kembali").performClick()
        waitFor("2 video")
    }

    @Test
    fun playingAVideoOpensThePlayer() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        rule.onNodeWithText("Sunset").performClick()
        rule.waitForIdle()

        val started = shadowOf(app).nextStartedActivity
        assertEquals(PlayerActivity::class.java.name, started.component?.className)
    }

    @Test
    fun menuShowsDetails() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        rule.onNodeWithContentDescription("Opsi untuk Sunset").performClick()
        rule.onNodeWithText("Detail").performClick()
        waitFor("Sunset.mp4")
        rule.onNode(hasText("Durasi") and hasText("01:01")).assertExists()
    }

    @Test
    fun favoritesFollowTheMenuAndTheFiles() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        tab("Favorit").performClick()
        waitFor("Belum ada favorit")
        tab("Terbaru").performClick()
        listOf("Sunset", "Bandung").forEach { addFavorite(it) }
        tab("Favorit").performClick()
        waitFor("Bandung")
        rule.onNodeWithText("Tutorial").assertDoesNotExist()

        rule.onNodeWithContentDescription("Opsi untuk Sunset").performClick()
        rule.onNodeWithText("Hapus dari Favorit").performClick()
        rule.waitUntilDoesNotExist(hasText("Sunset"), TIMEOUT_MS)

        // Deleted outside the app.
        mediaStore.show(row(1, "Sunset.mp4"))
        waitFor("Belum ada favorit")
    }

    @Test
    fun heroContinuesTheLatestVideoThatStillExists() {
        watch(
            watched(video(1).uri.toString(), "Sunset", watchedAtMs = 1),
            watched(video(99).uri.toString(), "Sudah dihapus", watchedAtMs = 2),
        )
        launch(READ_MEDIA_VIDEO)
        waitFor("Lanjut dari 12:48, sisa 20 menit")
        rule.onNodeWithText("Sudah dihapus").assertDoesNotExist()
        rule.onNodeWithText("Lanjut dari 12:48", substring = true).performClick()
        rule.waitForIdle()
        assertEquals(PlayerActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)

        mediaStore.show(row(2, "Tutorial.mkv"))
        rule.waitUntilDoesNotExist(hasText("Lanjut dari", substring = true), TIMEOUT_MS)
    }

    @Test
    fun heroShowsALinkWithoutAccessToTheVideos() {
        watch(watched("https://contoh.id/a.m3u8", "Server rumah", SourceType.Hls))
        launch()
        waitFor("Server rumah")
        rule.onNodeWithText("Izinkan").assertExists()
    }

    private fun addFavorite(title: String) {
        rule.onNodeWithContentDescription("Opsi untuk $title").performClick()
        rule.onNodeWithText("Tambah ke Favorit").performClick()
        rule.waitForIdle()
    }

    private fun watched(id: String, title: String, type: SourceType = SourceType.Local, watchedAtMs: Long = 1) =
        WatchedVideo(id, title, id, type, emptyMap(), 768_000, 1_920_000, finished = false, watchedAtMs = watchedAtMs)

    /** Writes to the database before the app opens it. */
    private fun watch(vararg videos: WatchedVideo) = runBlocking {
        val database = DatabaseModule.provideDatabase(app)
        videos.forEach { database.history().save(it) }
        database.close()
    }

    @Test
    fun sortChoiceIsApplied() {
        launch(READ_MEDIA_VIDEO)
        waitFor("Sunset")
        assertTrue("Newest first", top("Bandung") < top("Sunset"))
        rule.onNodeWithContentDescription("Urutkan").performClick()
        rule.onNodeWithText("Terlama dulu").performClick()
        rule.waitUntil(TIMEOUT_MS) { top("Sunset") < top("Bandung") }
    }

    private fun top(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    private fun launch(vararg granted: String) {
        shadowOf(app).grantPermissions(*granted)
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)

    private fun tab(label: String) = rule.onNode(
        hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
