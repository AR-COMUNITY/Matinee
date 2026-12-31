package my.id.arifzyn.matinee.player.subtitle

import android.text.SpannableStringBuilder
import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi

/**
 * Joins the lines without a place of their own into one, and leaves the place open so the setting
 * decides it. Media3 gives VTT and ASS lines a default place, which would ignore the setting, and
 * draws SRT lines at the same time on top of each other. Lines that the file places stay there.
 */
@OptIn(UnstableApi::class)
internal fun List<Cue>.withFreePlace(): List<Cue> {
    val (free, placed) = partition { it.text != null && it.hasDefaultPlace() }
    if (free.isEmpty()) return this
    val text = SpannableStringBuilder()
    // VTT counts its lines from the bottom: -1 is the lowest.
    free.sortedBy { if (it.lineType == Cue.LINE_TYPE_NUMBER) it.line else 0f }.forEach { cue ->
        if (text.isNotEmpty()) text.append('\n')
        text.append(cue.text)
    }
    val joined = free.first().buildUpon()
        .setText(text)
        .setLine(Cue.DIMEN_UNSET, Cue.TYPE_UNSET)
        .build()
    return placed + joined
}

@OptIn(UnstableApi::class)
private fun Cue.hasDefaultPlace() = when {
    line == Cue.DIMEN_UNSET -> true
    // What the VTT parser fills in. Files rarely count from the bottom themselves.
    lineType == Cue.LINE_TYPE_NUMBER -> line < 0
    // What the ASS parser fills in for the bottom of the picture.
    else -> lineAnchor == Cue.ANCHOR_TYPE_END && line == ASS_BOTTOM
}

private const val ASS_BOTTOM = 1f - 0.05f
