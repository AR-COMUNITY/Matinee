package my.id.arifzyn.matinee.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import my.id.arifzyn.matinee.core.app.AppInfo

data class SettingsUiState(val versionName: String)

@HiltViewModel
class SettingsViewModel @Inject constructor(appInfo: AppInfo) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState(versionName = appInfo.versionName))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
}
