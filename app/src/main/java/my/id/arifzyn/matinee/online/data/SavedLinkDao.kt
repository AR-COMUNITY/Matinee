package my.id.arifzyn.matinee.online.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLinkDao {

    @Query("SELECT * FROM saved_links ORDER BY dateAddedMs DESC, id DESC")
    fun all(): Flow<List<SavedLink>>

    @Query("SELECT * FROM saved_links ORDER BY dateAddedMs, id")
    suspend fun list(): List<SavedLink>

    /** Adds a link, or replaces the one with the same ID. */
    @Upsert
    suspend fun save(link: SavedLink)

    @Delete
    suspend fun delete(link: SavedLink)
}
