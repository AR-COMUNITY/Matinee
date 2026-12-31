package my.id.arifzyn.matinee.online

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import my.id.arifzyn.matinee.MainActivity
import my.id.arifzyn.matinee.core.playback.MediaServer
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.toPlayableItem
import my.id.arifzyn.matinee.download.VideoDownloadService
import my.id.arifzyn.matinee.share.ShareActivity

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h1200dp")
class OnlineTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val server = MediaServer()
    private val app: Application get() = rule.activity.application

    @Before
    fun setUp() {
        rule.onNodeWithText("Online").performClick()
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun detectsTheTypeWhileTyping() {
        url().performTextInput("https://contoh.id/index.m3u8?token=abc")
        waitFor("HLS")
    }

    @Test
    fun explainsAWrongLink() {
        url().performTextInput("contoh.id/a.mp4")
        click("Putar")
        waitFor("Link harus diawali http:// atau https://")
        assertNull(startedItem())
    }

    @Test
    fun headersGoWithOneLinkOnly() {
        url().performTextInput("https://contoh.id/a.mp4?token=1")
        click("Header khusus")
        field("Referer").performTextInput("https://contoh.id/")
        click("Tambah header")
        field("Nama header").performTextInput("X-Kunci")
        field("Nilai header").performTextInput("rahasia")
        click("Putar")
        assertEquals(mapOf("Referer" to "https://contoh.id/", "X-Kunci" to "rahasia"), startedItem()?.headers)

        url().performTextReplacement("https://contoh.id/a.mp4?token=2")
        click("Putar")
        assertEquals("A new token is still the same video", 2, startedItem()?.headers?.size)

        url().performTextReplacement("https://contoh.id/b.mp4")
        click("Putar")
        assertEquals(emptyMap<String, String>(), startedItem()?.headers)
    }

    @Test
    fun asksTheServerWhenThePathIsUnclear() {
        server.aliases["siaran"] = "index.m3u8" to "application/x-mpegURL"
        url().performTextInput(server.url("siaran"))
        click("Putar")
        rule.waitUntil(TIMEOUT_MS) { shadowOf(app).peekNextStartedActivity() != null }
        assertEquals(SourceType.Hls, startedItem()?.sourceType)
    }

    @Test
    fun letsTheUserChooseWhenNobodyKnows() {
        url().performTextInput(server.url("tidak-ada"))
        click("Putar")
        waitFor("Jenis video tidak terdeteksi. Pilih jenisnya untuk melanjutkan.")
        assertNull(startedItem())
        rule.onNodeWithText("MP4").performClick()
        rule.waitForIdle()
        assertEquals(SourceType.Mp4, startedItem()?.sourceType)
    }

    @Test
    fun savesEditsDeletesAndRestores() {
        save("https://contoh.id/film/Liburan.mp4?token=x")
        waitFor("Liburan")
        rule.onNodeWithText("contoh.id/film/Liburan.mp4").assertExists()
        rule.onNodeWithText("Tempel link .m3u8 atau .mp4").assertExists()

        menu("Liburan", "Edit")
        waitFor("Mengedit Liburan")
        url().performTextReplacement("https://contoh.id/film/baru.m3u8")
        click("Simpan")
        rule.onNode(hasContentDescription("Nama") and hasSetTextAction()).performTextReplacement("Siaran")
        confirmSave()
        waitFor("contoh.id/film/baru.m3u8")
        rule.onNodeWithText("Liburan").assertDoesNotExist()

        menu("Siaran", "Hapus")
        waitFor("Belum ada link tersimpan")
        rule.onNodeWithText("Urungkan").performClick()
        waitFor("Siaran")

        rule.onNodeWithText("Siaran").performClick()
        rule.waitForIdle()
        assertEquals("https://contoh.id/film/baru.m3u8", startedItem()?.uri.toString())
    }

    @Test
    fun downloadsAfterAskingAndOpensTheList() {
        url().performTextInput(server.url("clip.mp4"))
        click("Unduh")
        waitFor("Ukuran: 97 KB")
        rule.onAllNodes(hasText("Unduh"))[1].performClick()
        waitFor("Hanya Wi-Fi")
        val service = generateSequence { shadowOf(app).nextStartedService }
            .first { it.component?.className == VideoDownloadService::class.java.name }
        assertEquals(VideoDownloadService::class.java.name, service.component?.className)
    }

    @Test
    fun aLiveStreamCannotBeDownloaded() {
        url().performTextInput(server.url("live.m3u8"))
        click("Unduh")
        waitFor("Tidak bisa diunduh")
        rule.onNodeWithText("Tutup").performClick()
        rule.onNodeWithText("Tidak bisa diunduh").assertDoesNotExist()
    }

    @Test
    fun copiesAndPastes() {
        save("https://contoh.id/film.mp4?token=x")
        waitFor("film")
        menu("film", "Salin link")
        val clipboard = app.getSystemService(ClipboardManager::class.java)
        assertEquals("https://contoh.id/film.mp4?token=x", clipboard.primaryClip?.getItemAt(0)?.text)

        clipboard.setPrimaryClip(ClipData.newPlainText(null, "Tonton https://contoh.id/lain.m3u8 ya"))
        rule.onNodeWithContentDescription("Tempel dari papan klip").performClick()
        waitFor("https://contoh.id/lain.m3u8")
    }

    @Test
    fun aSharedLinkFillsTheFormWithoutPlaying() {
        rule.onNodeWithText("Video").performClick()
        val share = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Cek https://contoh.id/bagikan.mp4?x=1 bagus")
        Robolectric.buildActivity(ShareActivity::class.java, share).create()
        waitFor("https://contoh.id/bagikan.mp4?x=1")

        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    private fun save(link: String) {
        url().performTextInput(link)
        click("Simpan")
        confirmSave()
    }

    private fun confirmSave() {
        waitFor("Simpan link")
        rule.onAllNodes(hasText("Simpan"))[1].performClick()
        rule.waitUntilDoesNotExist(hasText("Simpan link"), TIMEOUT_MS)
    }

    private fun menu(name: String, action: String) {
        rule.onNodeWithContentDescription("Opsi untuk $name").performScrollTo().performClick()
        rule.onNodeWithText(action).performClick()
        rule.waitForIdle()
    }

    private fun url() = field("Link video")

    private fun field(label: String) = rule.onNode(hasContentDescription(label) and hasSetTextAction())

    private fun click(text: String) {
        rule.onNodeWithText(text).performClick()
        rule.waitForIdle()
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)

    private fun startedItem(): PlayableItem? =
        shadowOf(app).nextStartedActivity?.getBundleExtra("item")?.toPlayableItem()

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
