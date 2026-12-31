package my.id.arifzyn.matinee.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.MatineeIconButton
import my.id.arifzyn.matinee.core.components.MatineeMenu
import my.id.arifzyn.matinee.core.components.MatineeMenuItem
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.library.data.SortField
import my.id.arifzyn.matinee.library.data.SortOrder

@Composable
internal fun SortMenu(sort: SortOrder, onSort: (SortOrder) -> Unit) {
    var open by remember { mutableStateOf(false) }
    fun choose(order: SortOrder) {
        open = false
        onSort(order)
    }
    Box {
        MatineeIconButton(
            icon = R.drawable.ic_arrow_down_up,
            description = stringResource(R.string.library_sort),
            onClick = { open = true },
        )
        MatineeMenu(expanded = open, onDismiss = { open = false }) {
            SortField.entries.forEach { field ->
                MatineeMenuItem(
                    text = stringResource(field.label()),
                    selected = field == sort.field,
                    onClick = { choose(if (field == sort.field) sort else SortOrder(field, field.startsDescending())) },
                )
            }
            HorizontalDivider(color = MatineeTheme.colors.divider)
            // The natural direction of the chosen field comes first.
            listOf(sort.field.startsDescending(), !sort.field.startsDescending()).forEach { descending ->
                MatineeMenuItem(
                    text = stringResource(sort.field.directionLabel(descending)),
                    selected = descending == sort.descending,
                    onClick = { choose(sort.copy(descending = descending)) },
                )
            }
        }
    }
}

/** Names read best from A to Z. Everything else starts with the most. */
private fun SortField.startsDescending() = this != SortField.Name

@StringRes
private fun SortField.label() = when (this) {
    SortField.Date -> R.string.library_sort_date
    SortField.Name -> R.string.library_sort_name
    SortField.Size -> R.string.library_sort_size
    SortField.Duration -> R.string.library_sort_duration
}

@StringRes
private fun SortField.directionLabel(descending: Boolean) = when (this) {
    SortField.Date -> if (descending) R.string.library_sort_date_desc else R.string.library_sort_date_asc
    SortField.Name -> if (descending) R.string.library_sort_name_desc else R.string.library_sort_name_asc
    SortField.Size -> if (descending) R.string.library_sort_size_desc else R.string.library_sort_size_asc
    SortField.Duration ->
        if (descending) R.string.library_sort_duration_desc else R.string.library_sort_duration_asc
}
