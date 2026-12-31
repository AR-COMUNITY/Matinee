package my.id.arifzyn.matinee.core.playback

import android.content.Context
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ForwardingRenderer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How far the subtitles of the current video are moved. Shared between the player screen and the
 * service, which run in the same process.
 */
@Singleton
class SubtitleTiming @Inject constructor() {

    private val _offsetMs = MutableStateFlow(0L)

    /** Above zero they come later, below zero earlier. */
    val offsetMs: StateFlow<Long> = _offsetMs.asStateFlow()

    fun set(offsetMs: Long) {
        _offsetMs.value = offsetMs.coerceIn(-LIMIT_MS, LIMIT_MS)
    }

    companion object {
        const val LIMIT_MS = 30_000L
    }
}

/** The standard renderers, with subtitles that can run ahead of the picture. */
@OptIn(UnstableApi::class)
internal class SubtitleRenderersFactory(
    context: Context,
    private val timing: SubtitleTiming,
) : DefaultRenderersFactory(context) {

    override fun buildTextRenderers(
        context: Context,
        output: TextOutput,
        outputLooper: Looper,
        extensionRendererMode: Int,
        out: ArrayList<Renderer>,
    ) {
        out += EarlySubtitles(TextRenderer(output, outputLooper), timing)
    }
}

/**
 * Tells the text renderer a later position, so it shows lines early. Lines that should come late
 * are held back on the screen instead. A renderer that lags behind would keep the video from ending.
 */
@OptIn(UnstableApi::class)
private class EarlySubtitles(
    renderer: TextRenderer,
    private val timing: SubtitleTiming,
) : ForwardingRenderer(renderer) {

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        val aheadMs = (-timing.offsetMs.value).coerceAtLeast(0)
        super.render(positionUs + aheadMs * 1_000, elapsedRealtimeUs)
    }

    /**
     * ExoPlayer only tells an unwrapped text renderer where the video ends. Without that, a line
     * that lasts longer than the video would hold up the end.
     */
    override fun isEnded(): Boolean = super.isEnded() || (isCurrentStreamFinal && hasReadStreamToEnd())
}
