package my.id.arifzyn.matinee.library.data

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

enum class MediaAccess {
    Full,

    /** Android 14 and above: only the videos the user picked. */
    Partial,
    None,
}

class MediaAccessChecker @Inject constructor(@param:ApplicationContext private val context: Context) {

    fun current(): MediaAccess = when {
        isGranted(readPermission) -> MediaAccess.Full
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            isGranted(READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.Partial
        else -> MediaAccess.None
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        /** The permission that opens the whole library on this Android version. */
        val readPermission: String
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                READ_MEDIA_VIDEO
            } else {
                READ_EXTERNAL_STORAGE
            }

        /** Asking for both lets Android 14 and above offer the choice between all and some videos. */
        val permissionsToRequest: Array<String>
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                arrayOf(READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED)
            } else {
                arrayOf(readPermission)
            }
    }
}
