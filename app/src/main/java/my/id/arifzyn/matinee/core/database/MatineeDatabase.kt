package my.id.arifzyn.matinee.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import org.json.JSONObject
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.SavedLinkDao

/** Excluded from backups in backup_rules.xml, because links and headers can contain tokens. */
@Database(entities = [SavedLink::class], version = 1)
@ColumnTypeConverters(HeaderConverters::class)
abstract class MatineeDatabase : RoomDatabase() {
    abstract fun savedLinks(): SavedLinkDao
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
