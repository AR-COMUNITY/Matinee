package my.id.arifzyn.matinee.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.PlayerPreferences
import my.id.arifzyn.matinee.core.playback.TrackChoice
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.download.data.DownloadCache
import my.id.arifzyn.matinee.download.data.DownloadCheck
import my.id.arifzyn.matinee.download.data.DownloadPlan
import my.id.arifzyn.matinee.download.data.DownloadPreparer
import my.id.arifzyn.matinee.download.data.DownloadProblem
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.download.data.defaultChoice
import my.id.arifzyn.matinee.download.data.hasSpaceFor

sealed interface StartDownloadUiState {
    data object Closed : StartDownloadUiState
    data class Checking(val title: String) : StartDownloadUiState
    data class Refused(val problem: DownloadProblem) : StartDownloadUiState
    data class Choosing(
        val title: String,
        val options: TrackOptions,
        val choice: TrackChoice,
        /** Null when it cannot be calculated. */
        val sizeBytes: Long?,
        val sizeIsExact: Boolean,
        val freeBytes: Long,
        val hasSpace: Boolean,
        val waitsForWifi: Boolean,
    ) : StartDownloadUiState
}

/** Everything between a tap on Unduh and the start of the download. */
@HiltViewModel
class StartDownloadViewModel @Inject constructor(
    private val preparer: DownloadPreparer,
    private val downloads: DownloadRepository,
    private val cache: DownloadCache,
    private val preferences: PlayerPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow<StartDownloadUiState>(StartDownloadUiState.Closed)
    val uiState: StateFlow<StartDownloadUiState> = _uiState.asStateFlow()

    private val _started = Channel<Started>(Channel.BUFFERED)
    val started: Flow<Started> = _started.receiveAsFlow()

    private var item: PlayableItem? = null
    private var plan: DownloadPlan? = null
    private var checking: Job? = null

    fun ask(item: PlayableItem) {
        close()
        this.item = item
        _uiState.value = StartDownloadUiState.Checking(item.title)
        checking = viewModelScope.launch {
            when (val check = preparer.check(item)) {
                is DownloadCheck.Refused -> _uiState.value = StartDownloadUiState.Refused(check.problem)
                is DownloadCheck.Ready -> {
                    plan = check.plan
                    choose(check.plan.options.defaultChoice())
                }
            }
        }
    }

    fun retry() {
        item?.let(::ask)
    }

    fun choose(choice: TrackChoice) {
        val plan = plan ?: return
        val size = plan.sizeOf(choice)
        val free = cache.freeBytes
        _uiState.value = StartDownloadUiState.Choosing(
            title = item?.title.orEmpty(),
            options = plan.options,
            choice = choice,
            sizeBytes = size,
            sizeIsExact = plan.options.qualities.isEmpty(),
            freeBytes = free,
            hasSpace = hasSpaceFor(size, free),
            waitsForWifi = downloads.waitsForWifi(),
        )
    }

    fun start() {
        val plan = plan ?: return
        val choice = (_uiState.value as? StartDownloadUiState.Choosing)?.takeIf { it.hasSpace }?.choice ?: return
        downloads.start(plan.request(choice))
        close()
        viewModelScope.launch {
            val asked = preferences.settings.first().notificationsAsked
            if (!asked) preferences.setNotificationsAsked()
            _started.send(Started(firstTime = !asked))
        }
    }

    fun close() {
        checking?.cancel()
        checking = null
        plan?.close()
        plan = null
        item = null
        _uiState.value = StartDownloadUiState.Closed
    }

    override fun onCleared() = close()

    /** [firstTime] is true when the notification permission was never asked for. */
    class Started(val firstTime: Boolean)
}
