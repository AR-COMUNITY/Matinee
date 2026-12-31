package my.id.arifzyn.matinee.online

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeMenu
import my.id.arifzyn.matinee.core.components.MatineeMenuItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.UrlCheck
import my.id.arifzyn.matinee.online.data.checkUrl

@Composable
internal fun SavedLinkRow(link: SavedLink, actions: OnlineActions, modifier: Modifier = Modifier) {
    val address = remember(link.url) { (checkUrl(link.url) as? UrlCheck.Valid)?.url?.address.orEmpty() }
    Column(modifier) {
        Row(
            modifier = Modifier
                .clickable { actions.onPlayLink(link) }
                .heightIn(min = 74.dp)
                .padding(start = Dimens.ScreenPadding, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(link.type.label()),
                style = MatineeTheme.typography.metadata,
                fontWeight = FontWeight.Bold,
                color = if (link.type == SourceType.Hls) {
                    MatineeTheme.colors.textPrimary
                } else {
                    MatineeTheme.colors.textSecondary
                },
                modifier = Modifier.widthIn(min = 42.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = link.name,
                    style = MatineeTheme.typography.rowTitle,
                    color = MatineeTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = address,
                    style = MatineeTheme.typography.metadata,
                    color = MatineeTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LinkMenu(link, actions)
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = Dimens.ScreenPadding),
            color = MatineeTheme.colors.divider,
        )
    }
}

@Composable
private fun LinkMenu(link: SavedLink, actions: OnlineActions) {
    var open by remember { mutableStateOf(false) }

    @Composable
    fun item(text: Int, action: (SavedLink) -> Unit) = MatineeMenuItem(
        text = stringResource(text),
        onClick = {
            open = false
            action(link)
        },
    )
    Box {
        MatineeIconButton(
            icon = R.drawable.ic_ellipsis_vertical,
            description = stringResource(R.string.video_options, link.name),
            onClick = { open = true },
            tint = MatineeTheme.colors.textSecondary,
        )
        MatineeMenu(expanded = open, onDismiss = { open = false }) {
            item(R.string.video_play, actions.onPlayLink)
            item(R.string.download_action, actions.onDownloadLink)
            item(R.string.online_edit, actions.onEditLink)
            item(R.string.online_copy, actions.onCopyLink)
            item(R.string.video_delete, actions.onDeleteLink)
        }
    }
}
