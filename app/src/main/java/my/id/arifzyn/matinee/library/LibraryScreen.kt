package my.id.arifzyn.matinee.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.ErrorState
import my.id.arifzyn.matinee.core.components.LoadingState
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeTabRow
import my.id.arifzyn.matinee.core.components.MatineeTextField
import my.id.arifzyn.matinee.core.components.ScreenTitle
import my.id.arifzyn.matinee.core.components.SecondaryButton
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.library.data.MediaAccess
import my.id.arifzyn.matinee.library.data.SortOrder

data class LibraryActions(
    val onAskAccess: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSort: (SortOrder) -> Unit = {},
    val onOpenSearch: () -> Unit = {},
    val onCloseSearch: () -> Unit = {},
    val onOpenFolder: (String) -> Unit = {},
    val onResume: (WatchedVideo) -> Unit = {},
)

private const val TAB_RECENT = 0
private const val TAB_FOLDERS = 1

/** Below this height the picture would leave no room for the list. */
private val MinHeightForPicture = 560.dp

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    actions: LibraryActions,
    videoActions: VideoActions,
    modifier: Modifier = Modifier,
    query: TextFieldState = rememberTextFieldState(),
) {
    val content = uiState.content
    BackHandler(enabled = uiState.searching, onBack = actions.onCloseSearch)

    val hero = rememberHeroState()
    val resume = uiState.resume?.takeIf { !uiState.searching }
    val showPicture = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() >= MinHeightForPicture
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (resume == null) Modifier else Modifier.nestedScroll(hero)),
    ) {
        val header = @Composable { Header(sort = (content as? LibraryContent.Ready)?.sort, actions = actions) }
        when {
            uiState.searching -> SearchBar(query = query, onClose = actions.onCloseSearch)
            resume == null -> header()
            else -> CollapsingHero(resume, hero, showPicture, { actions.onResume(resume) }, header)
        }
        when (uiState.access.access) {
            null -> Unit
            MediaAccess.None -> AccessRequest(uiState.access.blocked, actions)
            MediaAccess.Full, MediaAccess.Partial -> {
                if (uiState.access.access == MediaAccess.Partial && !uiState.searching) {
                    PartialAccessNote(onChooseMore = actions.onAskAccess)
                }
                when (content) {
                    LibraryContent.Loading -> LoadingState(stringResource(R.string.library_loading))
                    LibraryContent.Failed -> LibraryError(actions.onRetry)
                    is LibraryContent.Ready ->
                        LibraryLists(content, uiState.searching, actions, videoActions)
                }
            }
        }
    }
}

@Composable
private fun LibraryLists(
    content: LibraryContent.Ready,
    searching: Boolean,
    actions: LibraryActions,
    videoActions: VideoActions,
) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_RECENT) }
    val videoState = rememberLazyListState()
    val folderState = rememberLazyListState()
    val favoriteState = rememberLazyListState()
    ScrollToTopOnSort(content.sort, videoState)
    ScrollToTopOnSort(content.sort, favoriteState)

    when {
        searching && content.videos.isEmpty() && content.query.isNotEmpty() -> EmptyState(
            icon = R.drawable.ic_search,
            title = stringResource(R.string.library_search_empty_title),
            message = stringResource(R.string.library_search_empty_message, content.query),
            modifier = Modifier.imePadding(),
        )
        searching -> VideoList(content.videos, videoActions, Modifier.imePadding())
        content.folders.isEmpty() -> EmptyState(
            icon = R.drawable.ic_square_play,
            title = stringResource(R.string.library_empty_title),
            message = stringResource(R.string.library_empty_message),
        )
        else -> Column {
            MatineeTabRow(
                tabs = listOf(
                    stringResource(R.string.library_tab_recent),
                    stringResource(R.string.library_tab_folders),
                    stringResource(R.string.library_tab_favorites),
                ),
                selectedIndex = tab,
                onSelect = { tab = it },
            )
            when {
                tab == TAB_RECENT -> VideoList(content.videos, videoActions, state = videoState)
                tab == TAB_FOLDERS ->
                    FolderList(content.folders, { actions.onOpenFolder(it.id) }, state = folderState)
                content.favorites.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_heart,
                    title = stringResource(R.string.favorites_empty_title),
                    message = stringResource(R.string.favorites_empty_message),
                )
                else -> VideoList(content.favorites, videoActions, state = favoriteState)
            }
        }
    }
}

/** Otherwise the list would follow the row that was on top before. */
@Composable
internal fun ScrollToTopOnSort(sort: SortOrder, state: LazyListState) {
    var shown by remember { mutableStateOf(sort) }
    LaunchedEffect(sort) {
        if (sort != shown) {
            shown = sort
            state.scrollToItem(0)
        }
    }
}

@Composable
private fun Header(sort: SortOrder?, actions: LibraryActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScreenTitle(text = stringResource(R.string.nav_video), modifier = Modifier.weight(1f))
        // Nothing to search or sort before the list is there.
        if (sort != null) {
            MatineeIconButton(
                icon = R.drawable.ic_search,
                description = stringResource(R.string.library_search),
                onClick = actions.onOpenSearch,
            )
            SortMenu(sort = sort, onSort = actions.onSort)
        }
    }
}

@Composable
private fun SearchBar(query: TextFieldState, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(start = 8.dp, end = Dimens.ScreenPadding, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MatineeIconButton(
            icon = R.drawable.ic_chevron_left,
            description = stringResource(R.string.library_search_close),
            onClick = onClose,
        )
        MatineeTextField(
            state = query,
            label = stringResource(R.string.library_search_placeholder),
            showLabel = false,
            placeholder = stringResource(R.string.library_search_placeholder),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
    }
}

@Composable
private fun AccessRequest(blocked: Boolean, actions: LibraryActions) {
    if (blocked) {
        EmptyState(
            icon = R.drawable.ic_lock,
            title = stringResource(R.string.library_access_blocked_title),
            message = stringResource(R.string.library_access_blocked_message),
            actionLabel = stringResource(R.string.library_access_blocked_action),
            onAction = actions.onOpenSettings,
        )
    } else {
        EmptyState(
            icon = R.drawable.ic_square_play,
            title = stringResource(R.string.library_access_title),
            message = stringResource(R.string.library_access_message),
            actionLabel = stringResource(R.string.library_access_action),
            onAction = actions.onAskAccess,
        )
    }
}

@Composable
private fun PartialAccessNote(onChooseMore: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding).padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.library_access_partial),
            style = MatineeTheme.typography.metadata,
            color = MatineeTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(text = stringResource(R.string.library_access_partial_action), onClick = onChooseMore)
    }
}

@Composable
internal fun LibraryError(onRetry: () -> Unit) {
    ErrorState(
        title = stringResource(R.string.library_error_title),
        message = stringResource(R.string.library_error_message),
        onRetry = onRetry,
    )
}
