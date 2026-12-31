package my.id.arifzyn.matinee.library

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.playback.PlayQueue
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.library.data.DeleteResult
import my.id.arifzyn.matinee.library.data.Favorite
import my.id.arifzyn.matinee.library.data.FavoriteDao
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.VideoDeleter
import my.id.arifzyn.matinee.library.data.toPlayableItem

sealed interface DeleteStep {
    class ShowSystemDialog(val dialog: IntentSender) : DeleteStep
    data object AskPermission : DeleteStep
    data object Failed : DeleteStep
}

/** What the row menu does, shared by the library and the folder screen. */
@HiltViewModel
class VideoActionsViewModel @Inject constructor(
    private val deleter: VideoDeleter,
    private val playQueue: PlayQueue,
    private val favoriteDao: FavoriteDao,
) : ViewModel() {

    private val steps = Channel<DeleteStep>(Channel.BUFFERED)
    val deleteSteps = steps.receiveAsFlow()

    val favorites: StateFlow<Set<Long>> = favoriteDao.ids()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** The video that waits for the user's answer to a permission or consent dialog. */
    private var waiting: Video? = null

    /** Remembers [list] as the queue and returns the item to start with. */
    fun prepareToPlay(video: Video, list: List<Video>, untitled: String): PlayableItem {
        playQueue.items = list.map { it.toPlayableItem(untitled) }
        return video.toPlayableItem(untitled)
    }

    fun setFavorite(video: Video, favorite: Boolean) {
        viewModelScope.launch {
            if (favorite) {
                favoriteDao.add(Favorite(video.id, System.currentTimeMillis()))
            } else {
                favoriteDao.remove(video.id)
            }
        }
    }

    fun delete(video: Video) {
        viewModelScope.launch {
            waiting = null
            when (val result = deleter.delete(video.uri)) {
                DeleteResult.Deleted -> Unit
                DeleteResult.Failed -> steps.send(DeleteStep.Failed)
                DeleteResult.NeedsPermission -> {
                    waiting = video
                    steps.send(DeleteStep.AskPermission)
                }
                is DeleteResult.NeedsConsent -> {
                    waiting = video.takeIf { result.deleteAfterwards }
                    steps.send(DeleteStep.ShowSystemDialog(result.dialog))
                }
            }
        }
    }

    /** Continues after the user answered. Saying no simply keeps the video. */
    fun onAnswered(allowed: Boolean) {
        val video = waiting
        waiting = null
        if (allowed && video != null) delete(video)
    }
}
