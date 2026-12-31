package my.id.arifzyn.matinee.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import my.id.arifzyn.matinee.history.data.isFinished
import my.id.arifzyn.matinee.history.data.resumePosition

class ResumeRulesTest {

    private val minute = 60_000L

    @Test
    fun continuesInTheMiddle() {
        assertEquals(12 * minute, resumePosition(12 * minute, 32 * minute))
    }

    @Test
    fun startsOverWhenThereIsNothingToContinue() {
        assertEquals("Only a look", 0L, resumePosition(4_000, 32 * minute))
        assertEquals("Very short", 0L, resumePosition(30_000, 59_000))
        assertEquals("Live", 0L, resumePosition(5 * minute, null))
        assertEquals("Finished", 0L, resumePosition(31 * minute, 32 * minute))
    }

    @Test
    fun theEndGrowsWithTheVideoWithinLimits() {
        assertFalse(isFinished(50_000, minute))
        assertTrue(isFinished(55_000, minute))
        assertFalse(isFinished(115 * minute, 120 * minute))
        assertTrue(isFinished(118 * minute, 120 * minute))
    }
}
