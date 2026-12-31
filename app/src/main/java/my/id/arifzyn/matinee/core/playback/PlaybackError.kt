package my.id.arifzyn.matinee.core.playback

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi

enum class PlaybackError(val canRetry: Boolean) {
    NoConnection(canRetry = true),
    NotFound(canRetry = true),
    AccessRefused(canRetry = true),
    Unsupported(canRetry = false),
    FileMissing(canRetry = false),
    Unknown(canRetry = true),
}

@OptIn(UnstableApi::class)
internal fun PlaybackException.toPlaybackError(): PlaybackError = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    -> PlaybackError.NoConnection

    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> when (httpStatus()) {
        401, 403 -> PlaybackError.AccessRefused
        404, 410 -> PlaybackError.NotFound
        else -> PlaybackError.Unknown
    }

    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> PlaybackError.FileMissing
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> PlaybackError.AccessRefused

    PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
        // The loader wraps this one, so the type is only left in the message.
        if (cause?.message.orEmpty().contains("SecurityException")) {
            PlaybackError.AccessRefused
        } else {
            PlaybackError.Unknown
        }

    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> PlaybackError.Unsupported

    else -> PlaybackError.Unknown
}

/**
 * A MediaController rebuilds the cause from its class name and message only, so the status code
 * survives nowhere but in the text. PlaybackErrorTest checks this against the real exception.
 */
private fun PlaybackException.httpStatus(): Int? =
    cause?.message?.let { HTTP_STATUS.find(it) }?.groupValues?.get(1)?.toIntOrNull()

private val HTTP_STATUS = Regex("""Response code: (\d{3})""")
