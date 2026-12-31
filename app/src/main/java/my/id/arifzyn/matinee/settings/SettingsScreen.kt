package my.id.arifzyn.matinee.settings

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.LinkRow
import my.id.arifzyn.matinee.core.components.PercentRow
import my.id.arifzyn.matinee.core.components.ScreenTitle
import my.id.arifzyn.matinee.core.components.SwitchRow
import my.id.arifzyn.matinee.core.playback.PlayerSettings
import my.id.arifzyn.matinee.core.playback.SubtitlePositions
import my.id.arifzyn.matinee.core.playback.SubtitleSizes
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

data class SettingsActions(
    val onAutoPictureInPicture: (Boolean) -> Unit = {},
    val onBackgroundAudio: (Boolean) -> Unit = {},
    val onSubtitleSize: (Int) -> Unit = {},
    val onSubtitlePosition: (Int) -> Unit = {},
    val onOpenHistory: () -> Unit = {},
)

@Composable
fun SettingsRoute(onOpenHistory: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Sound plays without the permission too. Only the notification can be missing.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    SettingsScreen(
        uiState = uiState,
        hasPictureInPicture = remember(context) {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        },
        actions = SettingsActions(
            onAutoPictureInPicture = viewModel::setAutoPictureInPicture,
            onBackgroundAudio = { on ->
                viewModel.setBackgroundAudio(on)
                if (on && uiState.player?.notificationsAsked == false && context.needsNotificationPermission()) {
                    viewModel.setNotificationsAsked()
                    notifications.launch(POST_NOTIFICATIONS)
                }
            },
            onSubtitleSize = viewModel::setSubtitleSize,
            onSubtitlePosition = viewModel::setSubtitlePosition,
            onOpenHistory = onOpenHistory,
        ),
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    hasPictureInPicture: Boolean = true,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    ) {
        ScreenTitle(text = stringResource(R.string.nav_settings))
        if (uiState.player != null) PlayerSection(uiState.player, hasPictureInPicture, actions)
        SectionTitle(stringResource(R.string.history_title))
        LinkRow(
            title = stringResource(R.string.settings_history),
            description = stringResource(R.string.settings_history_description),
            onClick = actions.onOpenHistory,
        )
        SectionTitle(stringResource(R.string.settings_about))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_app_version),
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textPrimary,
            )
            Text(
                text = uiState.versionName,
                style = MatineeTheme.typography.metadata,
                color = MatineeTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PlayerSection(settings: PlayerSettings, hasPictureInPicture: Boolean, actions: SettingsActions) {
    SectionTitle(stringResource(R.string.settings_player))
    if (hasPictureInPicture) {
        SwitchRow(
            title = stringResource(R.string.settings_pip),
            description = stringResource(R.string.settings_pip_description),
            checked = settings.autoPictureInPicture,
            onChange = actions.onAutoPictureInPicture,
        )
    }
    SwitchRow(
        title = stringResource(R.string.settings_background),
        description = stringResource(R.string.settings_background_description),
        checked = settings.backgroundAudio,
        onChange = actions.onBackgroundAudio,
    )
    SectionTitle(stringResource(R.string.settings_subtitle))
    PercentRow(
        title = stringResource(R.string.subtitle_size),
        value = settings.subtitleSize,
        range = SubtitleSizes,
        onChange = actions.onSubtitleSize,
    )
    PercentRow(
        title = stringResource(R.string.subtitle_position),
        value = settings.subtitlePosition,
        range = SubtitlePositions,
        onChange = actions.onSubtitlePosition,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MatineeTheme.typography.sectionTitle,
        color = MatineeTheme.colors.textPrimary,
        modifier = Modifier
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 20.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

private fun Context.needsNotificationPermission() =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
