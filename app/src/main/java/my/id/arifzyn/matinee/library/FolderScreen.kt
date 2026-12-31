package my.id.arifzyn.matinee.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.LoadingState
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Composable
fun FolderRoute(onBack: () -> Unit, viewModel: FolderViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FolderScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::retry,
        videoActions = rememberVideoActions(),
    )
}

@Composable
fun FolderScreen(
    uiState: FolderUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    videoActions: VideoActions,
    modifier: Modifier = Modifier,
) {
    val content = uiState.content
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = Dimens.ScreenPadding, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MatineeIconButton(
                icon = R.drawable.ic_chevron_left,
                description = stringResource(R.string.action_back),
                onClick = onBack,
            )
            if (content is LibraryContent.Ready && content.videos.isNotEmpty()) {
                Text(
                    text = folderName(uiState.name),
                    style = MatineeTheme.typography.sectionTitle,
                    color = MatineeTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
        }
        HorizontalDivider(color = MatineeTheme.colors.divider)
        when (content) {
            LibraryContent.Loading -> LoadingState(stringResource(R.string.library_loading))
            LibraryContent.Failed -> LibraryError(onRetry)
            is LibraryContent.Ready -> if (content.videos.isEmpty()) {
                EmptyState(
                    icon = R.drawable.ic_square_play,
                    title = stringResource(R.string.library_empty_title),
                    message = stringResource(R.string.library_empty_message),
                )
            } else {
                val state = rememberLazyListState()
                ScrollToTopOnSort(content.sort, state)
                VideoList(content.videos, videoActions, state = state)
            }
        }
    }
}
