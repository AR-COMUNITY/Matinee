package my.id.arifzyn.matinee.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.history.data.WatchedVideo

@RunWith(RobolectricTestRunner::class)
class HistoryScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private var uiState by mutableStateOf<HistoryUiState>(HistoryUiState.Loading)
    private val calls = mutableListOf<String>()

    @Test
    fun listsAndRemoves() {
        uiState = HistoryUiState.Ready(
            videos = listOf(
                watched("a", "Camping", positionMs = 768_000),
                watched("b", "Arsip", finished = true, type = SourceType.Mp4),
            ),
            paused = false,
        )
        show()
        rule.onNodeWithText("Lanjut dari 12:48", substring = true).assertExists()
        rule.onNodeWithText("Selesai", substring = true).assertExists()
        rule.onNodeWithText("Camping").performClick()
        rule.onNodeWithContentDescription("Hapus Arsip dari riwayat").performClick()
        assertEquals(listOf("play a", "delete b"), calls)
    }

    @Test
    fun clearingAsksFirst() {
        uiState = HistoryUiState.Ready(listOf(watched("a", "Camping")), paused = false)
        show()
        rule.onNodeWithContentDescription("Hapus semua riwayat").performClick()
        rule.onNodeWithText("Batal").performClick()
        assertEquals(emptyList<String>(), calls)
        rule.onNodeWithContentDescription("Hapus semua riwayat").performClick()
        rule.onNodeWithText("Hapus").performClick()
        assertEquals(listOf("clear"), calls)
    }

    @Test
    fun emptyAndFailedStates() {
        uiState = HistoryUiState.Ready(emptyList(), paused = true)
        show()
        rule.onNodeWithText("Riwayat kosong").assertExists()
        rule.onNodeWithText("Jeda riwayat").assertIsOn().performClick()
        rule.onNodeWithContentDescription("Hapus semua riwayat").assertDoesNotExist()
        uiState = HistoryUiState.Failed
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(listOf("pause false", "retry"), calls)
    }

    private fun watched(
        id: String,
        title: String,
        positionMs: Long = 0,
        finished: Boolean = false,
        type: SourceType = SourceType.Local,
    ) = WatchedVideo(id, title, "content://files/$id", type, emptyMap(), positionMs, 1_920_000, finished, 0)

    private fun show() = rule.setContent {
        MatineeTheme {
            HistoryScreen(
                uiState = uiState,
                actions = HistoryActions(
                    onPlay = { calls += "play ${it.id}" },
                    onDelete = { calls += "delete ${it.id}" },
                    onClear = { calls += "clear" },
                    onPause = { calls += "pause $it" },
                    onRetry = { calls += "retry" },
                ),
            )
        }
    }
}
