package my.id.arifzyn.matinee.player

import androidx.media3.common.text.Cue
import java.io.File
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.player.subtitle.parseSubtitle
import my.id.arifzyn.matinee.player.subtitle.subtitleBeside
import my.id.arifzyn.matinee.player.subtitle.withFreePlace

@RunWith(RobolectricTestRunner::class)
class SubtitleFileTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val srt = "1\r\n00:00:01,000 --> 00:00:02,500\r\nKafé pagi\r\n\r\n2\r\n00:00:04,000 --> 00:00:05,000\r\nDua\r\n"

    @Test
    fun readsSrtInCommonEncodings() {
        val encodings = listOf(
            srt.toByteArray(),
            ("\uFEFF" + srt).toByteArray(),
            srt.toByteArray(Charset.forName("windows-1252")),
            ("\uFEFF" + srt).toByteArray(Charsets.UTF_16LE),
            ("\uFEFF" + srt).toByteArray(Charsets.UTF_16BE),
        )
        encodings.forEach { bytes ->
            assertNull(textAt(bytes, 500))
            assertEquals("Kafé pagi", textAt(bytes, 1_000))
            assertNull(textAt(bytes, 3_000))
            assertEquals("Dua", textAt(bytes, 4_500))
        }
    }

    @Test
    fun readsVttAndAss() {
        val vtt = "WEBVTT\n\n00:01.000 --> 00:02.000\nHalo\n"
        assertEquals("Halo", textAt(vtt.toByteArray(), 1_500))

        val ass = """
            [Script Info]
            ScriptType: v4.00+

            [V4+ Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, Alignment
            Style: Default,Arial,20,&H00FFFFFF,2

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,{\\i1}Halo{\\i0} semua
        """.trimIndent()
        assertEquals("Halo semua", textAt(ass.toByteArray(), 1_500))
    }

    @Test
    fun theSettingPlacesLinesWithoutAPlace() {
        val vtt = "WEBVTT\n\n00:01.000 --> 00:02.000\nSatu\n\n00:01.000 --> 00:02.000\nDua\n\n" +
            "00:01.000 --> 00:02.000 line:10%\nAtas\n"
        val cues = checkNotNull(parseSubtitle("a", vtt.toByteArray())).cuesAt(1_500).withFreePlace()

        assertEquals(listOf("Atas", "Dua\nSatu"), cues.map { it.text.toString() })
        assertEquals(0.1f, cues.first().line)
        assertEquals(Cue.DIMEN_UNSET, cues.last().line)

        val ass = "[Script Info]\nPlayResX: 100\nPlayResY: 100\n\n" +
            "[V4+ Styles]\nFormat: Name, Alignment\nStyle: Default,2\n\n" +
            "[Events]\nFormat: Start, End, Style, Text\n" +
            "Dialogue: 0:00:01.00,0:00:02.00,Default,Bawah\n" +
            "Dialogue: 0:00:01.00,0:00:02.00,Default,{\\pos(50,20)}Tetap\n"
        val placed = checkNotNull(parseSubtitle("a", ass.toByteArray())).cuesAt(1_500).withFreePlace()
        assertEquals(mapOf("Tetap" to 0.2f, "Bawah" to Cue.DIMEN_UNSET), placed.associate { it.text.toString() to it.line })
    }

    @Test
    fun refusesOtherFiles() {
        assertNull(parseSubtitle("a.srt", "bukan subtitle".toByteArray()))
        assertNull(parseSubtitle("a.srt", ByteArray(0)))
        assertNull(parseSubtitle("a.srt", ByteArray(5_000) { it.toByte() }))
        assertNull(parseSubtitle("a.vtt", "WEBVTT\n".toByteArray()))
    }

    @Test
    fun findsTheFileNextToTheVideo() {
        val video = folder.newFile("Film.mp4")
        assertNull(subtitleBeside(video))
        folder.newFile("Film 2.srt")
        folder.newFile("Film.txt")
        assertNull(subtitleBeside(video))
        val language = folder.newFile("film.id.srt")
        assertEquals(language, subtitleBeside(video))
        val exact: File = folder.newFile("Film.srt")
        assertEquals(exact, subtitleBeside(video))
    }

    private fun textAt(bytes: ByteArray, positionMs: Long): String? =
        parseSubtitle("a", bytes)?.cuesAt(positionMs)?.firstOrNull()?.text?.toString()
}
