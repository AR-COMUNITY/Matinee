package my.id.arifzyn.matinee.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeMenu
import my.id.arifzyn.matinee.core.components.MatineeMenuItem
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.VideoFolder
import my.id.arifzyn.matinee.library.data.thumbnail

@Composable
internal fun VideoList(
    videos: List<Video>,
    actions: VideoActions,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(items = videos, key = { it.id }, contentType = { "video" }) { video ->
            VideoRow(video = video, actions = actions, onPlay = { actions.onPlay(video, videos) })
        }
    }
}

@Composable
internal fun FolderList(
    folders: List<VideoFolder>,
    onOpen: (VideoFolder) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(items = folders, key = { it.id }, contentType = { "folder" }) { folder ->
            Row(
                modifier = Modifier.clickable { onOpen(folder) }.rowPadding(end = Dimens.ScreenPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Thumbnail(video = folder.cover, badge = null)
                RowText(
                    title = folderName(folder.name),
                    meta = pluralStringResource(
                        R.plurals.library_folder_count,
                        folder.videoCount,
                        folder.videoCount,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun VideoRow(video: Video, actions: VideoActions, onPlay: () -> Unit) {
    val title = video.title.ifBlank { stringResource(R.string.library_untitled) }
    Row(
        modifier = Modifier.clickable(onClick = onPlay).rowPadding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Thumbnail(video = video, badge = video.durationMs?.let(::formatTime))
        RowText(
            title = title,
            meta = stringResource(
                R.string.library_video_meta,
                folderName(video.folderName),
                formatSize(video.sizeBytes),
            ),
            modifier = Modifier.weight(1f),
        )
        VideoMenu(title = title, video = video, actions = actions, onPlay = onPlay)
    }
}

@Composable
private fun VideoMenu(title: String, video: Video, actions: VideoActions, onPlay: () -> Unit) {
    var open by remember { mutableStateOf(false) }

    @Composable
    fun item(text: Int, action: () -> Unit) = MatineeMenuItem(
        text = stringResource(text),
        onClick = {
            open = false
            action()
        },
    )
    Box {
        MatineeIconButton(
            icon = R.drawable.ic_ellipsis_vertical,
            description = stringResource(R.string.video_options, title),
            onClick = { open = true },
            tint = MatineeTheme.colors.textSecondary,
        )
        MatineeMenu(expanded = open, onDismiss = { open = false }) {
            item(R.string.video_play, onPlay)
            item(R.string.video_share) { actions.onShare(video) }
            item(R.string.video_details) { actions.onDetails(video) }
            item(R.string.video_delete) { actions.onDelete(video) }
        }
    }
}

@Composable
private fun RowText(title: String, meta: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MatineeTheme.typography.rowTitle,
            color = MatineeTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = meta,
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The icon stays visible while the picture loads, and when there is none. */
@Composable
private fun Thumbnail(video: Video, badge: String?) {
    Box(
        modifier = Modifier
            .size(width = 116.dp, height = 66.dp)
            .clip(MatineeTheme.shapes.thumbnail)
            .background(MatineeTheme.colors.surface),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_square_play),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(24.dp),
            tint = MatineeTheme.colors.textSecondary,
        )
        AsyncImage(
            model = remember(video.id, video.sizeBytes) { video.thumbnail() },
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        if (badge != null) {
            Text(
                text = badge,
                style = MatineeTheme.typography.badge,
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .background(MatineeTheme.colors.background, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
internal fun folderName(name: String): String =
    name.ifBlank { stringResource(R.string.library_root_folder) }

private fun Modifier.rowPadding(end: Dp) = this
    .heightIn(min = 86.dp)
    .padding(start = Dimens.ScreenPadding, end = end, top = 8.dp, bottom = 8.dp)
