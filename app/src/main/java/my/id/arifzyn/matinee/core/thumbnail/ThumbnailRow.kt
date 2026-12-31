package my.id.arifzyn.matinee.core.thumbnail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** The list row for videos and folders. [trailing] is a button at the end. */
@Composable
internal fun ThumbnailRow(
    thumbnail: VideoThumbnail?,
    title: String,
    meta: String,
    onClick: () -> Unit,
    badge: String? = null,
    @DrawableRes icon: Int = R.drawable.ic_square_play,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 86.dp)
            .padding(
                start = Dimens.ScreenPadding,
                end = if (trailing == null) Dimens.ScreenPadding else 4.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VideoPicture(
            thumbnail = thumbnail,
            icon = icon,
            modifier = Modifier.size(width = 116.dp, height = 66.dp).clip(MatineeTheme.shapes.thumbnail),
        ) {
            if (badge != null) Badge(badge, Modifier.align(Alignment.BottomEnd))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MatineeTheme.typography.metadata,
                color = MatineeTheme.colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

/** The icon stays visible while the picture loads, and when there is none. */
@Composable
internal fun VideoPicture(
    thumbnail: VideoThumbnail?,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_square_play,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.background(MatineeTheme.colors.surface)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(24.dp),
            tint = MatineeTheme.colors.textSecondary,
        )
        if (thumbnail != null) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        overlay()
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MatineeTheme.typography.badge,
        color = MatineeTheme.colors.textPrimary,
        modifier = modifier
            .padding(5.dp)
            .background(MatineeTheme.colors.background, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}
