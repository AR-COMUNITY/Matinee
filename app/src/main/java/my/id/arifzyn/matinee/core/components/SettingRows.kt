package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Composable
fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MatineeTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = MatineeTheme.typography.rowTitle, color = colors.textPrimary)
            Text(text = description, style = MatineeTheme.typography.metadata, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            // The whole row is the control.
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.textPrimary,
                checkedBorderColor = colors.textPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.textSecondary,
            ),
        )
    }
}

/** Opens another screen. */
@Composable
fun LinkRow(title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = MatineeTheme.typography.rowTitle, color = MatineeTheme.colors.textPrimary)
            Text(
                text = description,
                style = MatineeTheme.typography.metadata,
                color = MatineeTheme.colors.textSecondary,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MatineeTheme.colors.textSecondary,
        )
    }
}

/** A percentage with a button on each side. [range] also sets the step. */
@Composable
fun PercentRow(
    title: String,
    value: Int,
    range: IntProgression,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = Dimens.ScreenPadding, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        MatineeIconButton(
            icon = R.drawable.ic_minus,
            description = stringResource(R.string.setting_less, title),
            enabled = value > range.first,
            onClick = { onChange(value - range.step) },
        )
        Text(
            text = stringResource(R.string.setting_percent, value),
            style = MatineeTheme.typography.time,
            color = MatineeTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 48.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        MatineeIconButton(
            icon = R.drawable.ic_plus,
            description = stringResource(R.string.setting_more, title),
            enabled = value < range.last,
            onClick = { onChange(value + range.step) },
        )
    }
}
