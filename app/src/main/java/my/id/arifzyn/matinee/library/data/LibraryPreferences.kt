package my.id.arifzyn.matinee.library.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class LibraryPreferences @Inject constructor(private val store: DataStore<Preferences>) {

    private val data = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val sortOrder: Flow<SortOrder> = data.map { preferences ->
        val default = SortOrder()
        SortOrder(
            field = SortField.entries.find { it.name == preferences[SORT_FIELD] } ?: default.field,
            descending = preferences[SORT_DESCENDING] ?: default.descending,
        )
    }.distinctUntilChanged()

    suspend fun setSortOrder(order: SortOrder) {
        store.edit {
            it[SORT_FIELD] = order.field.name
            it[SORT_DESCENDING] = order.descending
        }
    }

    /** True once the user has refused at least once. Android then stops asking after the next no. */
    suspend fun wasAccessRefused(): Boolean = data.first()[ACCESS_REFUSED] ?: false

    suspend fun setAccessRefused() {
        store.edit { it[ACCESS_REFUSED] = true }
    }

    private companion object {
        val SORT_FIELD = stringPreferencesKey("library_sort_field")
        val SORT_DESCENDING = booleanPreferencesKey("library_sort_descending")
        val ACCESS_REFUSED = booleanPreferencesKey("library_access_refused")
    }
}
