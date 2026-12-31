package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Single-line input with a label above it and an optional [trailing] slot inside the field. */
@Composable
fun MatineeTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    placeholder: String = "",
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    containerColor: Color = MatineeTheme.colors.surface,
    trailing: (@Composable () -> Unit)? = null,
    /** Hides the text, for passwords. Brings its own keyboard options. */
    secure: Boolean = false,
) {
    val colors = MatineeTheme.colors
    val typography = MatineeTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // The label is part of the field's own description, so TalkBack reads it once.
        if (showLabel) {
            Text(
                text = label,
                style = typography.metadata,
                color = colors.textSecondary,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
        val decorator = TextFieldDecorator { innerTextField ->
            Row(
                modifier = Modifier
                    .background(containerColor, MatineeTheme.shapes.control)
                    .border(
                        width = 1.dp,
                        color = if (focused) colors.textSecondary else Color.Transparent,
                        shape = MatineeTheme.shapes.control,
                    )
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = typography.rowTitle,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
                trailing?.invoke()
            }
        }
        val fieldModifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            }
        val textStyle = typography.rowTitle.copy(color = colors.textPrimary)
        val cursorBrush = SolidColor(colors.textPrimary)
        if (secure) {
            BasicSecureTextField(
                state = state,
                modifier = fieldModifier,
                textStyle = textStyle,
                cursorBrush = cursorBrush,
                onKeyboardAction = onKeyboardAction,
                interactionSource = interactionSource,
                decorator = decorator,
            )
        } else {
            BasicTextField(
                state = state,
                modifier = fieldModifier,
                textStyle = textStyle,
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = cursorBrush,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                interactionSource = interactionSource,
                decorator = decorator,
            )
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = typography.metadata,
                color = colors.textPrimary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
