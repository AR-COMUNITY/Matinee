package my.id.arifzyn.matinee.online

import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.online.data.HeaderProblem
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.UrlProblem

data class OnlineUiState(
    val form: FormUiState = FormUiState(),
    val links: LinksState = LinksState.Loading,
)

data class FormUiState(
    val type: SourceType? = null,
    /** The type could not be detected, so the user picks it. */
    val choosingType: Boolean = false,
    val checking: Boolean = false,
    val urlProblem: UrlProblem? = null,
    val headerProblem: HeaderProblem? = null,
    val headersOpen: Boolean = false,
    /** The saved link that is being changed. Null for a new one. */
    val editing: SavedLink? = null,
    /** The name to start with while the save dialog is open. */
    val suggestedName: String? = null,
)

sealed interface LinksState {
    data object Loading : LinksState
    data object Failed : LinksState
    data class Ready(val links: List<SavedLink>) : LinksState
}

sealed interface OnlineEvent {
    class Play(val item: PlayableItem) : OnlineEvent
    class Download(val item: PlayableItem) : OnlineEvent
    class Deleted(val link: SavedLink) : OnlineEvent

    /** The form moved to another link, so show it. */
    data object ShowForm : OnlineEvent
    data object NotSaved : OnlineEvent
}
