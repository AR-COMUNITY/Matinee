package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MatineeButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fontWeight = FontWeight.Bold,
        colors = ButtonDefaults.buttonColors(
            containerColor = MatineeTheme.colors.textPrimary,
            contentColor = MatineeTheme.colors.onPrimary,
            disabledContainerColor = MatineeTheme.colors.surface,
            disabledContentColor = MatineeTheme.colors.textSecondary,
        ),
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MatineeTheme.colors.surface,
    sidePadding: Dp = ButtonPadding,
) {
    MatineeButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fontWeight = FontWeight.SemiBold,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = MatineeTheme.colors.textPrimary,
            disabledContainerColor = MatineeTheme.colors.surface,
            disabledContentColor = MatineeTheme.colors.textSecondary,
        ),
        sidePadding = sidePadding,
    )
}

@Composable
private fun MatineeButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    fontWeight: FontWeight,
    colors: ButtonColors,
    modifier: Modifier = Modifier,
    sidePadding: Dp = ButtonPadding,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = MatineeTheme.shapes.control,
        colors = colors,
        elevation = null,
        contentPadding = PaddingValues(horizontal = sidePadding, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MatineeTheme.typography.button,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center,
        )
    }
}

private val ButtonPadding = 22.dp
