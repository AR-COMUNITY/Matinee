package my.id.arifzyn.matinee.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w844dp-h390dp-land")
class PlayerScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private var playback by mutableStateOf(
        PlaybackState(
            status = PlaybackStatus.Ready,
            isPlaying = true,
            playRequested = true,
            positionMs = 768_000,
            durationMs = 1_920_000,
            isSeekable = true,
        ),
    )
    private var retries = 0

    @Test
    fun controlsHideWhilePlayingAndReturnOnTap() {
        show()
        rule.mainClock.advanceTimeBy(2_500)
        rule.onNodeWithContentDescription("Jeda").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithContentDescription("Jeda").assertDoesNotExist()

        rule.onRoot().performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Jeda").assertIsDisplayed()
    }

    @Test
    fun controlsStayWhilePaused() {
        playback = playback.copy(isPlaying = false, playRequested = false)
        show()
        rule.mainClock.advanceTimeBy(10_000)
        rule.onNodeWithContentDescription("Putar").assertIsDisplayed()
        rule.onNodeWithText("12:48").assertIsDisplayed()
        rule.onNodeWithText("32:00").assertIsDisplayed()
    }

    @Test
    fun loadingStillOffersPause() {
        playback = playback.copy(status = PlaybackStatus.Loading, isPlaying = false)
        show()
        rule.onNodeWithContentDescription("Jeda").assertIsDisplayed()
    }

    @Test
    fun usingAControlRestartsTheCountdown() {
        show()
        rule.mainClock.advanceTimeBy(2_500)
        rule.onNodeWithContentDescription("Maju 10 detik").performClick()
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithContentDescription("Jeda").assertIsDisplayed()
    }

    @Test
    fun liveStreamShowsLabelInsteadOfTotal() {
        playback = playback.copy(isPlaying = false, playRequested = false, isLive = true, durationMs = null)
        show()
        rule.onNodeWithText("Langsung").assertIsDisplayed()
        rule.onNodeWithContentDescription("Posisi video").assertDoesNotExist()
    }

    @Test
    fun fitModeCycles() {
        playback = playback.copy(isPlaying = false, playRequested = false)
        show()
        rule.onNodeWithText("Pas layar").performClick()
        rule.onNodeWithText("Potong").performClick()
        rule.onNodeWithText("Regangkan").performClick()
        rule.onNodeWithText("Pas layar").assertIsDisplayed()
    }

    @Test
    fun retryIsOfferedOnlyWhereItHelps() {
        playback = PlaybackState(status = PlaybackStatus.Error, error = PlaybackError.NoConnection)
        show()
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(1, retries)

        playback = playback.copy(error = PlaybackError.FileMissing)
        rule.onNodeWithText("File tidak ditemukan").assertIsDisplayed()
        rule.onNodeWithText("Coba lagi").assertDoesNotExist()
    }

    private fun show() {
        rule.mainClock.autoAdvance = !playback.isPlaying && playback.status != PlaybackStatus.Loading
        rule.setContent {
            PlayerScreen(
                uiState = PlayerUiState(title = "Camping", playback = playback),
                actions = PlayerActions(onRetry = { retries++ }),
                video = {},
            )
        }
    }
}
