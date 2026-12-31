package my.id.arifzyn.matinee.online.data

import androidx.core.net.toUri
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType

@Entity(tableName = "saved_links")
data class SavedLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val type: SourceType,
    val headers: Map<String, String>,
    val dateAddedMs: Long,
) {
    // Links and headers can contain tokens, so the generated toString must never reach a log.
    override fun toString() = "SavedLink(id=$id, type=$type)"
}

fun SavedLink.toPlayableItem() = onlineItem(name, url, type, headers)

fun onlineItem(title: String, url: String, type: SourceType, headers: Map<String, String>) =
    PlayableItem(id = url, title = title, uri = url.toUri(), sourceType = type, headers = headers)
