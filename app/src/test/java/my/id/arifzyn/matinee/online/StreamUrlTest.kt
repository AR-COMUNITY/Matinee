package my.id.arifzyn.matinee.online

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.online.data.StreamUrl
import my.id.arifzyn.matinee.online.data.UrlCheck
import my.id.arifzyn.matinee.online.data.UrlProblem
import my.id.arifzyn.matinee.online.data.checkUrl
import my.id.arifzyn.matinee.online.data.firstLink
import my.id.arifzyn.matinee.online.data.suggestedName
import my.id.arifzyn.matinee.online.data.typeFromPath

class StreamUrlTest {

    @Test
    fun acceptsHttpAndHttps() {
        assertEquals("https://contoh.id/a.mp4", valid("  https://contoh.id/a.mp4 \n").full)
        assertEquals("http://192.168.1.5:8080/a.mp4", valid("HTTP://192.168.1.5:8080/a.mp4").full)
        assertEquals("contoh.id/a.mp4", valid("https://user:pass@contoh.id/a.mp4?token=x#t").address)
        valid("http://[::1]:80/a.mp4")
        valid("https://contoh.id?video=a|b")
    }

    @Test
    fun explainsWhatIsWrong() {
        assertEquals(UrlProblem.Empty, problem("   "))
        assertEquals(UrlProblem.HasSpaces, problem("https://contoh.id/video saya.mp4"))
        assertEquals(UrlProblem.NotHttp, problem("contoh.id/a.mp4"))
        assertEquals(UrlProblem.NotHttp, problem("ftp://contoh.id/a.mp4"))
        assertEquals(UrlProblem.NotHttp, problem("file:///sdcard/a.mp4"))
        assertEquals(UrlProblem.NotHttp, problem("javascript:alert(1)"))
        assertEquals(UrlProblem.NoHost, problem("https:///a.mp4"))
        assertEquals(UrlProblem.NoHost, problem("https://contoh.id:99999/a.mp4"))
    }

    @Test
    fun detectsTheTypeFromThePathOnly() {
        val query = "?token=" + "a.mp4&x=".repeat(200)
        assertEquals(SourceType.Hls, type("https://contoh.id/live/index.m3u8$query"))
        assertEquals(SourceType.Hls, type("https://contoh.id/film.mp4/MASTER.M3U8"))
        assertEquals(SourceType.Hls, type("https://contoh.id/a.m3u8;sesi=1"))
        assertEquals(SourceType.Mp4, type("https://contoh.id/film.mp4?next=index.m3u8"))
        assertEquals(SourceType.Mp4, type("https://contoh.id/film.mp4#bagian.m3u8"))
        assertEquals(null, type("https://contoh.id/watch?file=index.m3u8"))
        assertEquals(null, type("https://mp4"))
    }

    @Test
    fun suggestsAName() {
        assertEquals("Liburan Bali+1", valid("https://contoh.id/Liburan%20Bali+1.mp4?x=1").suggestedName())
        assertEquals("contoh.id", valid("https://www.contoh.id/live/index.m3u8").suggestedName())
        assertEquals("contoh.id", valid("https://contoh.id").suggestedName())
        assertEquals("100%zz", valid("https://contoh.id/100%zz.mp4").suggestedName())
    }

    @Test
    fun findsTheFirstLinkInText() {
        assertEquals("https://a.id/x.mp4?t=1", firstLink("Lihat ini: https://a.id/x.mp4?t=1, lalu http://b.id"))
        assertEquals("https://a.id/x", firstLink("(https://a.id/x)."))
        assertEquals("https://a.id/x_(1)", firstLink("https://a.id/x_(1)"))
        assertEquals(null, firstLink("tidak ada link di sini"))
    }

    @Test
    fun theLinkStaysOutOfLogs() {
        assertFalse("rahasia" in valid("https://contoh.id/a.mp4?token=rahasia").toString())
    }

    private fun valid(text: String): StreamUrl = (checkUrl(text) as UrlCheck.Valid).url
    private fun problem(text: String) = (checkUrl(text) as UrlCheck.Invalid).problem
    private fun type(text: String) = valid(text).typeFromPath()
}
