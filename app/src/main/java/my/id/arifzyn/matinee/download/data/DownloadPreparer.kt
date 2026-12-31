package my.id.arifzyn.matinee.download.data

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.hls.HlsManifest
import androidx.media3.exoplayer.offline.DownloadHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.core.playback.httpSourceFactory
import my.id.arifzyn.matinee.core.playback.toMediaItem

/** Why a link cannot be downloaded. */
enum class DownloadProblem { Live, Protected, LinkExpired, NoConnection, Unsupported, AlreadyListed }

sealed interface DownloadCheck {
    class Ready(val plan: DownloadPlan) : DownloadCheck
    class Refused(val problem: DownloadProblem) : DownloadCheck
}

/** Asks the server what a link offers, before anything is saved. */
class DownloadPreparer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val downloads: DownloadRepository,
) {
    suspend fun check(item: PlayableItem): DownloadCheck = when {
        downloads.contains(item.uri) -> DownloadCheck.Refused(DownloadProblem.AlreadyListed)
        item.sourceType == SourceType.Hls -> checkHls(item)
        else -> checkFile(item)
    }

    @OptIn(UnstableApi::class)
    private suspend fun checkFile(item: PlayableItem): DownloadCheck = try {
        runInterruptible(Dispatchers.IO) {
            val source = downloadSourceFactory(item.details(lines = null)).createDataSource()
            try {
                val size = source.open(DataSpec(item.uri))
                val start = ByteArray(START_BYTES)
                var read = 0
                while (read < start.size) {
                    val count = source.read(start, read, start.size - read)
                    if (count == C.RESULT_END_OF_INPUT) break
                    read += count
                }
                if (isProtectedFile(start.copyOf(read))) {
                    DownloadCheck.Refused(DownloadProblem.Protected)
                } else {
                    DownloadCheck.Ready(FilePlan(item, size.takeIf { it > 0 }))
                }
            } finally {
                source.close()
            }
        }
    } catch (e: IOException) {
        DownloadCheck.Refused(e.toProblem())
    }

    @OptIn(UnstableApi::class)
    private suspend fun checkHls(item: PlayableItem): DownloadCheck = withContext(Dispatchers.Main.immediate) {
        val helper = DownloadHelper.Factory()
            .setDataSourceFactory(httpSourceFactory(item.headers))
            .setRenderersFactory(DefaultRenderersFactory(context))
            .create(item.toMediaItem())
        val failure = helper.prepareAndWait()
        val problem = when {
            failure != null -> failure.toProblem()
            (helper.manifest as? HlsManifest)?.isProtected() == true -> DownloadProblem.Protected
            else -> null
        }
        val plan = if (problem == null) HlsPlan(item, helper) else null
        when {
            plan == null -> {
                helper.release()
                DownloadCheck.Refused(problem ?: DownloadProblem.Unsupported)
            }
            plan.options.qualities.isEmpty() && plan.options.audio.isEmpty() -> {
                plan.close()
                DownloadCheck.Refused(DownloadProblem.Unsupported)
            }
            else -> DownloadCheck.Ready(plan)
        }
    }

    /** Null when it worked. */
    @OptIn(UnstableApi::class)
    private suspend fun DownloadHelper.prepareAndWait(): IOException? = suspendCancellableCoroutine { waiting ->
        waiting.invokeOnCancellation { release() }
        prepare(object : DownloadHelper.Callback {
            override fun onPrepared(helper: DownloadHelper, tracksInfoAvailable: Boolean) = waiting.resume(null)

            override fun onPrepareError(helper: DownloadHelper, e: IOException) = waiting.resume(e)
        })
    }

    @OptIn(UnstableApi::class)
    private fun IOException.toProblem(): DownloadProblem = when {
        this is DownloadHelper.LiveContentUnsupportedException -> DownloadProblem.Live
        isLinkExpired() -> DownloadProblem.LinkExpired
        toDownloadFailure() == DownloadFailure.Connection -> DownloadProblem.NoConnection
        else -> DownloadProblem.Unsupported
    }

    private companion object {
        const val START_BYTES = 64 * 1024
    }
}
