package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** A flat menu: no shadow and no tint, as the design asks. */
@Composable
fun MatineeMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MatineeTheme.shapes.control,
        containerColor = MatineeTheme.colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        content()
    }
}

/** Pass [selected] for choices. Leave it null for actions. */
@Composable
fun MatineeMenuItem(text: String, onClick: () -> Unit, selected: Boolean? = null) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MatineeTheme.typography.rowTitle,
                color = MatineeTheme.colors.textPrimary,
            )
        },
        onClick = onClick,
        modifier = if (selected == null) Modifier else Modifier.semantics { this.selected = selected },
        trailingIcon = if (selected == true) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MatineeTheme.colors.accent,
                )
            }
        } else {
            null
        },
    )
}
