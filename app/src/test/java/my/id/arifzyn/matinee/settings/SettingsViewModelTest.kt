package my.id.arifzyn.matinee.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import my.id.arifzyn.matinee.core.app.AppInfo

class SettingsViewModelTest {

    @Test
    fun exposesInstalledVersion() {
        val viewModel = SettingsViewModel(AppInfo(versionName = "9.8.7"))

        assertEquals("9.8.7", viewModel.uiState.value.versionName)
    }
}
