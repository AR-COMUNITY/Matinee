package my.id.arifzyn.matinee.core.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi

data class QualityOption(
    val id: String,
    /** The short side of the picture, so 1080 also for a vertical video. Null when unknown. */
    val lines: Int?,
    val bitrate: Int?,
)

data class AudioOption(val id: String, val label: String?, val language: String?, val channels: Int?)

data class SubtitleOption(val id: String, val label: String?, val language: String?, val format: String?)

/** What the current video offers. Only tracks this phone can play are listed. */
data class TrackOptions(
    val qualities: List<QualityOption> = emptyList(),
    /** Null while the quality follows the connection. */
    val selectedQuality: String? = null,
    val audio: List<AudioOption> = emptyList(),
    val selectedAudio: String? = null,
    val subtitles: List<SubtitleOption> = emptyList(),
    val selectedSubtitle: String? = null,
)

/** One row of a list: some tracks of one group that belong together. */
private class Choice(val group: Tracks.Group, val tracks: List<Int>, val id: String) {
    val format: Format get() = group.getTrackFormat(tracks.first())
    val isSelected: Boolean get() = tracks.any(group::isTrackSelected)
}

@OptIn(UnstableApi::class)
internal fun Player.toTrackOptions(): TrackOptions {
    val qualities = choices(C.TRACK_TYPE_VIDEO)
    val audio = choices(C.TRACK_TYPE_AUDIO)
    val subtitles = choices(C.TRACK_TYPE_TEXT)
    val overrides = trackSelectionParameters.overrides
    return TrackOptions(
        qualities = qualities
            .map { QualityOption(it.id, it.format.lines(), it.format.bitrate.takeIf { rate -> rate > 0 }) }
            .sortedWith(compareByDescending<QualityOption> { it.lines ?: 0 }.thenByDescending { it.bitrate ?: 0 }),
        selectedQuality = qualities
            .find { overrides[it.group.mediaTrackGroup]?.trackIndices == it.tracks }?.id,
        audio = audio.map {
            AudioOption(it.id, it.format.label, it.format.knownLanguage(), it.format.channelCount.takeIf { n -> n > 0 })
        },
        selectedAudio = audio.find { it.isSelected }?.id,
        subtitles = subtitles.map {
            SubtitleOption(it.id, it.format.label, it.format.knownLanguage(), it.format.subtitleFormat())
        },
        selectedSubtitle = subtitles.find { it.isSelected }?.id,
    )
}

/** Null goes back to following the connection. */
internal fun Player.selectQuality(id: String?) {
    val choice = choices(C.TRACK_TYPE_VIDEO).find { it.id == id }
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        .apply { choice?.let { addOverride(it.toOverride()) } }
        .build()
}

internal fun Player.selectAudio(id: String) {
    val choice = choices(C.TRACK_TYPE_AUDIO).find { it.id == id } ?: return
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setOverrideForType(choice.toOverride())
        .build()
}

/** Null turns subtitles off, also for the next videos in the queue. */
internal fun Player.selectSubtitle(id: String?) {
    val choice = choices(C.TRACK_TYPE_TEXT).find { it.id == id }
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, choice == null)
        .apply { choice?.let { addOverride(it.toOverride()) } }
        .build()
}

/** Lets the player choose everything itself, as for a video that was just opened. */
internal fun Player.resetTrackChoices() {
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .clearOverrides()
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        .build()
}

/**
 * Tracks that look the same to the user become one choice. The player can then still switch
 * between their bitrates.
 */
@OptIn(UnstableApi::class)
private fun Player.choices(type: @C.TrackType Int): List<Choice> =
    currentTracks.groups.withIndex().filter { it.value.type == type }.flatMap { (groupIndex, group) ->
        (0 until group.length)
            .filter { group.isTrackSupported(it) && !group.getTrackFormat(it).isUndeclaredCaption() }
            .groupBy { group.getTrackFormat(it).sameChoiceKey(type) }
            .map { (key, tracks) -> Choice(group, tracks, "$groupIndex:$key") }
    }

@OptIn(UnstableApi::class)
private fun Format.sameChoiceKey(type: @C.TrackType Int): Any? = when (type) {
    C.TRACK_TYPE_VIDEO -> lines() ?: bitrate
    C.TRACK_TYPE_AUDIO -> Triple(language, label, channelCount)
    else -> Triple(language, label, id)
}

private fun Choice.toOverride() = TrackSelectionOverride(group.mediaTrackGroup, tracks)

private fun Format.lines(): Int? = minOf(width, height).takeIf { it > 0 }

private fun Format.knownLanguage(): String? =
    language?.takeIf { it != C.LANGUAGE_UNDETERMINED }?.let { MacroLanguages[it] ?: it }

/** Media3 writes Indonesian as "ms-ind", which Android would show as Malay. The same goes for these. */
private val MacroLanguages = mapOf(
    "ms-ind" to "id",
    "ar-arb" to "ar",
    "zh-cmn" to "zh",
    "no-nob" to "nb",
    "no-nno" to "nn",
    "hbs-srp" to "sr",
    "hbs-hrv" to "hr",
    "hbs-bos" to "bs",
    "ak-twi" to "tw",
)

/** The player reports a possible caption track for every HLS stream, even when there is none. */
@OptIn(UnstableApi::class)
private fun Format.isUndeclaredCaption() =
    originalMimeType() == MimeTypes.APPLICATION_CEA608 && language == null && label == null

@OptIn(UnstableApi::class)
private fun Format.subtitleFormat(): String? = when (originalMimeType()) {
    MimeTypes.APPLICATION_SUBRIP -> "SRT"
    MimeTypes.TEXT_VTT, MimeTypes.APPLICATION_MP4VTT -> "VTT"
    MimeTypes.TEXT_SSA -> "ASS"
    else -> null
}

/** Media3 converts subtitles while loading, and keeps their original type in the codecs. */
@OptIn(UnstableApi::class)
private fun Format.originalMimeType() =
    if (sampleMimeType == MimeTypes.APPLICATION_MEDIA3_CUES) codecs else sampleMimeType
