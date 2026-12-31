package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Text tabs with an accent underline. Scrolls sideways when large text does not fit. */
@Composable
fun MatineeTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            tabs.forEachIndexed { index, label ->
                TabItem(
                    label = label,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
        HorizontalDivider(color = MatineeTheme.colors.divider)
    }
}

@Composable
private fun TabItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MatineeTheme.colors
    Box(
        modifier = Modifier
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = Dimens.TouchTarget)
            .drawBehind {
                if (selected) {
                    val lineHeight = 2.dp.toPx()
                    drawRect(
                        color = colors.accent,
                        topLeft = Offset(0f, size.height - lineHeight),
                        size = Size(size.width, lineHeight),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MatineeTheme.typography.tab,
            color = if (selected) colors.textPrimary else colors.textSecondary,
        )
    }
}
