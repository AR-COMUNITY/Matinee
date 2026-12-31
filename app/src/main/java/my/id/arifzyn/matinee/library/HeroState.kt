package my.id.arifzyn.matinee.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

/** Lets the hero scroll away before the list does, and brings it back at the top of the list. */
@Stable
internal class HeroState(initialOffset: Float = 0f) : NestedScrollConnection {

    /** How far the hero has moved up, zero or below. */
    var offset by mutableFloatStateOf(initialOffset)
        private set

    /** Set while measuring. The part of the hero that can disappear. */
    var range by mutableIntStateOf(0)
        private set

    fun onMeasured(newRange: Int) {
        range = newRange
        offset = offset.coerceIn(-newRange.toFloat(), 0f)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0) move(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0) move(available.y) else Offset.Zero

    private fun move(delta: Float): Offset {
        val before = offset
        offset = (before + delta).coerceIn(-range.toFloat(), 0f)
        return Offset(0f, offset - before)
    }

    companion object {
        val Saver = Saver<HeroState, Float>(save = { it.offset }, restore = ::HeroState)
    }
}

@Composable
internal fun rememberHeroState(): HeroState = rememberSaveable(saver = HeroState.Saver) { HeroState() }
