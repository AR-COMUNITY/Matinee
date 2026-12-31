package my.id.arifzyn.matinee.backup

import my.id.arifzyn.matinee.backup.data.BackupContent
import my.id.arifzyn.matinee.backup.data.BackupFavorite
import my.id.arifzyn.matinee.backup.data.BackupFormat
import my.id.arifzyn.matinee.backup.data.BackupReading
import my.id.arifzyn.matinee.backup.data.BackupWatch
import my.id.arifzyn.matinee.backup.data.LocalFile
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.online.data.SavedLink
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupFormatTest {

    private val link = SavedLink(
        name = "Kuliah \"é\" 🎬",
        url = "https://contoh.id/a.m3u8?token=RAHASIA",
        type = SourceType.Hls,
        headers = mapOf("X-Kunci" to "a\\b\"c"),
        dateAddedMs = 5,
    )
    private val file = LocalFile("Bromo.mp4", 412, "Kamera", 9)
    private val online = WatchedVideo("https://contoh.id/b.mp4", "B", "https://contoh.id/b.mp4", SourceType.Mp4, emptyMap(), 7, null, false, 8)
    private val local = WatchedVideo("", "Bromo", "", SourceType.Local, emptyMap(), 70, 900, true, 80)
    private val content = BackupContent(
        createdAtMs = 1_000,
        links = listOf(link),
        history = listOf(BackupWatch(online, null), BackupWatch(local, file)),
        favorites = listOf(BackupFavorite(file, 4)),
    )

    @Test
    fun readsWhatItWrote() {
        check(BackupFormat.write(content, null), null)
        check(BackupFormat.write(content, "sandi panjang é"), "sandi panjang é")
    }

    private fun check(bytes: ByteArray, password: String?) {
        val read = (BackupFormat.read(bytes, password) as BackupReading.Content).content
        assertEquals(1_000, read.createdAtMs)
        assertEquals(listOf(link), read.links)
        assertEquals(listOf(online, local), read.history.map { it.video })
        assertEquals(listOf(null, file), read.history.map { it.file })
        assertEquals(listOf(file to 4L), read.favorites.map { it.file to it.dateAddedMs })
    }

    @Test
    fun aPasswordHidesEverything() {
        val bytes = BackupFormat.write(content, "sandi panjang")
        val text = bytes.decodeToString()
        listOf("RAHASIA", "contoh.id", "Bromo", "X-Kunci", "sandi").forEach { assertFalse(it, it in text) }
        assertEquals(BackupReading.NeedsPassword, BackupFormat.read(bytes, null))
        assertEquals(BackupReading.WrongPassword, BackupFormat.read(bytes, "sandi panjanG"))

        val changed = JSONObject(text)
        val encrypted = changed.getString("encrypted")
        changed.put("encrypted", (if (encrypted[0] == 'A') "B" else "A") + encrypted.drop(1))
        assertEquals(BackupReading.WrongPassword, BackupFormat.read(changed.toString().toByteArray(), "sandi panjang"))
        // Would take hours.
        changed.put("iterations", Int.MAX_VALUE)
        assertEquals(BackupReading.WrongPassword, BackupFormat.read(changed.toString().toByteArray(), "sandi panjang"))
    }

    @Test
    fun refusesOtherFiles() {
        val whole = BackupFormat.write(content, null)
        val others = listOf(
            ByteArray(0),
            ByteArray(500) { it.toByte() },
            "[]".toByteArray(),
            """{"nama":"lain"}""".toByteArray(),
            """{"app":"matinee-backup","version":1}""".toByteArray(),
            whole.copyOf(whole.size / 2),
        )
        others.forEach { assertEquals(BackupReading.NotABackup, BackupFormat.read(it, null)) }
        val newer = JSONObject(whole.decodeToString()).put("version", 2).toString().toByteArray()
        assertEquals(BackupReading.TooNew, BackupFormat.read(newer, null))
    }

    @Test
    fun leavesOutEntriesThatAreNotSafe() {
        val text = BackupFormat.write(content, null).decodeToString()
        fun links(change: (JSONObject) -> Unit): Int {
            val file = JSONObject(text)
            change(file.getJSONObject("content").getJSONArray("links").getJSONObject(0))
            val read = BackupFormat.read(file.toString().toByteArray(), null) as BackupReading.Content
            assertEquals(2, read.content.history.size)
            return read.content.links.size
        }
        assertEquals(1, links {})
        assertEquals(0, links { it.put("url", "file:///data/data/my.id.arifzyn.matinee/databases/matinee.db") })
        assertEquals(0, links { it.put("url", "content://media/external/video/media/1") })
        assertEquals(0, links { it.put("type", "Local") })
        assertEquals(0, links { it.put("headers", JSONObject().put("X", "a\r\nHost: lain")) })
        assertEquals(0, links { it.remove("name") })
        assertTrue(text.contains("RAHASIA"))
    }
}
