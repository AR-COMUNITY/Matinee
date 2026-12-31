package my.id.arifzyn.matinee.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import my.id.arifzyn.matinee.core.playback.QualityOption
import my.id.arifzyn.matinee.core.playback.TrackOptions
import my.id.arifzyn.matinee.download.data.defaultChoice
import my.id.arifzyn.matinee.download.data.hasSpaceFor
import my.id.arifzyn.matinee.download.data.isProtectedFile
import my.id.arifzyn.matinee.download.data.isProtectedKey

class DownloadRulesTest {

    @Test
    fun plainKeysAreAllowedAndDrmKeysAreNot() {
        assertFalse(isProtectedKey("""#EXT-X-KEY:METHOD=AES-128,URI="https://contoh.id/k",IV=0x1"""))
        assertFalse(isProtectedKey("""#EXT-X-KEY:METHOD=AES-128,URI="k",KEYFORMAT="identity""""))
        assertFalse(isProtectedKey("#EXT-X-KEY:METHOD=NONE"))
        assertFalse(isProtectedKey("#EXT-X-VERSION:3"))
        assertTrue(isProtectedKey("""#EXT-X-KEY:METHOD=SAMPLE-AES,URI="skd://x",KEYFORMAT="com.apple.streamingkeydelivery""""))
        assertTrue(isProtectedKey("""#EXT-X-SESSION-KEY:METHOD=SAMPLE-AES-CTR,URI="data:x""""))
        assertTrue(isProtectedKey("""#EXT-X-KEY:METHOD=AES-128,URI="x",KEYFORMAT="com.contoh.drm""""))
    }

    @Test
    fun protectedFilesAreRecognizedFromTheirStart() {
        assertTrue(isProtectedFile("....ftypisom....moov....pssh....".toByteArray()))
        assertFalse(isProtectedFile(checkNotNull(javaClass.getResource("/media/clip.mp4")).readBytes()))
    }

    @Test
    fun someSpaceStaysFree() {
        assertTrue(hasSpaceFor(size = 1_000_000_000, free = 1_200_000_000))
        assertFalse(hasSpaceFor(size = 1_000_000_000, free = 1_199_999_999))
        assertTrue("An unknown size is allowed", hasSpaceFor(size = null, free = 200_000_000))
        assertFalse(hasSpaceFor(size = null, free = 100_000_000))
    }

    @Test
    fun startsWithFullHdAtMost() {
        fun chosen(vararg lines: Int) =
            TrackOptions(qualities = lines.map { QualityOption("$it", it, null) }).defaultChoice().quality
        assertEquals("1080", chosen(2160, 1080, 720))
        assertEquals("720", chosen(720, 480))
        assertEquals("2160", chosen(2160))
        assertEquals(null, chosen())
    }
}
