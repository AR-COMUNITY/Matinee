package my.id.arifzyn.matinee.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun formatsMinutesAndHours() {
        assertEquals("00:00", formatTime(0))
        assertEquals("12:48", formatTime(768_999))
        assertEquals("59:59", formatTime(3_599_000))
        assertEquals("1:02:03", formatTime(3_723_000))
    }

    @Test
    fun negativeTimeIsZero() {
        assertEquals("00:00", formatTime(-5_000))
    }
}
