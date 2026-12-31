package my.id.arifzyn.matinee.core.database

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import org.json.JSONObject
import my.id.arifzyn.matinee.history.data.HistoryDao
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.library.data.Favorite
import my.id.arifzyn.matinee.library.data.FavoriteDao
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.SavedLinkDao

/** Excluded from backups in backup_rules.xml, because links and headers can contain tokens. */
@Database(
    entities = [SavedLink::class, WatchedVideo::class, Favorite::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ColumnTypeConverters(HeaderConverters::class)
abstract class MatineeDatabase : RoomDatabase() {
    abstract fun savedLinks(): SavedLinkDao
    abstract fun history(): HistoryDao
    abstract fun favorites(): FavoriteDao
}

class HeaderConverters {

    @ColumnTypeConverter
    fun toJson(headers: Map<String, String>): String = JSONObject(headers).toString()

    @ColumnTypeConverter
    fun fromJson(json: String): Map<String, String> {
        val headers = JSONObject(json)
        return headers.keys().asSequence().associateWith(headers::getString)
    }
}
