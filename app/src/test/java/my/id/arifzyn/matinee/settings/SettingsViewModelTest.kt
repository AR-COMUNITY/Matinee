package my.id.arifzyn.matinee.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.core.app.AppInfo
import my.id.arifzyn.matinee.core.app.DataStoreModule
import my.id.arifzyn.matinee.core.playback.PlayerPreferences
import my.id.arifzyn.matinee.core.playback.PlayerSettings

@RunWith(RobolectricTestRunner::class)
class SettingsViewModelTest {

    private val preferences = PlayerPreferences(
        DataStoreModule.providePreferences(ApplicationProvider.getApplicationContext<Context>()),
    )

    @Test
    fun exposesInstalledVersion() {
        val viewModel = SettingsViewModel(AppInfo(versionName = "9.8.7"), preferences)

        assertEquals("9.8.7", viewModel.uiState.value.versionName)
    }

    @Test
    fun remembersSettingsWithinTheirLimits() = runBlocking {
        assertEquals(PlayerSettings(), preferences.settings.first())
        preferences.setBackgroundAudio(true)
        preferences.setAutoPictureInPicture(false)
        preferences.setSubtitleSize(500)
        preferences.setSubtitlePosition(-4)

        assertEquals(
            PlayerSettings(
                autoPictureInPicture = false,
                backgroundAudio = true,
                subtitleSize = 200,
                subtitlePosition = 0,
            ),
            preferences.settings.first(),
        )
    }
}
