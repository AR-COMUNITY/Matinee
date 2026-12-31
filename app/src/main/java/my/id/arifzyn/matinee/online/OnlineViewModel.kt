package my.id.arifzyn.matinee.online

import android.database.SQLException
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.online.data.HeadersCheck
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.SavedLinkDao
import my.id.arifzyn.matinee.online.data.StreamTypeChecker
import my.id.arifzyn.matinee.online.data.StreamUrl
import my.id.arifzyn.matinee.online.data.UrlCheck
import my.id.arifzyn.matinee.online.data.checkUrl
import my.id.arifzyn.matinee.online.data.firstLink
import my.id.arifzyn.matinee.online.data.onlineItem
import my.id.arifzyn.matinee.online.data.suggestedName
import my.id.arifzyn.matinee.online.data.toPlayableItem
import my.id.arifzyn.matinee.online.data.typeFromPath

@HiltViewModel
class OnlineViewModel @Inject constructor(
    private val dao: SavedLinkDao,
    private val typeChecker: StreamTypeChecker,
    private val downloads: DownloadRepository,
) : ViewModel() {

    val form = LinkFormState()

    private val formState = MutableStateFlow(FormUiState())
    private val loadAttempt = MutableStateFlow(0)

    val uiState: StateFlow<OnlineUiState> = combine(formState, savedLinks(), ::OnlineUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnlineUiState())

    private val _events = Channel<OnlineEvent>(Channel.BUFFERED)
    val events: Flow<OnlineEvent> = _events.receiveAsFlow()

    /** The type the server or the user gave for a link whose path does not say it. */
    private var knownType: KnownType? = null
    private var checking: Check? = null

    /** What waits for the user to pick a type. */
    private var pending: Pending? = null

    /** What waits for a name in the save dialog. */
    private var draft: Draft? = null

    /** Host and path the headers in the form were last used for. */
    private var headersUsedFor: String? = null

    init {
        viewModelScope.launch {
            snapshotFlow { form.url.text.toString() }.collect { onUrlChanged() }
        }
    }

    fun play() = submit(Action.Play)

    fun save() = submit(Action.Save)

    fun download() = submit(Action.Download)

    fun chooseType(type: SourceType) {
        val url = validUrl() ?: return
        knownType = KnownType(url.full, type, byUser = true)
        formState.update { it.copy(type = type) }
        pending?.let { submit(it.action) }
    }

    fun toggleHeaders() = formState.update { it.copy(headersOpen = !it.headersOpen) }

    fun addHeader() {
        form.extraHeaders += HeaderField()
    }

    fun removeHeader(field: HeaderField) {
        form.extraHeaders -= field
        formState.update { it.copy(headerProblem = null) }
    }

    /** Fills in a pasted text. The headers of a link that was there before are not kept. */
    fun paste(text: String) {
        val link = firstLink(text) ?: text.trim()
        if (formState.value.editing == null && headersUsedFor != null) clearHeaders()
        form.url.setTextAndPlaceCursorAtEnd(link)
        onUrlChanged()
    }

    /** Fills in a link from another app, and waits for the user to play it. */
    fun openShared(url: String) {
        startOver()
        form.url.setTextAndPlaceCursorAtEnd(url)
        onUrlChanged()
        _events.trySend(OnlineEvent.ShowForm)
    }

    fun clearUrl() {
        if (formState.value.editing == null) startOver() else form.url.setTextAndPlaceCursorAtEnd("")
        onUrlChanged()
    }

    fun edit(link: SavedLink) {
        startOver()
        form.fill(link)
        knownType = KnownType(link.url, link.type, byUser = true)
        formState.value = FormUiState(editing = link, headersOpen = link.headers.isNotEmpty())
        onUrlChanged()
        _events.trySend(OnlineEvent.ShowForm)
    }

    fun cancelEdit() = startOver()

    fun confirmSave(name: String) {
        val draft = draft ?: return
        val editing = formState.value.editing
        val link = SavedLink(
            id = editing?.id ?: 0,
            name = name.trim().ifEmpty { draft.url.suggestedName() },
            url = draft.url.full,
            type = draft.type,
            headers = draft.headers,
            dateAddedMs = editing?.dateAddedMs ?: System.currentTimeMillis(),
        )
        cancelSave()
        // The form is only cleared once the link is really stored.
        write {
            dao.save(link)
            startOver()
        }
    }

    fun cancelSave() {
        draft = null
        formState.update { it.copy(suggestedName = null) }
    }

    fun play(link: SavedLink) {
        _events.trySend(OnlineEvent.Play(link.toPlayableItem()))
    }

    fun download(link: SavedLink) {
        _events.trySend(OnlineEvent.Download(link.toPlayableItem()))
    }

    fun delete(link: SavedLink) = write {
        dao.delete(link)
        if (formState.value.editing?.id == link.id) startOver()
        _events.send(OnlineEvent.Deleted(link))
    }

    fun undoDelete(link: SavedLink) = write { dao.save(link) }

    fun retryLinks() = loadAttempt.update { it + 1 }

    private fun submit(action: Action) {
        onUrlChanged()
        checking?.job?.cancel()
        checking = null
        val url = validUrl()
        val headers = form.checkHeaders()
        formState.update {
            it.copy(
                checking = false,
                urlProblem = urlProblem(),
                headerProblem = (headers as? HeadersCheck.Invalid)?.problem,
                headersOpen = it.headersOpen || headers is HeadersCheck.Invalid,
            )
        }
        if (url == null || headers !is HeadersCheck.Valid) return
        val type = typeOf(url)
        if (type == null) {
            askServer(url, headers.headers, action)
        } else {
            pending = null
            proceed(Draft(url, type, headers.headers), action)
        }
    }

    private fun askServer(url: StreamUrl, headers: Map<String, String>, action: Action) {
        formState.update { it.copy(checking = true) }
        val job = viewModelScope.launch {
            // A downloaded link also opens without a connection.
            val type = downloads.typeOf(url.full.toUri()) ?: typeChecker.check(url.full, headers)
            checking = null
            formState.update { it.copy(checking = false, type = type, choosingType = type == null) }
            if (type == null) {
                pending = Pending(url.full, action)
            } else {
                knownType = KnownType(url.full, type, byUser = false)
                proceed(Draft(url, type, headers), action)
            }
        }
        if (job.isActive) checking = Check(url.full, job)
    }

    private fun proceed(draft: Draft, action: Action) {
        headersUsedFor = draft.url.address
        val name = formState.value.editing?.name ?: draft.url.suggestedName()
        val item = onlineItem(name, draft.url.full, draft.type, draft.headers)
        when (action) {
            Action.Play -> _events.trySend(OnlineEvent.Play(item))
            Action.Download -> _events.trySend(OnlineEvent.Download(item))
            Action.Save -> {
                this.draft = draft
                formState.update { it.copy(suggestedName = name) }
            }
        }
    }

    /** Safe to call more than once for the same text. */
    private fun onUrlChanged() {
        val url = validUrl()
        if (checking != null && checking?.url != url?.full) {
            checking?.job?.cancel()
            checking = null
        }
        // A different video must not get the headers of the last one. A new token is fine.
        val usedFor = headersUsedFor
        if (formState.value.editing == null && usedFor != null && url?.address != usedFor) clearHeaders()
        val known = knownType?.takeIf { it.url == url?.full }
        if (pending?.url != url?.full) pending = null
        formState.update {
            it.copy(
                type = url?.let(::typeOf),
                choosingType = url != null && url.typeFromPath() == null &&
                    (known?.byUser == true || pending != null),
                checking = checking != null,
                urlProblem = it.urlProblem?.let { urlProblem() },
            )
        }
    }

    private fun startOver() {
        checking?.job?.cancel()
        checking = null
        pending = null
        draft = null
        knownType = null
        headersUsedFor = null
        form.clear()
        formState.value = FormUiState()
    }

    private fun clearHeaders() {
        headersUsedFor = null
        form.clearHeaders()
        formState.update { it.copy(headersOpen = false, headerProblem = null) }
    }

    private fun typeOf(url: StreamUrl): SourceType? =
        url.typeFromPath() ?: knownType?.takeIf { it.url == url.full }?.type

    private fun validUrl(): StreamUrl? = (checkUrl(form.url.text.toString()) as? UrlCheck.Valid)?.url

    private fun urlProblem() = (checkUrl(form.url.text.toString()) as? UrlCheck.Invalid)?.problem

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun savedLinks(): Flow<LinksState> = loadAttempt.flatMapLatest {
        dao.all()
            .map<List<SavedLink>, LinksState>(LinksState::Ready)
            .catch { e -> if (e is SQLException) emit(LinksState.Failed) else throw e }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (_: SQLException) {
                _events.send(OnlineEvent.NotSaved)
            }
        }
    }

    private enum class Action { Play, Save, Download }

    private class KnownType(val url: String, val type: SourceType, val byUser: Boolean)

    private class Pending(val url: String, val action: Action)

    private class Check(val url: String, val job: Job)

    private class Draft(val url: StreamUrl, val type: SourceType, val headers: Map<String, String>)
}
