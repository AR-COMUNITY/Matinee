package my.id.arifzyn.matinee.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.OptionRow
import my.id.arifzyn.matinee.core.playback.RunningTimer
import my.id.arifzyn.matinee.core.playback.SleepTimerMinutes
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

/** Null turns the timer off. */
@Composable
internal fun SleepTimerList(timer: RunningTimer?, onSelect: (Int?) -> Unit) {
    Text(
        text = stringResource(R.string.timer_description),
        style = MatineeTheme.typography.metadata,
        color = MatineeTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
    )
    Column(Modifier.selectableGroup()) {
        OptionRow(
            name = stringResource(R.string.timer_off),
            selected = timer == null,
            onClick = { onSelect(null) },
        )
        SleepTimerMinutes.forEach { minutes ->
            val selected = timer?.minutes == minutes
            OptionRow(
                name = pluralStringResource(R.plurals.time_minutes, minutes, minutes),
                note = if (selected) remainingText(timer) else "",
                selected = selected,
                // Choosing the same time again starts it from the beginning.
                onClick = { onSelect(minutes) },
            )
        }
    }
}

@Composable
private fun remainingText(timer: RunningTimer): String {
    val minutes by produceState(timer.remainingMinutes(), timer) {
        while (true) {
            value = timer.remainingMinutes()
            delay(1_000)
        }
    }
    return stringResource(R.string.timer_remaining, pluralStringResource(R.plurals.time_minutes, minutes, minutes))
}

/** Rounded up, so it never says zero while the timer runs. */
private fun RunningTimer.remainingMinutes(): Int = ((remainingMs() + 59_999) / 60_000).toInt().coerceAtLeast(1)
