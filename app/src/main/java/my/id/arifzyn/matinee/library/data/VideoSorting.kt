package my.id.arifzyn.matinee.library.data

import java.text.Collator
import java.util.Locale

enum class SortField { Date, Name, Size, Duration }

data class SortOrder(val field: SortField = SortField.Date, val descending: Boolean = true)

/** Videos without a known duration always go last, in both directions. */
fun List<Video>.sortedBy(order: SortOrder): List<Video> {
    val ascending: Comparator<Video> = when (order.field) {
        SortField.Date -> compareBy { it.dateAddedSeconds }
        SortField.Name -> {
            val collator = nameCollator()
            // Collation keys make comparing long lists much cheaper.
            val keys = associate { it.id to collator.getCollationKey(it.title) }
            compareBy { keys.getValue(it.id) }
        }
        SortField.Size -> compareBy { it.sizeBytes }
        SortField.Duration -> compareBy { it.durationMs }
    }
    val directed = if (order.descending) ascending.reversed() else ascending
    val complete = when (order.field) {
        SortField.Duration -> compareBy<Video> { it.durationMs == null }.then(directed)
        else -> directed
    }
    return sortedWith(complete.thenByDescending { it.id })
}

fun List<Video>.matching(query: String): List<Video> {
    val words = query.trim().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return this
    return filter { video -> words.all { video.fileName.contains(it, ignoreCase = true) } }
}

/** Folders by name. Each one shows its newest video as the cover. */
fun List<Video>.groupedByFolder(): List<VideoFolder> {
    val collator = nameCollator()
    return groupBy { it.folderId }
        .map { (id, videos) ->
            VideoFolder(
                id = id,
                name = videos.first().folderName,
                videoCount = videos.size,
                cover = videos.maxBy { it.dateAddedSeconds },
            )
        }
        .sortedWith(compareBy<VideoFolder, String>(collator::compare) { it.name }.thenBy { it.id })
}

private fun nameCollator() = Collator.getInstance(Locale.forLanguageTag("id-ID")).apply {
    strength = Collator.SECONDARY
}
