package my.id.arifzyn.matinee.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.history.data.HistoryRepository
import my.id.arifzyn.matinee.history.data.WatchedVideo

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Failed : HistoryUiState
    data class Ready(val videos: List<WatchedVideo>, val paused: Boolean) : HistoryUiState
}

@HiltViewModel
class HistoryViewModel @Inject constructor(private val history: HistoryRepository) : ViewModel() {

    private val attempts = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState> = attempts
        .flatMapLatest { content() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun retry() = attempts.update { it + 1 }

    fun setPaused(paused: Boolean) {
        viewModelScope.launch { history.setPaused(paused) }
    }

    fun delete(video: WatchedVideo) {
        viewModelScope.launch { history.delete(video.id) }
    }

    fun clear() {
        viewModelScope.launch { history.clear() }
    }

    private fun content(): Flow<HistoryUiState> = flow<HistoryUiState> {
        emitAll(combine(history.videos, history.paused, HistoryUiState::Ready))
    }.catch { emit(HistoryUiState.Failed) }
}
