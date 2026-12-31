package my.id.arifzyn.matinee.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeMenu
import my.id.arifzyn.matinee.core.components.MatineeMenuItem
import my.id.arifzyn.matinee.core.format.formatSize
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.core.thumbnail.ThumbnailRow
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
            ThumbnailRow(
                thumbnail = remember(folder.cover.id, folder.cover.sizeBytes) { folder.cover.thumbnail() },
                title = folderName(folder.name),
                meta = pluralStringResource(R.plurals.library_folder_count, folder.videoCount, folder.videoCount),
                onClick = { onOpen(folder) },
            )
        }
    }
}

@Composable
private fun VideoRow(video: Video, actions: VideoActions, onPlay: () -> Unit) {
    val title = video.title.ifBlank { stringResource(R.string.library_untitled) }
    ThumbnailRow(
        thumbnail = remember(video.id, video.sizeBytes) { video.thumbnail() },
        title = title,
        meta = stringResource(
            R.string.library_video_meta,
            folderName(video.folderName),
            formatSize(video.sizeBytes),
        ),
        onClick = onPlay,
        badge = video.durationMs?.let(::formatTime),
        trailing = { VideoMenu(title = title, video = video, actions = actions, onPlay = onPlay) },
    )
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
            val favorite = video.id in actions.favorites
            item(if (favorite) R.string.video_favorite_remove else R.string.video_favorite_add) {
                actions.onFavorite(video, !favorite)
            }
            item(R.string.video_share) { actions.onShare(video) }
            item(R.string.video_details) { actions.onDetails(video) }
            item(R.string.video_delete) { actions.onDelete(video) }
        }
    }
}

@Composable
internal fun folderName(name: String): String =
    name.ifBlank { stringResource(R.string.library_root_folder) }
