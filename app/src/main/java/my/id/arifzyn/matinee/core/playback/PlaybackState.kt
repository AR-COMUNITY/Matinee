package my.id.arifzyn.matinee.core.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util

enum class PlaybackStatus { Idle, Loading, Ready, Ended, Error }

data class PlaybackState(
    val status: PlaybackStatus = PlaybackStatus.Idle,
    /** The [PlayableItem.id] that is loaded. */
    val itemId: String? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    /** Frames are advancing right now. */
    val isPlaying: Boolean = false,
    /** Playing, or about to once loading ends. Decides between the play and pause icon. */
    val playRequested: Boolean = false,
    val positionMs: Long = 0,
    val bufferedPositionMs: Long = 0,
    /** Null while unknown, and for live streams without a rewind window. */
    val durationMs: Long? = null,
    val isLive: Boolean = false,
    val isSeekable: Boolean = false,
    /** Width divided by height, or null until the video size is known. */
    val videoAspectRatio: Float? = null,
    val speed: Float = 1f,
    val error: PlaybackError? = null,
)

@OptIn(UnstableApi::class)
internal fun Player.toPlaybackState(): PlaybackState {
    val error = playerError?.toPlaybackError()
        // Audio would play over a black picture, so a video that cannot be decoded is an error.
        ?: PlaybackError.Unsupported.takeIf { hasUnsupportedVideo() }
    val size = videoSize
    return PlaybackState(
        status = when {
            error != null -> PlaybackStatus.Error
            playbackState == Player.STATE_BUFFERING -> PlaybackStatus.Loading
            playbackState == Player.STATE_READY -> PlaybackStatus.Ready
            playbackState == Player.STATE_ENDED -> PlaybackStatus.Ended
            else -> PlaybackStatus.Idle
        },
        itemId = currentMediaItem?.mediaId,
        hasPrevious = hasPreviousMediaItem(),
        hasNext = hasNextMediaItem(),
        isPlaying = isPlaying,
        playRequested = !Util.shouldShowPlayButton(this),
        positionMs = currentPosition.coerceAtLeast(0),
        bufferedPositionMs = bufferedPosition.coerceAtLeast(0),
        durationMs = duration.takeIf { it != C.TIME_UNSET && it > 0 },
        isLive = isCurrentMediaItemLive,
        isSeekable = isCurrentMediaItemSeekable,
        videoAspectRatio = if (size.width > 0 && size.height > 0) {
            size.width * size.pixelWidthHeightRatio / size.height
        } else {
            null
        },
        speed = playbackParameters.speed,
        error = error,
    )
}

@OptIn(UnstableApi::class)
internal fun Player.hasUnsupportedVideo(): Boolean =
    currentTracks.containsType(C.TRACK_TYPE_VIDEO) &&
        !currentTracks.isTypeSupported(C.TRACK_TYPE_VIDEO, /* allowExceedsCapabilities = */ true)
