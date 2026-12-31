package my.id.arifzyn.matinee.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import my.id.arifzyn.matinee.library.data.Favorite

@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Builds the database the way version 0.5.0 left it on the phone. */
    @Test
    fun savedLinksSurviveTheUpdateFromVersion1() = runBlocking {
        val schema = JSONObject(
            File("schemas/my.id.arifzyn.matinee.core.database.MatineeDatabase/1.json").readText(),
        ).getJSONObject("database")
        val file = context.getDatabasePath("matinee.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            val table = schema.getJSONArray("entities").getJSONObject(0)
            old.execSQL(table.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { old.execSQL(setup.getString(it)) }
            old.execSQL(
                "INSERT INTO saved_links (name, url, type, headers, dateAddedMs) " +
                    "VALUES ('Server rumah', 'https://contoh.id/a.m3u8?token=x', 'Hls', '{\"Referer\":\"r\"}', 5)",
            )
            old.version = 1
        }

        val database = DatabaseModule.provideDatabase(context)
        val link = database.savedLinks().all().first().single()
        assertEquals("Server rumah", link.name)
        assertEquals(mapOf("Referer" to "r"), link.headers)
        database.favorites().add(Favorite(3, 1))
        assertEquals(listOf(3L), database.favorites().ids().first())
        assertEquals(0, database.history().all().first().size)
        database.close()
    }
}
