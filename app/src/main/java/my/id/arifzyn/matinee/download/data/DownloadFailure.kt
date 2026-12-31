package my.id.arifzyn.matinee.download.data

import android.system.ErrnoException
import android.system.OsConstants
import androidx.annotation.OptIn
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class DownloadFailure { LinkExpired, NoSpace, Connection, Unknown }

private val ExpiredStatuses = setOf(401, 403, 404, 410)

/** True when the server refuses this link, so waiting does not help. */
@OptIn(UnstableApi::class)
internal fun Throwable.isLinkExpired(): Boolean = causes().any {
    it is HttpDataSource.InvalidContentTypeException ||
        it is HttpDataSource.InvalidResponseCodeException && it.responseCode in ExpiredStatuses
}

@OptIn(UnstableApi::class)
internal fun Throwable.toDownloadFailure(): DownloadFailure = when {
    isLinkExpired() -> DownloadFailure.LinkExpired
    causes().any { it is ErrnoException && it.errno == OsConstants.ENOSPC } -> DownloadFailure.NoSpace
    causes().any { it is HttpDataSource.HttpDataSourceException } -> DownloadFailure.Connection
    else -> DownloadFailure.Unknown
}

private fun Throwable.causes() = generateSequence(this) { it.cause }

/** Why downloads failed. Media3 only remembers that they did. */
class DownloadFailures @Inject constructor(private val store: DataStore<Preferences>) {

    val all: Flow<Map<String, DownloadFailure>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences ->
            preferences.asMap().entries.mapNotNull { (key, value) ->
                val failure = DownloadFailure.entries.find { it.name == value }
                if (key.name.startsWith(PREFIX) && failure != null) key.name.removePrefix(PREFIX) to failure else null
            }.toMap()
        }
        .distinctUntilChanged()

    suspend fun save(id: String, failure: DownloadFailure) {
        store.edit { it[key(id)] = failure.name }
    }

    suspend fun clear(id: String) {
        store.edit { it.remove(key(id)) }
    }

    private fun key(id: String) = stringPreferencesKey(PREFIX + id)

    private companion object {
        const val PREFIX = "download_failure_"
    }
}
