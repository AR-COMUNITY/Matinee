package my.id.arifzyn.matinee.online

import org.junit.Assert.assertEquals
import org.junit.Test
import my.id.arifzyn.matinee.online.data.HeaderProblem
import my.id.arifzyn.matinee.online.data.HeadersCheck
import my.id.arifzyn.matinee.online.data.checkHeaders

class StreamHeadersTest {

    @Test
    fun trimsAndSkipsEmptyPairs() {
        val check = checkHeaders(listOf("Referer" to " https://a.id/ ", "" to " ")) as HeadersCheck.Valid
        assertEquals(mapOf("Referer" to "https://a.id/"), check.headers)
    }

    @Test
    fun refusesWhatAndroidCannotSend() {
        assertEquals(HeaderProblem.Incomplete, problem("X-Kunci" to ""))
        assertEquals(HeaderProblem.Incomplete, problem("" to "nilai"))
        assertEquals(HeaderProblem.InvalidName, problem("X Kunci" to "a"))
        assertEquals(HeaderProblem.InvalidName, problem("X:" to "a"))
        assertEquals(HeaderProblem.InvalidValue, problem("X-Kunci" to "a\nB: c"))
        assertEquals(HeaderProblem.InvalidValue, problem("X-Kunci" to "é"))
        assertEquals(HeaderProblem.Duplicate, problem("Referer" to "a", "referer" to "b"))
    }

    private fun problem(vararg pairs: Pair<String, String>) =
        (checkHeaders(pairs.toList()) as HeadersCheck.Invalid).problem
}
