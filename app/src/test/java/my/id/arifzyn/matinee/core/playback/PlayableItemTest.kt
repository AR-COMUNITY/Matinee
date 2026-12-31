package my.id.arifzyn.matinee.core.playback

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayableItemTest {

    private val item = PlayableItem(
        id = "1",
        title = "Judul",
        uri = Uri.parse("https://example.com/a.m3u8?token=secret"),
        sourceType = SourceType.Hls,
        headers = mapOf("Referer" to "https://example.com"),
        startPositionMs = 1_234,
    )

    @Test
    fun survivesABundle() {
        assertEquals(item, item.toBundle().toPlayableItem())
    }

    @Test
    fun incompleteBundleIsRejected() {
        assertNull(item.toBundle().apply { remove("uri") }.toPlayableItem())
    }

    @Test
    fun textFormHidesTheLinkAndHeaders() {
        assertFalse(item.toString().contains("secret"))
        assertFalse(item.toString().contains("example.com"))
    }
}
