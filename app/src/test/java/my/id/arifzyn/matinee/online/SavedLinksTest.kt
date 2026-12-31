package my.id.arifzyn.matinee.online

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.core.database.DatabaseModule
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.online.data.SavedLink

@RunWith(RobolectricTestRunner::class)
class SavedLinksTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun linksSurviveARestart() = runBlocking {
        val link = SavedLink(
            id = 7,
            name = "Server rumah",
            url = "https://contoh.id/index.m3u8?token=x",
            type = SourceType.Hls,
            headers = mapOf("Referer" to "https://contoh.id/", "X-Kunci" to "\"a\\b\""),
            dateAddedMs = 5,
        )
        val first = DatabaseModule.provideDatabase(context)
        first.savedLinks().save(link)
        first.close()

        val second = DatabaseModule.provideDatabase(context)
        assertEquals(listOf(link), second.savedLinks().all().first())
        second.savedLinks().save(link.copy(name = "Baru"))
        assertEquals(listOf("Baru"), second.savedLinks().all().first().map { it.name })
        second.close()
    }
}
