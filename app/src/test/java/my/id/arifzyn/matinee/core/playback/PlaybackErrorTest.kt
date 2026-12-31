package my.id.arifzyn.matinee.core.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class PlaybackErrorTest {

    @Test
    fun httpStatusSurvivesTheTripThroughTheController() {
        assertEquals(PlaybackError.AccessRefused, httpError(401))
        assertEquals(PlaybackError.AccessRefused, httpError(403))
        assertEquals(PlaybackError.NotFound, httpError(404))
        assertEquals(PlaybackError.NotFound, httpError(410))
        assertEquals(PlaybackError.Unknown, httpError(500))
    }

    @Test
    fun mapsOtherErrors() {
        assertEquals(PlaybackError.NoConnection, error(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
        assertEquals(PlaybackError.FileMissing, error(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND))
        assertEquals(PlaybackError.Unsupported, error(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED))
        assertEquals(PlaybackError.Unknown, error(PlaybackException.ERROR_CODE_UNSPECIFIED))
    }

    private fun httpError(status: Int): PlaybackError {
        val spec = DataSpec(Uri.parse("https://example.com/a.mp4"))
        val cause = InvalidResponseCodeException(status, null, null, emptyMap(), spec, ByteArray(0))
        return error(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, cause)
    }

    private fun error(code: Int, cause: Throwable? = null): PlaybackError =
        PlaybackException.fromBundle(PlaybackException("test", cause, code).toBundle()).toPlaybackError()
}
