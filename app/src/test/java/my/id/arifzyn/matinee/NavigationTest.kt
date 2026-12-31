package my.id.arifzyn.matinee

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnVideo() {
        tab(R.string.nav_video).assertIsSelected()
        rule.onNodeWithText(text(R.string.library_access_title)).assertIsDisplayed()
    }

    @Test
    fun everyTabOpensItsScreen() {
        tab(R.string.nav_online).performClick()
        rule.onNodeWithText(text(R.string.online_headers)).assertIsDisplayed()

        tab(R.string.nav_settings).performClick()
        // The switches appear once the stored settings were read, and move the version down.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText(text(R.string.settings_background)).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText(BuildConfig.VERSION_NAME, substring = true).performScrollTo().assertIsDisplayed()

        tab(R.string.nav_video).performClick()
        rule.onNodeWithText(text(R.string.library_access_title)).assertIsDisplayed()
    }

    @Test
    fun historyOpensFromSettings() {
        tab(R.string.nav_settings).performClick()
        // The switches appear once the stored settings were read, and move the other rows.
        waitForText(R.string.settings_background)
        rule.onNodeWithText(text(R.string.settings_history)).performScrollTo().performClick()
        tab(R.string.nav_settings).assertIsSelected()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText(text(R.string.history_empty_title)).fetchSemanticsNodes().isNotEmpty()
        }
        pressBack()
        rule.onNodeWithText(text(R.string.settings_history)).assertExists()
    }

    @Test
    fun downloadsOpenFromOnlineAndFromTheNotification() {
        tab(R.string.nav_online).performClick()
        rule.onNodeWithText(text(R.string.downloads_title)).performScrollTo().performClick()
        waitForText(R.string.downloads_empty_title)
        tab(R.string.nav_online).assertIsSelected()
        pressBack()
        tab(R.string.nav_video).performClick()

        rule.activityRule.scenario.onActivity { it.onNewIntent(MainActivity.downloadsIntent(it)) }
        waitForText(R.string.downloads_empty_title)
        tab(R.string.nav_online).assertIsSelected()
    }

    private fun waitForText(@StringRes id: Int) = rule.waitUntil(5_000) {
        rule.onAllNodesWithText(text(id)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun backReturnsToVideoAndThenBelongsToTheSystem() {
        tab(R.string.nav_online).performClick()
        tab(R.string.nav_settings).performClick()

        pressBack()
        tab(R.string.nav_video).assertIsSelected()

        // Nothing left to intercept back, so the system closes the app.
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun selectedTabSurvivesRecreation() {
        tab(R.string.nav_online).performClick()
        rule.waitForIdle()

        rule.activityRule.scenario.recreate()

        tab(R.string.nav_online).assertIsSelected()
    }

    private fun pressBack() {
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun text(@StringRes id: Int) = rule.activity.getString(id)

    private fun tab(@StringRes label: Int) = rule.onNode(
        hasText(text(label)) and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )
}
