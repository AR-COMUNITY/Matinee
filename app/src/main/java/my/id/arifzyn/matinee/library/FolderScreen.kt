package my.id.arifzyn.matinee.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.LoadingState
import my.id.arifzyn.matinee.core.components.SubScreenHeader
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
        val filled = content is LibraryContent.Ready && content.videos.isNotEmpty()
        SubScreenHeader(title = if (filled) folderName(uiState.name) else "", onBack = onBack)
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
