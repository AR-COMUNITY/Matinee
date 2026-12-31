package my.id.arifzyn.matinee.library

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import my.id.arifzyn.matinee.library.data.LibraryPreferences
import my.id.arifzyn.matinee.library.data.VideoRepository
import my.id.arifzyn.matinee.library.data.VideosResult
import my.id.arifzyn.matinee.library.data.sortedBy

private const val ARG_FOLDER = "folderId"
internal const val FOLDER_ROUTE = "folder/{$ARG_FOLDER}"

internal fun folderRoute(id: String) = "folder/${Uri.encode(id)}"

data class FolderUiState(
    val name: String = "",
    val content: LibraryContent = LibraryContent.Loading,
)

@HiltViewModel
class FolderViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: VideoRepository,
    preferences: LibraryPreferences,
) : ViewModel() {

    private val folderId: String? = savedState[ARG_FOLDER]

    val uiState: StateFlow<FolderUiState> =
        combine(repository.videos, preferences.sortOrder) { result, sort ->
            when (result) {
                VideosResult.Loading -> FolderUiState()
                VideosResult.Failed -> FolderUiState(content = LibraryContent.Failed)
                is VideosResult.Loaded -> {
                    val videos = result.videos.filter { it.folderId == folderId }
                    FolderUiState(
                        name = videos.firstOrNull()?.folderName.orEmpty(),
                        content = LibraryContent.Ready(videos.sortedBy(sort), emptyList(), sort),
                    )
                }
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FolderUiState())

    fun retry() = repository.refresh()
}
