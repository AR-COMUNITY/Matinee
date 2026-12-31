package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** A flat message bar with an optional action, without the Material shadow. */
@Composable
fun MatineeSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = state, modifier = modifier) { data ->
        Row(
            modifier = Modifier
                .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp)
                .fillMaxWidth()
                .background(MatineeTheme.colors.divider, MatineeTheme.shapes.control)
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textPrimary,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            )
            data.visuals.actionLabel?.let { label ->
                TextButton(onClick = data::performAction, shape = MatineeTheme.shapes.control) {
                    Text(
                        text = label,
                        style = MatineeTheme.typography.button,
                        color = MatineeTheme.colors.textPrimary,
                    )
                }
            }
        }
    }
}
