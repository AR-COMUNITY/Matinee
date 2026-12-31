package my.id.arifzyn.matinee.player.subtitle

import android.graphics.Color
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Player
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.playback.PlayerSettings
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/**
 * Draws the subtitles inside the picture. [file] replaces the ones from the video.
 *
 * [offsetMs] moves them, later when it is above zero. [aspectRatio] is null when the picture fills the screen. [coveredHeight] is the space at the
 * bottom of the screen that the controls take.
 */
@Composable
internal fun SubtitleLayer(
    player: Player?,
    file: SubtitleFile?,
    offsetMs: Long,
    settings: PlayerSettings,
    aspectRatio: Float?,
    coveredHeight: Dp,
    small: Boolean,
) {
    if (player == null) return
    val cues = if (file == null) videoCues(player, offsetMs) else fileCues(player, file, offsetMs)
    if (cues.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val pictureHeight = aspectRatio?.let { minOf(maxHeight, maxWidth / it) } ?: maxHeight
        val free = (maxHeight - pictureHeight) / 2
        // Moves out of the way together with the controls.
        val raised = animateDpAsState((coveredHeight - free).coerceAtLeast(0.dp), tween(RAISE_MILLIS), label = "subtitles")
        CueView(
            cues = remember(cues) { cues.withFreePlace() },
            settings = settings,
            small = small,
            modifier = Modifier
                .offset { IntOffset(0, -raised.value.roundToPx()) }
                .then(if (aspectRatio == null) Modifier.fillMaxSize() else Modifier.aspectRatio(aspectRatio)),
        )
    }
}

/** The player already shows its lines early when it should. Late ones come out of the history. */
@Composable
private fun videoCues(player: Player, offsetMs: Long): List<Cue> {
    // Always recorded, so the lines do not disappear when the user starts to move them.
    val history = remember(player) { CueHistory(player) }
    var latest by remember(player) { mutableStateOf<List<Cue>>(player.currentCues.cues) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                latest = cueGroup.cues
            }
        }
        player.addListener(history)
        player.addListener(listener)
        onDispose {
            player.removeListener(history)
            player.removeListener(listener)
        }
    }
    return if (offsetMs <= 0) latest else polledCues(player, offsetMs) { history.cues(offsetMs) }
}

@Composable
private fun fileCues(player: Player, file: SubtitleFile, offsetMs: Long): List<Cue> =
    polledCues(player, file, offsetMs) { file.cuesAt(player.currentPosition - offsetMs) }

/** The player does not report its position, so [read] runs several times a second. */
@Composable
private fun polledCues(vararg keys: Any, read: () -> List<Cue>): List<Cue> {
    var cues by remember(*keys) { mutableStateOf(read()) }
    LaunchedEffect(*keys) {
        while (true) {
            delay(POLL_INTERVAL_MS)
            cues = read()
        }
    }
    return cues
}

@OptIn(UnstableApi::class)
@Composable
private fun CueView(cues: List<Cue>, settings: PlayerSettings, small: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val colors = MatineeTheme.colors
    val style = remember(context, colors) {
        CaptionStyleCompat(
            colors.subtitle.toArgb(),
            Color.TRANSPARENT,
            Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            colors.background.toArgb(),
            ResourcesCompat.getFont(context, R.font.archivo_semibold),
        )
    }
    AndroidView(
        modifier = modifier,
        factory = ::SubtitleView,
        update = { view ->
            view.setApplyEmbeddedStyles(false)
            view.setStyle(style)
            val scale = settings.subtitleSize / 100f
            if (small) {
                view.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * scale)
            } else {
                view.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP * scale)
            }
            view.setBottomPaddingFraction(settings.subtitlePosition / 100f)
            view.setCues(cues)
        },
    )
}

private const val RAISE_MILLIS = 200
private const val POLL_INTERVAL_MS = 100L
private const val TEXT_SIZE_SP = 18f
