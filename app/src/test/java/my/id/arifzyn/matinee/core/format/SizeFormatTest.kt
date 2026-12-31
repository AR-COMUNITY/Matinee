package my.id.arifzyn.matinee.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class SizeFormatTest {

    @Test
    fun usesIndonesianDecimals() {
        assertEquals("0 B", formatSize(0))
        assertEquals("1,5 KB", formatSize(1_500))
        assertEquals("412 MB", formatSize(412_000_000))
        assertEquals("1,2 GB", formatSize(1_200_000_000))
        assertEquals("24 GB", formatSize(24_300_000_000))
    }
}
