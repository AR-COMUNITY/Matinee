package my.id.arifzyn.matinee.backup

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import my.id.arifzyn.matinee.backup.data.BackupSummary
import my.id.arifzyn.matinee.backup.data.RestoreResult
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupDialogsTest {

    @get:Rule
    val rule = createComposeRule()

    private val passwords = mutableListOf<String?>()
    private val summary = BackupSummary(3, 40, 5)

    @Test
    fun asksForThePasswordTwice() {
        show(BackupUiState.ChoosePassword(summary, leftOut = 2))
        rule.onNodeWithText("3 link, 40 riwayat, 5 favorit").assertExists()
        rule.onNodeWithText("2 video tidak ikut", substring = true).assertExists()
        rule.onNodeWithText("Tanpa sandi", substring = true).assertExists()

        rule.onNodeWithContentDescription("Sandi (boleh kosong)").performTextInput("pendek")
        rule.onNodeWithText("Pilih lokasi").performClick()
        rule.onNodeWithText("Kedua sandi belum sama.").assertExists()
        rule.onNodeWithContentDescription("Ulangi sandi").performTextInput("pendek")
        rule.onNodeWithText("Pilih lokasi").performClick()
        rule.onNodeWithText("Pakai minimal 8 karakter.").assertExists()
        assertEquals(emptyList<String?>(), passwords)

        rule.onNodeWithContentDescription("Sandi (boleh kosong)").performTextInput("sekali")
        rule.onNodeWithContentDescription("Ulangi sandi").performTextInput("sekali")
        rule.onNodeWithText("Pilih lokasi").performClick()
        assertEquals(1, passwords.size)
        assertEquals(12, passwords.single()?.length)
    }

    @Test
    fun thePasswordIsOptional() {
        show(BackupUiState.ChoosePassword(summary, leftOut = 0))
        rule.onNodeWithText("Pilih lokasi").performClick()
        assertEquals(listOf<String?>(null), passwords)
    }

    @Test
    fun explainsAWrongPassword() {
        show(BackupUiState.AskPassword(wasWrong = true))
        rule.onNodeWithText("Sandi salah, atau file ini rusak.").assertExists()
        rule.onNodeWithText("Buka").assertIsNotEnabled()
    }

    @Test
    fun saysWhichVideosAreMissing() {
        show(BackupUiState.Restored(RestoreResult(BackupSummary(0, 0, 0), 4), hasFullAccess = false))
        rule.onNodeWithText("Tidak ada data baru yang ditambahkan.").assertExists()
        rule.onNodeWithText("4 video tidak ditemukan di HP ini.").assertExists()
        rule.onNodeWithText("Beri akses", substring = true).assertExists()
    }

    private fun show(uiState: BackupUiState) = rule.setContent {
        MatineeTheme { BackupDialogs(uiState, BackupActions(onPassword = { passwords += it })) }
    }
}
