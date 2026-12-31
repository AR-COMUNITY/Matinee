package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** The top of a screen that was opened from another one. */
@Composable
fun SubScreenHeader(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MatineeIconButton(
            icon = R.drawable.ic_chevron_left,
            description = stringResource(R.string.action_back),
            onClick = onBack,
        )
        Text(
            text = title,
            style = MatineeTheme.typography.sectionTitle,
            color = MatineeTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .then(if (title.isEmpty()) Modifier else Modifier.semantics { heading() }),
        )
        trailing()
    }
}
