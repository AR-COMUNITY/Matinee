package my.id.arifzyn.matinee.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.app.AppInfo
import my.id.arifzyn.matinee.core.playback.PlayerPreferences
import my.id.arifzyn.matinee.core.playback.PlayerSettings

data class SettingsUiState(
    val versionName: String,
    /** Null until the stored settings were read, so switches do not flip on screen. */
    val player: PlayerSettings? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    appInfo: AppInfo,
    private val preferences: PlayerPreferences,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = preferences.settings
        .map { SettingsUiState(appInfo.versionName, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(appInfo.versionName))

    fun setAutoPictureInPicture(on: Boolean) = change { setAutoPictureInPicture(on) }

    fun setBackgroundAudio(on: Boolean) = change { setBackgroundAudio(on) }

    fun setNotificationsAsked() = change { setNotificationsAsked() }

    fun setSubtitleSize(percent: Int) = change { setSubtitleSize(percent) }

    fun setSubtitlePosition(percent: Int) = change { setSubtitlePosition(percent) }

    private fun change(block: suspend PlayerPreferences.() -> Unit) {
        viewModelScope.launch { preferences.block() }
    }
}
