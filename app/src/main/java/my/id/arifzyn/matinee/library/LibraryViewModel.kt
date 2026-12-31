package my.id.arifzyn.matinee.library

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.library.data.LibraryPreferences
import my.id.arifzyn.matinee.library.data.MediaAccess
import my.id.arifzyn.matinee.library.data.MediaAccessChecker
import my.id.arifzyn.matinee.library.data.SortOrder
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.VideoFolder
import my.id.arifzyn.matinee.library.data.VideoRepository
import my.id.arifzyn.matinee.library.data.VideosResult
import my.id.arifzyn.matinee.library.data.groupedByFolder
import my.id.arifzyn.matinee.library.data.matching
import my.id.arifzyn.matinee.library.data.sortedBy

data class AccessState(
    /** Null until it was checked for the first time. */
    val access: MediaAccess? = null,
    /** Android no longer shows its dialog, so only the system settings can help. */
    val blocked: Boolean = false,
)

sealed interface LibraryContent {
    data object Loading : LibraryContent
    data object Failed : LibraryContent
    data class Ready(
        val videos: List<Video>,
        val folders: List<VideoFolder>,
        val sort: SortOrder,
        /** The search these videos match. Blank when not searching. */
        val query: String = "",
    ) : LibraryContent
}

data class LibraryUiState(
    val access: AccessState = AccessState(),
    val content: LibraryContent = LibraryContent.Loading,
    val searching: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val preferences: LibraryPreferences,
    private val accessChecker: MediaAccessChecker,
) : ViewModel() {

    val query = TextFieldState()

    private val access = MutableStateFlow(AccessState())
    private val searching = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(access, content(), searching, ::LibraryUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_DELAY_MS), LibraryUiState())

    /** Call whenever the screen comes back, because access can change in the system settings. */
    fun checkAccess() {
        val now = accessChecker.current()
        val before = access.value.access
        access.update { AccessState(now, blocked = it.blocked && now == MediaAccess.None) }
        // The picked videos can change while the access itself stays partial.
        if (before != null && (now != before || now == MediaAccess.Partial)) repository.refresh()
    }

    /** [canAskAgain] is what Android reports as "should show rationale" after the answer. */
    fun onAccessAnswered(canAskAgain: Boolean) {
        checkAccess()
        if (access.value.access != MediaAccess.None) return
        viewModelScope.launch {
            if (canAskAgain) {
                preferences.setAccessRefused()
            } else if (preferences.wasAccessRefused()) {
                // Without an earlier refusal the dialog was only dismissed, and can be shown again.
                access.update { it.copy(blocked = true) }
            }
        }
    }

    fun retry() = repository.refresh()

    fun setSort(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun openSearch() {
        searching.value = true
    }

    fun closeSearch() {
        searching.value = false
        query.clearText()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun content(): Flow<LibraryContent> = access
        .map { it.access != null && it.access != MediaAccess.None }
        .distinctUntilChanged()
        .flatMapLatest { allowed ->
            if (allowed) {
                combine(repository.videos, preferences.sortOrder, searchText(), ::toContent)
            } else {
                flowOf(LibraryContent.Loading)
            }
        }
        .flowOn(Dispatchers.Default)

    @OptIn(FlowPreview::class)
    private fun searchText(): Flow<String> = snapshotFlow { query.text.trim().toString() }
        .debounce { if (it.isEmpty()) 0 else SEARCH_DELAY_MS }
        .distinctUntilChanged()

    private fun toContent(result: VideosResult, sort: SortOrder, query: String): LibraryContent =
        when (result) {
            VideosResult.Loading -> LibraryContent.Loading
            VideosResult.Failed -> LibraryContent.Failed
            is VideosResult.Loaded -> LibraryContent.Ready(
                videos = result.videos.matching(query).sortedBy(sort),
                folders = result.videos.groupedByFolder(),
                sort = sort,
                query = query,
            )
        }

    private companion object {
        const val STOP_DELAY_MS = 5_000L
        const val SEARCH_DELAY_MS = 250L
    }
}
