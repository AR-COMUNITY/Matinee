package my.id.arifzyn.matinee.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeTextField
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.player.PlayerActivity

/** Plays any pasted URL, so the player can be tested before the Online screen exists. */
@Composable
internal fun DebugSettingsSection() {
    val context = LocalContext.current
    val url = rememberTextFieldState()
    var invalid by remember { mutableStateOf(false) }

    fun play(type: SourceType) {
        val uri = url.text.toString().trim().toUri()
        invalid = uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrEmpty()
        if (invalid) return
        val item = PlayableItem(
            id = uri.toString(),
            title = uri.lastPathSegment ?: uri.host.orEmpty(),
            uri = uri,
            sourceType = type,
        )
        context.startActivity(PlayerActivity.intent(context, item))
    }

    Column(
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.debug_title),
            style = MatineeTheme.typography.sectionTitle,
            color = MatineeTheme.colors.textPrimary,
        )
        MatineeTextField(
            state = url,
            label = stringResource(R.string.debug_url),
            placeholder = stringResource(R.string.debug_url_placeholder),
            errorText = if (invalid) stringResource(R.string.debug_url_invalid) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SecondaryButton(stringResource(R.string.debug_play_hls), { play(SourceType.Hls) }, Modifier.weight(1f))
            SecondaryButton(stringResource(R.string.debug_play_mp4), { play(SourceType.Mp4) }, Modifier.weight(1f))
        }
    }
}
