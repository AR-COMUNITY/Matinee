package my.id.arifzyn.matinee.download

import android.net.Uri
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import my.id.arifzyn.matinee.core.playback.AudioOption
import my.id.arifzyn.matinee.core.playback.QualityOption
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.SubtitleOption
import my.id.arifzyn.matinee.core.playback.TrackChoice
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.download.data.DownloadDetails
import my.id.arifzyn.matinee.download.data.DownloadFailure
import my.id.arifzyn.matinee.download.data.DownloadProblem
import my.id.arifzyn.matinee.download.data.DownloadStatus
import my.id.arifzyn.matinee.download.data.VideoDownload

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h1200dp")
class DownloadsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions = DownloadsActions(
        onPlay = { calls += "play ${it.id}" },
        onPause = { calls += "pause ${it.id}" },
        onResume = { calls += "resume ${it.id}" },
        onRetry = { calls += "retry ${it.id}" },
        onDelete = { calls += "delete ${it.id}" },
        onReload = { calls += "reload" },
    )

    @Test
    fun everyStatusHasItsOwnAction() {
        show(
            ready(
                download("A", DownloadStatus.Downloading, percent = 45f),
                download("B", DownloadStatus.Paused, percent = 10f),
                download("C", DownloadStatus.Failed, failure = DownloadFailure.LinkExpired),
                download("D", DownloadStatus.Finished),
                download("E", DownloadStatus.WaitingForWifi),
            ),
        )
        rule.onNodeWithText("45%, 120 MB dari 300 MB").assertExists()
        rule.onNodeWithText("Dijeda, 10%, 120 MB dari 300 MB").assertExists()
        rule.onNodeWithText("Link mungkin sudah kedaluwarsa", substring = true).assertExists()
        rule.onNodeWithText("720p, 120 MB").assertExists()
        rule.onNodeWithText("Menunggu Wi-Fi").assertExists()
        rule.onNodeWithText("tidak muncul di galeri", substring = true).assertExists()

        rule.onNodeWithContentDescription("Jeda unduhan A").performClick()
        rule.onNodeWithContentDescription("Lanjutkan unduhan B").performClick()
        rule.onNodeWithContentDescription("Coba lagi unduhan C").performClick()
        rule.onNodeWithText("A").performClick()
        rule.onNodeWithText("D").performClick()
        assertEquals(listOf("pause A", "resume B", "retry C", "play D"), calls)
    }

    @Test
    fun deletingAsksFirst() {
        show(ready(download("D", DownloadStatus.Finished)))
        rule.onNodeWithContentDescription("Hapus unduhan D").performClick()
        rule.onNodeWithText("Hapus unduhan ini?").assertExists()
        rule.onNodeWithText("Kembali").performClick()
        assertEquals(emptyList<String>(), calls)
        rule.onNodeWithContentDescription("Hapus unduhan D").performClick()
        rule.onNodeWithText("Hapus").performClick()
        assertEquals(listOf("delete D"), calls)
    }

    @Test
    fun emptyAndFailedAreExplained() {
        val state = mutableStateOf<DownloadsUiState>(ready())
        rule.setContent { MatineeTheme { Surface { DownloadsScreen(state.value, actions) } } }
        rule.onNodeWithText("Belum ada unduhan").assertExists()
        state.value = DownloadsUiState.Failed
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(listOf("reload"), calls)
    }

    @Test
    fun choicesChangeAndAFullPhoneCannotStart() {
        var chosen: TrackChoice? = null
        val state = StartDownloadUiState.Choosing(
            title = "Film",
            options = TrackOptions(
                qualities = listOf(QualityOption("a", 1080, 1), QualityOption("b", 480, 1)),
                audio = listOf(AudioOption("id", null, "id", 2), AudioOption("en", null, "en", 6)),
                subtitles = listOf(SubtitleOption("s", null, "id", "VTT")),
            ),
            choice = TrackChoice("a", "id", null),
            sizeBytes = 2_000_000_000,
            sizeIsExact = false,
            freeBytes = 1_000_000_000,
            hasSpace = false,
            waitsForWifi = true,
        )
        rule.setContent {
            MatineeTheme { StartDownloadDialog(state, StartDownloadActions(onChoose = { chosen = it })) }
        }
        rule.onNodeWithText("Perkiraan ukuran: 2,0 GB").assertExists()
        rule.onNodeWithText("Penyimpanan tidak cukup", substring = true).assertExists()
        rule.onNodeWithText("Unduh").assertIsNotEnabled()
        rule.onNodeWithText("480p").performScrollTo().performClick()
        assertEquals(TrackChoice("b", "id", null), chosen)
    }

    @Test
    fun refusalsAreExplained() {
        val state = mutableStateOf<StartDownloadUiState>(
            StartDownloadUiState.Refused(DownloadProblem.Live),
        )
        rule.setContent {
            MatineeTheme { StartDownloadDialog(state.value, StartDownloadActions(onRetry = { calls += "retry" })) }
        }
        rule.onNodeWithText("Ini siaran langsung", substring = true).assertExists()
        rule.onNodeWithText("Coba lagi").assertDoesNotExist()
        state.value = StartDownloadUiState.Refused(DownloadProblem.LinkExpired)
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(listOf("retry"), calls)
    }

    private fun show(state: DownloadsUiState) =
        rule.setContent { MatineeTheme { Surface { DownloadsScreen(state, actions) } } }

    private fun ready(vararg downloads: VideoDownload) =
        DownloadsUiState.Ready(downloads.toList(), usedBytes = 120_000_000, freeBytes = 20_000_000_000, wifiOnly = true)

    private fun download(
        id: String,
        status: DownloadStatus,
        percent: Float? = null,
        failure: DownloadFailure? = null,
    ) = VideoDownload(
        id = id,
        link = Uri.parse("https://contoh.id/$id.mp4"),
        details = DownloadDetails(id, SourceType.Hls, emptyMap(), lines = 720),
        status = status,
        downloadedBytes = 120_000_000,
        totalBytes = 300_000_000,
        percent = percent,
        failure = failure,
    )
}
