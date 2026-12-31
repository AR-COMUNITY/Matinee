package my.id.arifzyn.matinee.library.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * [videoId] is the MediaStore ID. The row stays when the file is gone, because the video can come
 * back with its memory card. Until then it is simply not listed.
 */
@Entity(tableName = "favorites")
data class Favorite(@PrimaryKey val videoId: Long, val dateAddedMs: Long)
