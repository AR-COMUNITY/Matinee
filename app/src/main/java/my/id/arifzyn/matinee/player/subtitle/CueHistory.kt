package my.id.arifzyn.matinee.player.subtitle

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import my.id.arifzyn.matinee.core.playback.SubtitleTiming

/**
 * Remembers when [player] showed which lines, so they can be shown again a little later. After a
 * jump the lines from before the new position are unknown.
 */
@OptIn(UnstableApi::class)
internal class CueHistory(private val player: Player) : Player.Listener {

    private class Entry(val positionMs: Long, val cues: List<Cue>)

    private val entries = ArrayDeque<Entry>()

    init {
        record(player.currentCues.cues)
    }

    /** What the player showed [delayMs] before its position. */
    fun cues(delayMs: Long): List<Cue> {
        val position = player.currentPosition - delayMs
        return entries.lastOrNull { it.positionMs <= position }?.cues.orEmpty()
    }

    override fun onCues(cueGroup: CueGroup) = record(cueGroup.cues)

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        // Media3 corrects the position of live streams without loading the lines again.
        if (reason != Player.DISCONTINUITY_REASON_INTERNAL) entries.clear()
    }

    private fun record(cues: List<Cue>) {
        val position = player.currentPosition
        entries += Entry(position, cues)
        // The newest entry that is too old still counts until the next one begins.
        while (entries.size > 1 && entries[1].positionMs < position - SubtitleTiming.LIMIT_MS) entries.removeFirst()
    }
}
