package my.id.arifzyn.matinee.online

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeTextField
import my.id.arifzyn.matinee.core.components.PrimaryButton
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.online.data.HeaderProblem
import my.id.arifzyn.matinee.online.data.UrlProblem

@Composable
internal fun LinkForm(
    uiState: FormUiState,
    form: LinkFormState,
    actions: OnlineActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiState.editing != null) EditingNote(uiState.editing.name, actions.onCancelEdit)
        UrlField(uiState, form, actions)
        if (uiState.choosingType) TypeChoice(uiState.type, actions.onChooseType)
        HeadersToggle(uiState.headersOpen, form.headerCount, actions.onToggleHeaders)
        if (uiState.headersOpen) HeaderFields(uiState.headerProblem, form, actions)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = stringResource(if (uiState.checking) R.string.online_checking else R.string.online_play),
                onClick = actions.onPlay,
                enabled = !uiState.checking,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.online_save),
                onClick = actions.onSave,
                enabled = !uiState.checking,
            )
        }
        SecondaryButton(
            text = stringResource(R.string.download_action),
            onClick = actions.onDownload,
            enabled = !uiState.checking,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EditingNote(name: String, onCancel: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.online_editing, name),
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(text = stringResource(R.string.action_cancel), onClick = onCancel)
    }
}

@Composable
private fun UrlField(uiState: FormUiState, form: LinkFormState, actions: OnlineActions) {
    MatineeTextField(
        state = form.url,
        label = stringResource(R.string.online_url),
        placeholder = stringResource(R.string.online_url_placeholder),
        errorText = uiState.urlProblem?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
        ),
        onKeyboardAction = { actions.onPlay() },
        trailing = {
            if (uiState.type != null) {
                Text(
                    text = stringResource(uiState.type.label()),
                    style = MatineeTheme.typography.metadata,
                    fontWeight = FontWeight.Bold,
                    color = MatineeTheme.colors.accent,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (form.url.text.isEmpty()) {
                MatineeIconButton(
                    icon = R.drawable.ic_clipboard_paste,
                    description = stringResource(R.string.online_paste),
                    onClick = actions.onPaste,
                )
            } else {
                MatineeIconButton(
                    icon = R.drawable.ic_x,
                    description = stringResource(R.string.online_clear),
                    onClick = actions.onClearUrl,
                    tint = MatineeTheme.colors.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun TypeChoice(chosen: SourceType?, onChoose: (SourceType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.online_choose_type),
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(SourceType.Hls, SourceType.Mp4).forEach { type ->
                SecondaryButton(
                    text = stringResource(type.label()),
                    onClick = { onChoose(type) },
                    modifier = Modifier.weight(1f).semantics { selected = type == chosen },
                )
            }
        }
    }
}

@Composable
private fun HeadersToggle(open: Boolean, count: Int, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .heightIn(min = Dimens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.online_headers),
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = when {
                open -> stringResource(R.string.action_close)
                count > 0 -> pluralStringResource(R.plurals.online_header_count, count, count)
                else -> stringResource(R.string.online_headers_open)
            },
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun HeaderFields(problem: HeaderProblem?, form: LinkFormState, actions: OnlineActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeaderInput(form.referer, stringResource(R.string.online_header_referer), KeyboardType.Uri)
        HeaderInput(form.userAgent, stringResource(R.string.online_header_user_agent))
        form.extraHeaders.forEach { field ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeaderInput(field.name, stringResource(R.string.online_header_name))
                    HeaderInput(field.value, stringResource(R.string.online_header_value))
                }
                MatineeIconButton(
                    icon = R.drawable.ic_x,
                    description = stringResource(R.string.online_header_remove),
                    onClick = { actions.onRemoveHeader(field) },
                    tint = MatineeTheme.colors.textSecondary,
                )
            }
        }
        if (problem != null) {
            Text(
                text = stringResource(problem.message()),
                style = MatineeTheme.typography.metadata,
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        SecondaryButton(
            text = stringResource(R.string.online_header_add),
            onClick = actions.onAddHeader,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HeaderInput(
    state: TextFieldState,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    MatineeTextField(
        state = state,
        label = label,
        showLabel = false,
        placeholder = label,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
            imeAction = ImeAction.Next,
        ),
    )
}

internal fun SourceType.label(): Int =
    if (this == SourceType.Hls) R.string.online_type_hls else R.string.online_type_mp4

private fun UrlProblem.message(): Int = when (this) {
    UrlProblem.Empty -> R.string.online_url_empty
    UrlProblem.HasSpaces -> R.string.online_url_spaces
    UrlProblem.NotHttp -> R.string.online_url_not_http
    UrlProblem.NoHost -> R.string.online_url_no_host
}

private fun HeaderProblem.message(): Int = when (this) {
    HeaderProblem.Incomplete -> R.string.online_header_incomplete
    HeaderProblem.InvalidName -> R.string.online_header_bad_name
    HeaderProblem.InvalidValue -> R.string.online_header_bad_value
    HeaderProblem.Duplicate -> R.string.online_header_duplicate
}
