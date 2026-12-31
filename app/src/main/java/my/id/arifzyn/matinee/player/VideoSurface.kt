package my.id.arifzyn.matinee.player

import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.theme.MatineeTheme

enum class FitMode(@param:StringRes val label: Int, val contentScale: ContentScale) {
    Fit(R.string.player_fit, ContentScale.Fit),
    Crop(R.string.player_crop, ContentScale.Crop),
    Stretch(R.string.player_stretch, ContentScale.FillBounds);

    fun next(): FitMode = entries[(ordinal + 1) % entries.size]
}

@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: Player?,
    fitMode: FitMode,
    modifier: Modifier = Modifier,
    subtitles: @Composable () -> Unit = {},
) {
    val presentation = rememberPresentationState(player)
    Box(modifier = modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        PlayerSurface(
            player = player,
            modifier = Modifier.resizeWithContentScale(fitMode.contentScale, presentation.videoSizeDp),
        )
        if (presentation.coverSurface) {
            // Hides the previous video's last frame until the first new one is ready.
            Box(Modifier.fillMaxSize().background(MatineeTheme.colors.background))
        }
        subtitles()
    }
}
