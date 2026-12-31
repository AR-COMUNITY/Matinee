package my.id.arifzyn.matinee.backup

import android.Manifest.permission.READ_MEDIA_VIDEO
import android.app.Application
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.runBlocking
import my.id.arifzyn.matinee.backup.data.BackupFiles
import my.id.arifzyn.matinee.backup.data.BackupFormat
import my.id.arifzyn.matinee.backup.data.BackupReading
import my.id.arifzyn.matinee.backup.data.BackupRepository
import my.id.arifzyn.matinee.backup.data.BackupSummary
import my.id.arifzyn.matinee.backup.data.RestoreResult
import my.id.arifzyn.matinee.core.app.DataStoreModule
import my.id.arifzyn.matinee.core.database.DatabaseModule
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.library.FakeMediaStore
import my.id.arifzyn.matinee.library.FakeMediaStore.Companion.row
import my.id.arifzyn.matinee.library.data.Favorite
import my.id.arifzyn.matinee.library.data.LibraryPreferences
import my.id.arifzyn.matinee.library.data.MediaAccessChecker
import my.id.arifzyn.matinee.library.data.MediaStoreVideos
import my.id.arifzyn.matinee.library.data.VideoRepository
import my.id.arifzyn.matinee.library.data.videoUri
import my.id.arifzyn.matinee.online.data.SavedLink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class BackupTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val mediaStore = FakeMediaStore.install()
    private val database = DatabaseModule.provideDatabase(app)
    private val repository = BackupRepository(database, MediaStoreVideos(app))
    private val place = "content://berkas/cadangan".toUri()
    private val url = "https://contoh.id/a.m3u8?token=RAHASIA"
    private val link = SavedLink(0, "Kuliah", url, SourceType.Hls, mapOf("Referer" to "https://contoh.id/"), 5)

    @After
    fun tearDown() = database.close()

    @Test
    fun comesBackOnAnotherPhone() = runBlocking {
        fill()
        val content = repository.collect().content
        assertEquals(BackupSummary(1, 2, 1), content.summary)
        empty()
        // The same file under another ID, and another file under the old ID.
        mediaStore.show(row(1, "Lain.mp4"), row(50, "Bromo.mp4"))

        assertEquals(RestoreResult(BackupSummary(1, 2, 1), 0), repository.restore(content))

        assertEquals(listOf(50L), database.favorites().list().map { it.videoId })
        assertEquals(setOf(url, videoUri(50).toString()), database.history().list().map { it.id }.toSet())
        assertEquals(20_000L, database.history().position(videoUri(50).toString()))
        val restored = database.savedLinks().list().single()
        assertEquals(link.copy(id = restored.id), restored)
        assertEquals("A second time", RestoreResult(BackupSummary(0, 0, 0), 0), repository.restore(content))
        assertEquals(1, database.savedLinks().list().size)
    }

    @Test
    fun theLaterPositionStays() = runBlocking {
        fill()
        val content = repository.collect().content
        database.history().save(watched(url, SourceType.Hls, position = 99_000, at = 500))
        database.history().save(watched(videoUri(1).toString(), SourceType.Local, position = 1, at = 10))

        assertEquals(1, repository.restore(content).added.history)
        assertEquals(99_000L, database.history().position(url))
        assertEquals(20_000L, database.history().position(videoUri(1).toString()))
    }

    @Test
    fun countsVideosThatAreGone() = runBlocking {
        fill()
        val content = repository.collect().content
        mediaStore.show(row(2, "Lain.mp4"))
        // The history and the favorite are the same file.
        assertEquals(1, repository.collect().leftOut)
        assertEquals(BackupSummary(1, 1, 0), repository.collect().content.summary)
        empty()
        assertEquals(RestoreResult(BackupSummary(1, 1, 0), 1), repository.restore(content))
    }

    @Test
    fun savesAndRestoresWithAPassword() = runBlocking {
        fill()
        val viewModel = viewModel()
        viewModel.startBackup()
        assertEquals(BackupUiState.ChoosePassword(BackupSummary(1, 2, 1), 0), viewModel.settled())
        val out = ByteArrayOutputStream()
        shadowOf(app.contentResolver).registerOutputStream(place, out)
        viewModel.setPassword("sandi panjang")
        viewModel.save(place)
        assertEquals(BackupUiState.Saved(BackupSummary(1, 2, 1)), viewModel.settled())
        assertFalse("RAHASIA" in out.toString())
        empty()

        shadowOf(app.contentResolver).registerInputStream(place, ByteArrayInputStream(out.toByteArray()))
        viewModel.open(place)
        assertEquals(BackupUiState.AskPassword(wasWrong = false), viewModel.settled())
        viewModel.unlock("salah")
        assertEquals(BackupUiState.AskPassword(wasWrong = true), viewModel.settled())
        viewModel.unlock("sandi panjang")
        val review = viewModel.settled() as BackupUiState.Review
        assertTrue(review.needsAccess)
        assertTrue("Nothing changes before the user agrees", database.savedLinks().list().isEmpty())
        shadowOf(app).grantPermissions(READ_MEDIA_VIDEO)
        viewModel.onAccessAnswered()
        assertEquals(
            BackupUiState.Restored(RestoreResult(BackupSummary(1, 2, 1), 0), hasFullAccess = true),
            viewModel.settled(),
        )
    }

    @Test
    fun neverWritesWithoutTheChosenPassword() = runBlocking {
        fill()
        val out = ByteArrayOutputStream()
        shadowOf(app.contentResolver).registerOutputStream(place, out)
        // Android closed the app while the file picker was open, so a new view model gets the answer.
        val viewModel = viewModel()
        viewModel.save(place)
        assertEquals(BackupUiState.Failed(BackupProblem.NotSaved), viewModel.settled())
        assertEquals(0, out.size())
    }

    @Test
    fun reportsAFullDisk() = runBlocking {
        fill()
        shadowOf(app.contentResolver).registerOutputStream(
            place,
            object : OutputStream() {
                override fun write(b: Int) = throw IOException("Full")
            },
        )
        val viewModel = viewModel()
        viewModel.startBackup()
        viewModel.settled()
        viewModel.setPassword(null)
        viewModel.save(place)
        assertEquals(BackupUiState.Failed(BackupProblem.NotSaved), viewModel.settled())
    }

    @Test
    fun explainsOtherFilesAndEmptyData() = runBlocking {
        val viewModel = viewModel()
        viewModel.startBackup()
        assertEquals(BackupUiState.NothingToSave, viewModel.settled())
        for (bytes in listOf(ByteArray(100), ByteArray(11_000_000))) {
            shadowOf(app.contentResolver).registerInputStream(place, ByteArrayInputStream(bytes))
            viewModel.open(place)
            assertEquals(BackupUiState.Failed(BackupProblem.NotABackup), viewModel.settled())
        }
        viewModel.close()
        viewModel.open(null)
        assertEquals(BackupUiState.Closed, viewModel.uiState.value)
    }

    @Test
    fun anUnprotectedFileIsPlainJson() = runBlocking {
        fill()
        val bytes = BackupFormat.write(repository.collect().content, password = null)
        assertTrue(BackupFormat.read(bytes, null) is BackupReading.Content)
    }

    private suspend fun fill() {
        mediaStore.show(row(1, "Bromo.mp4"))
        database.savedLinks().save(link)
        database.history().save(watched(url, SourceType.Hls, position = 5_000, at = 100))
        database.history().save(watched(videoUri(1).toString(), SourceType.Local, position = 20_000, at = 200))
        database.favorites().add(Favorite(1, 3))
    }

    private suspend fun empty() {
        database.savedLinks().list().forEach { database.savedLinks().delete(it) }
        database.history().clear()
        database.favorites().list().forEach { database.favorites().remove(it.videoId) }
    }

    private fun watched(uri: String, type: SourceType, position: Long, at: Long) =
        WatchedVideo(uri, "Judul", uri, type, emptyMap(), position, 60_000, false, at)

    private fun viewModel() = BackupViewModel(
        repository = repository,
        files = BackupFiles(app),
        access = MediaAccessChecker(app),
        libraryPreferences = LibraryPreferences(DataStoreModule.providePreferences(app)),
        videos = VideoRepository(MediaStoreVideos(app)),
    )

    /** Waits until the work is done, while the main thread of the test keeps running. */
    private fun BackupViewModel.settled(): BackupUiState {
        val end = System.nanoTime() + 30_000_000_000
        while (uiState.value == BackupUiState.Working && System.nanoTime() < end) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(5)
        }
        return uiState.value
    }
}
