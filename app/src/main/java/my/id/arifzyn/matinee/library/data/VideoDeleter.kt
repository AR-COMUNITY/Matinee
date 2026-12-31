package my.id.arifzyn.matinee.library.data

import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DeleteResult {
    data object Deleted : DeleteResult
    data object Failed : DeleteResult

    /** Android 9 and below. Ask for the storage permission, then delete again. */
    data object NeedsPermission : DeleteResult

    /** Show the system dialog. With [deleteAfterwards] it only gives permission to delete. */
    class NeedsConsent(val dialog: IntentSender, val deleteAfterwards: Boolean) : DeleteResult
}

class VideoDeleter @Inject constructor(@param:ApplicationContext private val context: Context) {

    suspend fun delete(uri: Uri): DeleteResult = withContext(Dispatchers.IO) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> DeleteResult.NeedsConsent(
                dialog = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri)).intentSender,
                deleteAfterwards = false,
            )
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !canWrite() -> DeleteResult.NeedsPermission
            else -> deleteNow(uri)
        }
    }

    private fun deleteNow(uri: Uri): DeleteResult = try {
        val deleted = context.contentResolver.delete(uri, null, null)
        if (deleted > 0) DeleteResult.Deleted else DeleteResult.Failed
    } catch (e: SecurityException) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
            DeleteResult.NeedsConsent(e.userAction.actionIntent.intentSender, deleteAfterwards = true)
        } else {
            DeleteResult.Failed
        }
    }

    private fun canWrite() = ContextCompat.checkSelfPermission(context, WRITE_EXTERNAL_STORAGE) ==
        PackageManager.PERMISSION_GRANTED

    companion object {
        /** From Android 11 the system asks for confirmation. Before that the app has to. */
        val systemConfirms: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }
}
