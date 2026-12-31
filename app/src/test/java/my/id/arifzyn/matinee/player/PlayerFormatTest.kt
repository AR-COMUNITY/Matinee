package my.id.arifzyn.matinee.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import my.id.arifzyn.matinee.core.components.languageName
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerFormatTest {

    @Test
    fun speeds() {
        assertEquals(listOf("0,5x", "1x", "1,25x", "2x"), listOf(0.5f, 1f, 1.25f, 2f).map(::formatSpeed))
    }

    @Test
    fun languages() {
        assertEquals("Indonesia", languageName("id"))
        assertEquals("Inggris", languageName("en-US"))
        assertEquals(null, languageName(null))
    }

    @Test
    fun smallWindowStaysWithinTheLimits() {
        assertEquals(1.7777f, (16 / 9f).toPipRatio().toFloat(), 0.001f)
        assertTrue(4f.toPipRatio().toFloat() <= 2.39f)
        assertTrue(0.2f.toPipRatio().toFloat() >= 1 / 2.39f)
    }
}
