package my.id.arifzyn.matinee.history.data

/** Watching a few seconds is only a look, and a very short video is quickly watched again. */
private const val MIN_POSITION_MS = 5_000L
private const val MIN_DURATION_MS = 60_000L

/** The last part of a video is usually credits. It grows with the video, within limits. */
private const val END_SHARE = 0.05
private const val MIN_END_MS = 5_000L
private const val MAX_END_MS = 120_000L

internal fun isFinished(positionMs: Long, durationMs: Long): Boolean =
    durationMs - positionMs <= (durationMs * END_SHARE).toLong().coerceIn(MIN_END_MS, MAX_END_MS)

/** The place to continue from, or zero when the video should start from the beginning. */
internal fun resumePosition(positionMs: Long, durationMs: Long?): Long = when {
    durationMs == null || durationMs < MIN_DURATION_MS -> 0
    positionMs < MIN_POSITION_MS || isFinished(positionMs, durationMs) -> 0
    else -> positionMs
}
