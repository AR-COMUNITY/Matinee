package my.id.arifzyn.matinee.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.format.formatTime
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.core.thumbnail.VideoPicture
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.history.data.thumbnail

/**
 * The video to continue, with [header] over it. The header stays on screen while the rest scrolls
 * away. Links have no picture, and a low window has no room for one.
 */
@Composable
internal fun CollapsingHero(
    video: WatchedVideo,
    state: HeroState,
    showPicture: Boolean,
    onResume: () -> Unit,
    header: @Composable () -> Unit,
) {
    val thumbnail = remember(video.id) { video.thumbnail()?.copy(large = true) }
    val background = MatineeTheme.colors.background
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            // Drags on the hero itself also move it, through the nested scroll of the screen.
            .scrollable(rememberScrollableState { 0f }, Orientation.Vertical),
        content = {
            HeroContent(video, onResume) {
                if (showPicture && thumbnail != null) {
                    VideoPicture(thumbnail, Modifier.fillMaxWidth().height(PictureHeight)) {
                        // Flat, so the title stays readable on any picture.
                        Box(Modifier.fillMaxSize().background(background.copy(alpha = SCRIM_ALPHA)))
                    }
                }
            }
            Box(
                Modifier.drawBehind {
                    val scrolled = if (state.range == 0) 0f else -state.offset / size.height
                    drawRect(background, alpha = scrolled.coerceIn(0f, 1f))
                },
            ) { header() }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val hero = measurables[0].measure(loose)
        val bar = measurables[1].measure(loose)
        // Without a picture the header sits above the hero instead of over it.
        val top = if (showPicture && thumbnail != null) 0 else bar.height
        val full = top + hero.height
        state.onMeasured((full - bar.height).coerceAtLeast(0))
        val offset = state.offset.roundToInt()
        layout(constraints.maxWidth, full + offset) {
            hero.place(0, top + offset)
            bar.place(0, 0)
        }
    }
}

@Composable
private fun HeroContent(video: WatchedVideo, onResume: () -> Unit, picture: @Composable () -> Unit) {
    val colors = MatineeTheme.colors
    val duration = video.durationMs ?: 0
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.hero_resume),
                onClick = onResume,
            ),
    ) {
        picture()
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = video.title,
                    style = MatineeTheme.typography.heroTitle,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.hero_position,
                        formatTime(video.positionMs),
                        remainingTime(duration - video.positionMs),
                    ),
                    style = MatineeTheme.typography.metadata,
                    color = colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier.size(Dimens.TouchTarget).background(colors.textPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onPrimary,
                )
            }
        }
        Spacer(
            Modifier.fillMaxWidth().height(2.dp).drawBehind {
                val share = if (duration > 0) video.positionMs / duration.toFloat() else 0f
                drawRect(colors.divider)
                drawRect(colors.accent, size = size.copy(width = size.width * share.coerceIn(0f, 1f)))
            },
        )
    }
}

/** Rounded up, so there is never "0 menit". */
@Composable
private fun remainingTime(remainingMs: Long): String {
    val minutes = ((remainingMs + 59_999) / 60_000).toInt()
    val text = pluralStringResource(R.plurals.time_minutes, minutes % 60, minutes % 60)
    if (minutes < 60) return text
    val hours = pluralStringResource(R.plurals.time_hours, minutes / 60, minutes / 60)
    return if (minutes % 60 == 0) hours else "$hours $text"
}

private val PictureHeight = 258.dp
private const val SCRIM_ALPHA = 0.5f
