package my.id.arifzyn.matinee.history.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Query("SELECT * FROM history ORDER BY watchedAtMs DESC")
    fun all(): Flow<List<WatchedVideo>>

    @Query("SELECT * FROM history")
    suspend fun list(): List<WatchedVideo>

    /** Videos that can be continued, the latest first. */
    @Query("SELECT * FROM history WHERE positionMs > 0 ORDER BY watchedAtMs DESC LIMIT :limit")
    fun unfinished(limit: Int): Flow<List<WatchedVideo>>

    @Query("SELECT positionMs FROM history WHERE id = :id")
    suspend fun position(id: String): Long?

    @Upsert
    suspend fun save(video: WatchedVideo)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM history")
    suspend fun clear()
}
