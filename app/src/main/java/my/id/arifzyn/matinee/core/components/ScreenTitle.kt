package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MatineeTheme.typography.screenTitle,
        color = MatineeTheme.colors.textPrimary,
        modifier = modifier
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 20.dp, bottom = 16.dp)
            .semantics { heading() },
    )
}
