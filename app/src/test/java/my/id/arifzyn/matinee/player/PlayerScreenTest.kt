package my.id.arifzyn.matinee.player

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import my.id.arifzyn.matinee.core.playback.AudioOption
import my.id.arifzyn.matinee.core.playback.PlaybackError
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import my.id.arifzyn.matinee.core.playback.QualityOption
import my.id.arifzyn.matinee.core.playback.RunningTimer
import my.id.arifzyn.matinee.core.playback.SubtitleOption
import my.id.arifzyn.matinee.core.playback.TrackOptions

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
    private val calls = mutableListOf<String>()
    private var tracks by mutableStateOf(TrackOptions())
    private var resumedFromMs by mutableStateOf<Long?>(null)
    private var subtitleOffsetMs by mutableStateOf(0L)
    private var sleepTimer by mutableStateOf<RunningTimer?>(null)
    private var small by mutableStateOf(false)
    private val levels = object : PlayerLevels {
        override var brightness by mutableFloatStateOf(0.5f)
        override var volume by mutableFloatStateOf(0.5f)
        override fun changeBrightness(value: Float) {
            brightness = value.coerceIn(0f, 1f)
        }
        override fun changeVolume(value: Float) {
            volume = value.coerceIn(0f, 1f)
        }
        override fun refresh() = Unit
    }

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

    @Test
    fun verticalDragsChangeBrightnessAndVolume() {
        showPaused()
        rule.onRoot().performTouchInput { swipe(Offset(width * 0.25f, height * 0.7f), Offset(width * 0.25f, height * 0.4f)) }
        assertTrue("Brighter", levels.brightness > 0.7f)
        assertEquals(0.5f, levels.volume)

        rule.onRoot().performTouchInput { swipe(Offset(width * 0.75f, height * 0.4f), Offset(width * 0.75f, height * 0.7f)) }
        assertTrue("Quieter", levels.volume < 0.3f)
    }

    @Test
    fun horizontalDragSeeksWhenTheFingerLifts() {
        showPaused()
        rule.onRoot().performTouchInput {
            down(Offset(width * 0.3f, height * 0.3f))
            repeat(10) { moveBy(Offset(width * 0.05f, 0f)) }
        }
        rule.waitForIdle()
        assertEquals("Nothing moves yet", emptyList<String>(), calls)
        rule.onNodeWithText("+", substring = true).assertExists()
        rule.onRoot().performTouchInput { up() }
        rule.waitForIdle()

        val target = calls.single().removePrefix("seek ").toLong()
        // Half the width is about a minute.
        assertTrue("$target", target in 815_000..829_000)
    }

    @Test
    fun aDragTheSystemTakesOverDoesNotSeek() {
        showPaused()
        rule.onRoot().performTouchInput {
            down(Offset(width * 0.3f, height * 0.3f))
            repeat(5) { moveBy(Offset(width * 0.05f, 0f)) }
            cancel()
        }
        rule.waitForIdle()
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun screenEdgesBelongToTheSystem() {
        showPaused()
        rule.onRoot().performTouchInput { swipe(Offset(4f, height * 0.3f), Offset(width * 0.5f, height * 0.3f)) }
        rule.onRoot().performTouchInput { swipe(Offset(width * 0.7f, 4f), Offset(width * 0.7f, height * 0.6f)) }
        assertEquals(emptyList<String>(), calls)
        assertEquals(0.5f, levels.volume)
    }

    @Test
    fun doubleTapSkips() {
        showPaused()
        rule.onRoot().performTouchInput { doubleClick(Offset(width * 0.1f, height * 0.3f)) }
        rule.onRoot().performTouchInput { doubleClick(Offset(width * 0.9f, height * 0.3f)) }
        assertEquals(listOf("back", "forward"), calls)
    }

    @Test
    fun holdingPlaysFasterUntilTheFingerLifts() {
        playback = playback.copy(speed = 1.25f)
        show()
        rule.onRoot().performTouchInput { down(Offset(width * 0.75f, height * 0.3f)) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(listOf("speed 2.0"), calls)
        rule.onNodeWithText("2x").assertIsDisplayed()
        // The player reports the new speed, which must not become the one to go back to.
        playback = playback.copy(speed = 2f)
        rule.onRoot().performTouchInput { repeat(5) { moveBy(Offset(0f, -height * 0.1f)) } }
        rule.mainClock.advanceTimeBy(500)
        assertEquals("Moving does nothing else", 0.5f, levels.volume)
        rule.onRoot().performTouchInput { up() }
        rule.mainClock.advanceTimeBy(500)
        assertEquals(listOf("speed 2.0", "speed 1.25"), calls)
        rule.onNodeWithText("2x").assertDoesNotExist()
    }

    @Test
    fun theSpeedReturnsWhenAHoldIsInterrupted() {
        show()
        rule.onRoot().performTouchInput { down(Offset(width * 0.5f, height * 0.3f)) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onRoot().performTouchInput { cancel() }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(listOf("speed 2.0", "speed 1.0"), calls)

        rule.onRoot().performTouchInput { down(Offset(width * 0.5f, height * 0.3f)) }
        rule.mainClock.advanceTimeBy(1_000)
        playback = PlaybackState(status = PlaybackStatus.Error, error = PlaybackError.NoConnection)
        rule.mainClock.advanceTimeBy(500)
        assertEquals(listOf("speed 2.0", "speed 1.0", "speed 2.0", "speed 1.0"), calls)
    }

    @Test
    fun holdingChangesNothingOnLiveStreams() {
        playback = playback.copy(isLive = true)
        show()
        rule.onRoot().performTouchInput { down(Offset(width * 0.5f, height * 0.3f)) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onRoot().performTouchInput { up() }
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun subtitlesMoveInSteps() {
        showPaused()
        rule.onNodeWithContentDescription("Pengaturan putar").performClick()
        rule.onNodeWithText("Waktu subtitle").assertDoesNotExist()
        tracks = TrackOptions(subtitles = listOf(SubtitleOption("s", null, "id", "VTT")), selectedSubtitle = "s")
        rule.onNodeWithText("Sesuai aslinya").assertExists()
        rule.onNodeWithContentDescription("Perlambat subtitle 0,1 detik").performScrollTo().performClick()
        subtitleOffsetMs = -29_500
        rule.onNodeWithText("29,5 detik lebih cepat").assertExists()
        rule.onNodeWithContentDescription("Percepat subtitle 1 detik").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Percepat subtitle 0,1 detik").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Kembalikan waktu subtitle").performScrollTo().performClick()
        assertEquals(listOf("offset 100", "offset -29600", "offset 0"), calls)
    }

    @Test
    fun timerShowsWhatIsLeft() {
        showPaused()
        rule.onNodeWithContentDescription("Pengaturan putar").performClick()
        rule.onNodeWithText("Timer").performClick()
        rule.onNodeWithText("Mati").assertIsSelected()
        rule.onNodeWithText("30 menit").performScrollTo().performClick()
        // The clock of the countdown never stops, so the test moves it by hand.
        rule.mainClock.autoAdvance = false
        sleepTimer = RunningTimer(30, SystemClock.elapsedRealtime() + 13 * 60_000L + 5_000)
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("sisa 14 menit").assertExists()
        rule.onNodeWithText("Mati").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("timer 30", "timer null"), calls)
    }

    @Test
    fun aTapActsAtOnce() {
        show()
        rule.mainClock.advanceTimeBy(4_000)
        rule.onNodeWithContentDescription("Jeda").assertDoesNotExist()
        rule.onRoot().performTouchInput { click(Offset(width * 0.2f, height * 0.3f)) }
        // Less than the time in which a second tap could follow.
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithContentDescription("Jeda").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onRoot().performTouchInput { click(Offset(width * 0.2f, height * 0.3f)) }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithContentDescription("Jeda").assertDoesNotExist()
    }

    @Test
    fun aDoubleTapNeverPressesAButtonThatJustAppeared() {
        playback = playback.copy(hasPrevious = true, hasNext = true)
        show()
        val previous = rule.onNodeWithContentDescription("Video sebelumnya").getBoundsInRoot()
        rule.mainClock.advanceTimeBy(4_000)
        val at = with(rule.density) {
            Offset((previous.left + previous.right).toPx() / 2, (previous.top + previous.bottom).toPx() / 2)
        }
        rule.onRoot().performTouchInput { click(at) }
        rule.mainClock.advanceTimeBy(100)
        rule.onRoot().performTouchInput { click(at) }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(listOf("back"), calls)
        // The controls were hidden before, and are again.
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription("Jeda").assertDoesNotExist()

        // Two slow taps are a tap and a press of the button.
        rule.onRoot().performTouchInput { click(at) }
        rule.mainClock.advanceTimeBy(600)
        rule.onRoot().performTouchInput { click(at) }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(listOf("back", "previous"), calls)
    }

    @Test
    fun aTapThatTurnsIntoADragIsNoDoubleTap() {
        showPaused()
        rule.onRoot().performTouchInput { click(Offset(width * 0.25f, height * 0.7f)) }
        rule.onRoot().performTouchInput { swipe(Offset(width * 0.25f, height * 0.7f), Offset(width * 0.25f, height * 0.4f)) }
        assertEquals(emptyList<String>(), calls)
        assertTrue("Brighter", levels.brightness > 0.7f)
    }

    @Test
    fun theSeekBarStaysWhereItWasReleased() {
        showPaused()
        rule.onNodeWithContentDescription("Posisi video").performTouchInput { click(center) }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Posisi video").performTouchInput { click(Offset(width * 0.9f, height / 2f)) }
        rule.mainClock.advanceTimeByFrame()
        // The player still reports the old position.
        rule.onNodeWithText("12:48").assertDoesNotExist()
    }

    @Test
    fun lockIgnoresGesturesUntilUnlocked() {
        showPaused()
        rule.onNodeWithText("Kunci layar").performClick()
        rule.onNodeWithContentDescription("Putar").assertDoesNotExist()
        rule.onRoot().performTouchInput { doubleClick(Offset(width * 0.9f, height * 0.3f)) }
        rule.onRoot().performTouchInput { swipe(Offset(width * 0.25f, height * 0.7f), Offset(width * 0.25f, height * 0.4f)) }
        assertEquals(emptyList<String>(), calls)
        assertEquals(0.5f, levels.brightness)

        rule.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.3f)) }
        rule.onNodeWithText("Buka kunci").performClick()
        rule.onNodeWithContentDescription("Putar").assertIsDisplayed()
    }

    @Test
    fun levelsWorkWithoutGestures() {
        showPaused()
        rule.onNodeWithContentDescription("Kecerahan").performSemanticsAction(SemanticsActions.SetProgress) { it(0.2f) }
        rule.onNodeWithContentDescription("Volume").performSemanticsAction(SemanticsActions.SetProgress) { it(0.9f) }
        assertEquals(0.2f, levels.brightness)
        assertEquals(0.9f, levels.volume)
    }

    @Test
    fun panelListsOnlyWhatExists() {
        tracks = TrackOptions(
            qualities = listOf(QualityOption("a", 1080, null), QualityOption("b", 360, null)),
            audio = listOf(AudioOption("x", null, "id", 2), AudioOption("y", null, "en", 6)),
            selectedAudio = "x",
        )
        showPaused()
        rule.onNodeWithContentDescription("Pengaturan putar").performClick()
        rule.onNodeWithText("Otomatis").assertIsSelected()
        rule.onNodeWithText("360p").performClick()
        rule.onNodeWithText("Audio").performClick()
        rule.onNodeWithText("Indonesia").assertIsSelected()
        rule.onNodeWithText("5.1").assertExists()
        rule.onNodeWithText("Inggris").performClick()
        assertEquals(listOf("quality b", "audio y"), calls)

        tracks = TrackOptions(qualities = listOf(QualityOption("a", 1080, null)))
        rule.onNodeWithText("Kualitas").assertDoesNotExist()
        rule.onNodeWithText("Mati").assertIsSelected()
        rule.onNodeWithText("Pilih file dari HP").assertExists()

        rule.onNodeWithContentDescription("Tutup").performClick()
        rule.onNodeWithContentDescription("Putar").assertIsDisplayed()
    }

    @Test
    fun resumeNoticeOffersTheStartAndGoesAway() {
        resumedFromMs = 768_000
        showPaused()
        rule.onNodeWithText("Lanjut dari 12:48").assertIsDisplayed()
        rule.onNodeWithText("Mulai dari awal").performClick()
        assertEquals(listOf("start over"), calls)
        rule.mainClock.advanceTimeBy(7_000)
        assertEquals(listOf("start over", "notice shown"), calls)
    }

    @Test
    fun speedMenu() {
        showPaused()
        rule.onNodeWithContentDescription("Kecepatan 1x").performClick()
        rule.onNodeWithText("1,25x").performClick()
        assertEquals(listOf("speed 1.25"), calls)
    }

    @Test
    fun smallWindowHasNoControls() {
        small = true
        showPaused()
        rule.onNodeWithContentDescription("Putar").assertDoesNotExist()
        rule.onNodeWithText("Camping").assertDoesNotExist()
    }

    private fun showPaused() {
        playback = playback.copy(isPlaying = false, playRequested = false)
        show()
    }

    private fun show() {
        rule.mainClock.autoAdvance = !playback.isPlaying && playback.status != PlaybackStatus.Loading
        rule.setContent {
            PlayerScreen(
                uiState = PlayerUiState(
                    title = "Camping",
                    playback = playback,
                    tracks = tracks,
                    resumedFromMs = resumedFromMs,
                    subtitleOffsetMs = subtitleOffsetMs,
                    sleepTimer = sleepTimer,
                ),
                actions = PlayerActions(
                    onRetry = { retries++ },
                    onSkipBack = { calls += "back" },
                    onPrevious = { calls += "previous" },
                    onSkipForward = { calls += "forward" },
                    onSeek = { calls += "seek $it" },
                    onStartOver = { calls += "start over" },
                    onResumeNoticeShown = { calls += "notice shown" },
                    onSpeed = { calls += "speed $it" },
                    onSelectQuality = { calls += "quality $it" },
                    onSelectAudio = { calls += "audio $it" },
                    onSubtitleOffset = { calls += "offset $it" },
                    onSleepTimer = { calls += "timer $it" },
                ),
                levels = levels,
                inPictureInPicture = small,
                video = {},
            )
        }
    }
}
