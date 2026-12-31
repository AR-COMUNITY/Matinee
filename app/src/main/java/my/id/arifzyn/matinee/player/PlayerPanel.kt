package my.id.arifzyn.matinee.player

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeTabRow
import my.id.arifzyn.matinee.core.components.OptionRow
import my.id.arifzyn.matinee.core.components.PercentRow
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.components.name
import my.id.arifzyn.matinee.core.components.note
import my.id.arifzyn.matinee.core.playback.SubtitlePositions
import my.id.arifzyn.matinee.core.playback.SubtitleSizes
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

private enum class PanelTab(@param:StringRes val label: Int) {
    Quality(R.string.panel_quality),
    Audio(R.string.panel_audio),
    Subtitle(R.string.panel_subtitle),
    Timer(R.string.panel_timer),
}

/** Only shows a tab when there is something to choose. Subtitles can always come from a file. */
private fun TrackOptions.tabs() = listOfNotNull(
    PanelTab.Quality.takeIf { qualities.size > 1 },
    PanelTab.Audio.takeIf { audio.isNotEmpty() },
    PanelTab.Subtitle,
    PanelTab.Timer,
)

@Composable
internal fun PlayerPanel(
    uiState: PlayerUiState,
    actions: PlayerActions,
    onClose: () -> Unit,
    insets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    val tabs = uiState.tracks.tabs()
    var chosen by rememberSaveable { mutableStateOf(tabs.first()) }
    val tab = chosen.takeIf { it in tabs } ?: tabs.first()
    val title = stringResource(R.string.player_settings)

    Column(
        modifier = modifier
            .background(MatineeTheme.colors.surface)
            .windowInsetsPadding(insets)
            .semantics { paneTitle = title },
    ) {
        Row(
            modifier = Modifier.padding(start = Dimens.ScreenPadding, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MatineeTheme.typography.sectionTitle,
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            MatineeIconButton(
                icon = R.drawable.ic_x,
                description = stringResource(R.string.action_close),
                onClick = onClose,
            )
        }
        MatineeTabRow(
            tabs = tabs.map { stringResource(it.label) },
            selectedIndex = tabs.indexOf(tab),
            onSelect = { chosen = tabs[it] },
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            when (tab) {
                PanelTab.Quality -> QualityList(uiState.tracks, actions.onSelectQuality)
                PanelTab.Audio -> AudioList(uiState.tracks, actions.onSelectAudio)
                PanelTab.Subtitle -> SubtitleList(uiState, actions)
                PanelTab.Timer -> SleepTimerList(uiState.sleepTimer, actions.onSleepTimer)
            }
        }
    }
}

@Composable
private fun QualityList(tracks: TrackOptions, onSelect: (String?) -> Unit) {
    Column(Modifier.selectableGroup()) {
        OptionRow(
            name = stringResource(R.string.quality_auto),
            note = stringResource(R.string.quality_auto_note),
            selected = tracks.selectedQuality == null,
            onClick = { onSelect(null) },
        )
        tracks.qualities.forEachIndexed { index, quality ->
            OptionRow(
                name = quality.name(),
                note = if (index == tracks.qualities.lastIndex) stringResource(R.string.quality_low_note) else "",
                selected = tracks.selectedQuality == quality.id,
                onClick = { onSelect(quality.id) },
            )
        }
    }
}

@Composable
private fun AudioList(tracks: TrackOptions, onSelect: (String) -> Unit) {
    Column(Modifier.selectableGroup()) {
        tracks.audio.forEachIndexed { index, audio ->
            OptionRow(
                name = audio.name(index + 1),
                note = audio.note(),
                selected = tracks.selectedAudio == audio.id,
                onClick = { onSelect(audio.id) },
            )
        }
    }
}

@Composable
private fun SubtitleList(uiState: PlayerUiState, actions: PlayerActions) {
    val tracks = uiState.tracks
    val file = uiState.subtitleFile
    val fromVideo = tracks.selectedSubtitle.takeIf { file?.active != true }
    Column(Modifier.selectableGroup()) {
        OptionRow(
            name = stringResource(R.string.subtitle_off),
            selected = file?.active != true && fromVideo == null,
            onClick = { actions.onSelectSubtitle(null) },
        )
        tracks.subtitles.forEachIndexed { index, subtitle ->
            OptionRow(
                name = subtitle.name(index + 1),
                note = subtitle.note(),
                selected = fromVideo == subtitle.id,
                onClick = { actions.onSelectSubtitle(subtitle.id) },
            )
        }
        if (file != null) {
            OptionRow(
                name = file.file.name.ifBlank { stringResource(R.string.subtitle_file) },
                selected = file.active,
                onClick = actions.onUseSubtitleFile,
            )
        }
    }
    SecondaryButton(
        text = stringResource(R.string.subtitle_pick),
        onClick = actions.onPickSubtitle,
        // The panel already has the color of a secondary button.
        containerColor = MatineeTheme.colors.divider,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
    )
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MatineeTheme.colors.divider)
    // Only helps while there are subtitles to compare with the sound.
    if (file?.active == true || fromVideo != null) {
        SubtitleTimingRow(uiState.subtitleOffsetMs, actions.onSubtitleOffset)
    }
    PercentRow(
        title = stringResource(R.string.subtitle_size),
        value = uiState.settings.subtitleSize,
        range = SubtitleSizes,
        onChange = actions.onSubtitleSize,
    )
    PercentRow(
        title = stringResource(R.string.subtitle_position),
        value = uiState.settings.subtitlePosition,
        range = SubtitlePositions,
        onChange = actions.onSubtitlePosition,
    )
}
