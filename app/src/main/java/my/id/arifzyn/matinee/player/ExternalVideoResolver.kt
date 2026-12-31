package my.id.arifzyn.matinee.player

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.SourceType

/** Turns the URI from an "open with" action into something the player can open. */
class ExternalVideoResolver @Inject constructor(@param:ApplicationContext private val context: Context) {

    suspend fun resolve(uri: Uri) = PlayableItem(
        id = uri.toString(),
        title = withContext(Dispatchers.IO) { displayName(uri) }
            ?: context.getString(R.string.player_untitled),
        uri = uri,
        sourceType = SourceType.Local,
    )

    private fun displayName(uri: Uri): String? = try {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
    } catch (_: RuntimeException) {
        // Other apps' providers can throw anything. The name is only cosmetic.
        null
    }
}
