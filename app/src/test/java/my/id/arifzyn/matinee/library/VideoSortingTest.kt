package my.id.arifzyn.matinee.library

import org.junit.Assert.assertEquals
import org.junit.Test
import my.id.arifzyn.matinee.library.data.SortField
import my.id.arifzyn.matinee.library.data.SortOrder
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.groupedByFolder
import my.id.arifzyn.matinee.library.data.matching
import my.id.arifzyn.matinee.library.data.sortedBy

class VideoSortingTest {

    private val videos = listOf(
        video(1, "banjir.mp4", folder = "Download", size = 300, duration = 5_000, date = 20),
        video(2, "Ápel.mkv", folder = "Kamera", size = 100, duration = null, date = 30),
        video(3, "Cincin.mp4", folder = "Download", size = 200, duration = 9_000, date = 10),
    )

    @Test
    fun newestFirstByDefault() {
        assertEquals(listOf(2L, 1L, 3L), videos.sortedBy(SortOrder()).ids())
    }

    @Test
    fun sortsInBothDirections() {
        assertEquals(listOf(3L, 1L, 2L), videos.sortedBy(SortOrder(SortField.Date, false)).ids())
        assertEquals(listOf(2L, 3L, 1L), videos.sortedBy(SortOrder(SortField.Size, false)).ids())
        assertEquals(listOf(1L, 3L, 2L), videos.sortedBy(SortOrder(SortField.Size, true)).ids())
    }

    @Test
    fun namesIgnoreCaseAndAccents() {
        assertEquals(listOf(2L, 1L, 3L), videos.sortedBy(SortOrder(SortField.Name, false)).ids())
        assertEquals(listOf(3L, 1L, 2L), videos.sortedBy(SortOrder(SortField.Name, true)).ids())
    }

    @Test
    fun unknownDurationIsAlwaysLast() {
        assertEquals(listOf(1L, 3L, 2L), videos.sortedBy(SortOrder(SortField.Duration, false)).ids())
        assertEquals(listOf(3L, 1L, 2L), videos.sortedBy(SortOrder(SortField.Duration, true)).ids())
    }

    @Test
    fun searchMatchesEveryWordInAnyOrder() {
        val list = listOf(video(1, "Liburan Bandung 2025.mp4"), video(2, "Bandung malam.mp4"))
        assertEquals(listOf(1L, 2L), list.matching("  ").ids())
        assertEquals(listOf(1L, 2L), list.matching("BANDUNG").ids())
        assertEquals(listOf(1L), list.matching("2025 liburan").ids())
        assertEquals(emptyList<Long>(), list.matching("jakarta").ids())
    }

    @Test
    fun groupsFoldersByName() {
        val folders = videos.groupedByFolder()
        assertEquals(listOf("Download", "Kamera"), folders.map { it.name })
        assertEquals(listOf(2, 1), folders.map { it.videoCount })
        assertEquals("The newest video is the cover", 1L, folders.first().cover.id)
    }

    @Test
    fun foldersWithTheSameNameStaySeparate() {
        val list = listOf(
            video(1).copy(folderId = "a", folderName = "Video"),
            video(2).copy(folderId = "b", folderName = "Video"),
        )
        assertEquals(2, list.groupedByFolder().size)
    }

    private fun List<Video>.ids() = map { it.id }
}
