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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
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
        waitFor("Belum ada link tersimpan")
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
