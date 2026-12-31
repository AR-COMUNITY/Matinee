package my.id.arifzyn.matinee.library.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Query("SELECT videoId FROM favorites")
    fun ids(): Flow<List<Long>>

    @Query("SELECT * FROM favorites")
    suspend fun list(): List<Favorite>

    @Upsert
    suspend fun add(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE videoId = :videoId")
    suspend fun remove(videoId: Long)
}
