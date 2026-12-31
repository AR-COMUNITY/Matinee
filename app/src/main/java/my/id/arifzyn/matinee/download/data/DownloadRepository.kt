package my.id.arifzyn.matinee.download.data

import android.content.Context
import android.net.Uri
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.core.playback.OfflineCopy
import my.id.arifzyn.matinee.core.playback.OfflineVideos
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.download.DownloadNotifications
import my.id.arifzyn.matinee.download.VideoDownloadService

/** The only place that touches Media3's download manager. Commands go through its service. */
@OptIn(UnstableApi::class)
@Singleton
class DownloadRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    internal val cache: DownloadCache,
    private val downloaders: VideoDownloaderFactory,
    private val failures: DownloadFailures,
    private val preferences: DownloadPreferences,
    private val notifications: DownloadNotifications,
) : OfflineVideos {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val index = DefaultDownloadIndex(cache.database)
    private val changes = MutableStateFlow(0)

    /** The reasons from this process, because storing them takes a moment. Main thread only. */
    private val freshFailures = mutableMapOf<String, DownloadFailure>()

    /** Use it on the main thread only. */
    val manager: DownloadManager by lazy(LazyThreadSafetyMode.NONE) { createManager() }

    /** Newest first. Fails with an [IOException] when the list cannot be read. */
    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val downloads: Flow<List<VideoDownload>> = combine(changes, failures.all) { _, reasons -> reasons }
        .transformLatest { reasons ->
            do {
                val downloads = read(reasons)
                emit(downloads)
                // Media3 reports new states, but no progress.
                delay(PROGRESS_INTERVAL_MS)
            } while (downloads.any { it.status == DownloadStatus.Downloading })
        }

    val wifiOnly: Flow<Boolean> = preferences.wifiOnly

    suspend fun setWifiOnly(on: Boolean) {
        preferences.setWifiOnly(on)
        resumeUnfinished()
    }

    /** True when a new download has to wait, because the phone uses mobile data now. */
    @MainThread
    fun waitsForWifi(): Boolean = manager.notMetRequirements and Requirements.NETWORK_UNMETERED != 0

    @MainThread
    fun start(request: DownloadRequest) =
        DownloadService.sendAddDownload(context, VideoDownloadService::class.java, request, true)

    fun pause(id: String) = setStopReason(id, STOP_REASON_PAUSED)

    fun resume(id: String) = setStopReason(id, Download.STOP_REASON_NONE)

    suspend fun retry(id: String) {
        val request = withContext(Dispatchers.IO) { index.getDownload(id)?.request } ?: return
        start(request)
    }

    /** Also cancels a download that is still running. */
    fun delete(id: String) =
        DownloadService.sendRemoveDownload(context, VideoDownloadService::class.java, id, true)

    /** Continues after the app or the phone was restarted. Call it while the app is visible. */
    suspend fun resumeUnfinished() {
        val unfinished = try {
            withContext(Dispatchers.IO) {
                index.getDownloads(
                    Download.STATE_QUEUED,
                    Download.STATE_DOWNLOADING,
                    Download.STATE_REMOVING,
                    Download.STATE_RESTARTING,
                ).use { it.count > 0 }
            }
        } catch (_: IOException) {
            return
        }
        if (!unfinished) return
        try {
            DownloadService.startForeground(context, VideoDownloadService::class.java)
        } catch (_: IllegalStateException) {
            // The user left again in the meantime. The next visit tries again.
        }
    }

    /** The type of a link that is in the list, so it opens without asking the server. */
    suspend fun typeOf(link: Uri): SourceType? = stored(link)?.request?.details()?.type

    suspend fun contains(link: Uri): Boolean = stored(link)?.let { it.state != Download.STATE_REMOVING } == true

    override suspend fun find(link: Uri): OfflineCopy? {
        if (link.scheme != "http" && link.scheme != "https") return null
        val download = stored(link)?.takeIf { it.state == Download.STATE_COMPLETED } ?: return null
        return OfflineCopy(download.request.id, download.request.details().type, download.request.streamKeys)
    }

    override fun sourceFactory(copy: OfflineCopy, upstream: DataSource.Factory): DataSource.Factory =
        cache.reader(copy.id, upstream)

    private suspend fun stored(link: Uri): Download? = withContext(Dispatchers.IO) {
        try {
            index.getDownload(downloadId(link))
        } catch (_: IOException) {
            null
        }
    }

    private fun setStopReason(id: String, reason: Int) =
        DownloadService.sendSetStopReason(context, VideoDownloadService::class.java, id, reason, true)

    private fun readIndex(): List<Download> = index.getDownloads().use { cursor ->
        buildList { while (cursor.moveToNext()) add(cursor.download) }
    }

    private suspend fun read(reasons: Map<String, DownloadFailure>): List<VideoDownload> {
        // The stored progress lags behind, so the running ones come from the manager.
        val current = withContext(Dispatchers.Main.immediate) { manager.currentDownloads.associateBy { it.request.id } }
        val known = withContext(Dispatchers.Main.immediate) { reasons + freshFailures }
        val waiting = withContext(Dispatchers.Main.immediate) {
            when {
                manager.notMetRequirements == 0 -> null
                manager.requirements.isUnmeteredNetworkRequired -> DownloadStatus.WaitingForWifi
                else -> DownloadStatus.WaitingForConnection
            }
        }
        return withContext(Dispatchers.IO) { readIndex() }
            .filter { it.state != Download.STATE_REMOVING }
            .sortedByDescending { it.startTimeMs }
            .map { (current[it.request.id] ?: it).toVideoDownload(waiting, known[it.request.id]) }
    }

    private fun createManager() = DownloadManager(context, index, downloaders).apply {
        // One at a time keeps the notification clear and is kinder to the server.
        maxParallelDownloads = 1
        requirements = requirements(wifiOnly = true)
        addListener(Listener())
        scope.launch { preferences.wifiOnly.collect { requirements = requirements(it) } }
    }

    private fun requirements(wifiOnly: Boolean) =
        Requirements(if (wifiOnly) Requirements.NETWORK_UNMETERED else Requirements.NETWORK)

    private inner class Listener : DownloadManager.Listener {
        override fun onInitialized(downloadManager: DownloadManager) = changed()

        override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
            val failure = if (download.state == Download.STATE_FAILED) {
                finalException?.toDownloadFailure() ?: DownloadFailure.Unknown
            } else {
                null
            }
            val id = download.request.id
            if (failure == null) freshFailures -= id else freshFailures[id] = failure
            notifications.update(download, failure)
            scope.launch {
                try {
                    if (failure == null) failures.clear(id) else failures.save(id, failure)
                } catch (_: IOException) {
                    // A full disk. The list then shows the general message.
                }
                changed()
            }
        }

        override fun onDownloadRemoved(manager: DownloadManager, download: Download) {
            notifications.cancel(download.request.id)
            scope.launch {
                try {
                    failures.clear(download.request.id)
                } catch (_: IOException) {
                    // Only a leftover entry that nothing reads.
                }
            }
            changed()
        }

        override fun onRequirementsStateChanged(manager: DownloadManager, requirements: Requirements, notMet: Int) =
            changed()
    }

    private fun changed() = changes.update { it + 1 }

    companion object {
        const val STOP_REASON_PAUSED = 1
        private const val PROGRESS_INTERVAL_MS = 1_000L
    }
}

@OptIn(UnstableApi::class)
private fun Download.toVideoDownload(waiting: DownloadStatus?, failure: DownloadFailure?) = VideoDownload(
    id = request.id,
    link = request.uri,
    details = request.details(),
    status = when (state) {
        Download.STATE_DOWNLOADING -> DownloadStatus.Downloading
        Download.STATE_STOPPED -> DownloadStatus.Paused
        Download.STATE_FAILED -> DownloadStatus.Failed
        Download.STATE_COMPLETED -> DownloadStatus.Finished
        else -> waiting ?: DownloadStatus.Queued
    },
    downloadedBytes = bytesDownloaded,
    totalBytes = contentLength.takeIf { it > 0 },
    percent = percentDownloaded.takeIf { it >= 0 },
    failure = if (state == Download.STATE_FAILED) failure ?: DownloadFailure.Unknown else null,
)
