package my.id.arifzyn.matinee.download.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DownloadPreferences @Inject constructor(private val store: DataStore<Preferences>) {

    /** On until the user turns it off. */
    val wifiOnly: Flow<Boolean> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[WIFI_ONLY] ?: true }
        .distinctUntilChanged()

    suspend fun setWifiOnly(on: Boolean) {
        store.edit { it[WIFI_ONLY] = on }
    }

    private companion object {
        val WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
    }
}
