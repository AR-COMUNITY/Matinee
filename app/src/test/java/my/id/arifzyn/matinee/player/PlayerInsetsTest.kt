package my.id.arifzyn.matinee.player

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import my.id.arifzyn.matinee.core.playback.PlaybackState
import my.id.arifzyn.matinee.core.playback.PlaybackStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A wide phone on its side, with the camera 40 dp into the screen. One dp is one pixel here. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w973dp-h436dp-land-mdpi")
class PlayerInsetsTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun controlsStayEvenWithACameraOnOneSide() {
        show(cameraLeft = 40)
        val width = 973.dp
        val back = bounds("Kembali")
        val settings = bounds("Pengaturan putar")
        assertNear(56.dp, back.left)
        assertNear(back.left, width - settings.right)
        assertNear(back.left, bounds("Kecerahan").left)
        assertNear(settings.right, bounds("Volume").right)
        assertNear(width / 2, bounds("Putar").run { (left + right) / 2 })
    }

    @Test
    fun thePanelIgnoresACameraOnTheOtherSide() {
        show(cameraLeft = 40)
        openPanel()
        assertNear((973 - 360 + 20).dp, rule.onNodeWithText("Pengaturan putar").getBoundsInRoot().left)
        assertNear((973 - 8).dp, bounds("Tutup", last = true).right)
    }

    @Test
    fun thePanelMakesRoomForACameraOnItsOwnSide() {
        show(cameraRight = 40)
        openPanel()
        assertNear((973 - 400 + 20).dp, rule.onNodeWithText("Pengaturan putar").getBoundsInRoot().left)
        assertNear((973 - 48).dp, bounds("Tutup", last = true).right)
    }

    private fun openPanel() {
        rule.onNodeWithContentDescription("Pengaturan putar").performClick()
        rule.waitForIdle()
    }

    private fun bounds(description: String, last: Boolean = false) =
        rule.onAllNodes(hasContentDescription(description)).let {
            it[if (last) it.fetchSemanticsNodes().lastIndex else 0].getBoundsInRoot()
        }

    private fun assertNear(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 1f)

    private fun show(cameraLeft: Int = 0, cameraRight: Int = 0) {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cameraLeft, 0, cameraRight, 0))
            .build()
        rule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                PlayerScreen(
                    uiState = PlayerUiState(
                        title = "Camping",
                        playback = PlaybackState(
                            status = PlaybackStatus.Ready,
                            positionMs = 60_000,
                            durationMs = 900_000,
                            isSeekable = true,
                        ),
                    ),
                    actions = PlayerActions(),
                    levels = object : PlayerLevels {
                        override val brightness = 0.1f
                        override val volume = 0.4f
                        override fun changeBrightness(value: Float) = Unit
                        override fun changeVolume(value: Float) = Unit
                        override fun refresh() = Unit
                    },
                    video = {},
                )
            }
        }
    }
}
