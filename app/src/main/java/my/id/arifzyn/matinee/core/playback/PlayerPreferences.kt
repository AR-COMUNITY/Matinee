package my.id.arifzyn.matinee.core.playback

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class PlayerSettings(
    val autoPictureInPicture: Boolean = true,
    val backgroundAudio: Boolean = false,
    /** Percent of the normal size. */
    val subtitleSize: Int = 100,
    /** Distance from the bottom, in percent of the picture height. */
    val subtitlePosition: Int = 8,
    /** Android was asked for the notification permission once. */
    val notificationsAsked: Boolean = false,
)

val SubtitleSizes = 50..200 step 25
val SubtitlePositions = 0..40 step 4

/** Settings that count for every video. */
class PlayerPreferences @Inject constructor(private val store: DataStore<Preferences>) {

    val settings: Flow<PlayerSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences ->
            val default = PlayerSettings()
            PlayerSettings(
                autoPictureInPicture = preferences[AUTO_PIP] ?: default.autoPictureInPicture,
                backgroundAudio = preferences[BACKGROUND_AUDIO] ?: default.backgroundAudio,
                subtitleSize = preferences[SUBTITLE_SIZE] ?: default.subtitleSize,
                subtitlePosition = preferences[SUBTITLE_POSITION] ?: default.subtitlePosition,
                notificationsAsked = preferences[NOTIFICATIONS_ASKED] ?: default.notificationsAsked,
            )
        }
        .distinctUntilChanged()

    suspend fun setAutoPictureInPicture(on: Boolean) = set(AUTO_PIP, on)

    suspend fun setBackgroundAudio(on: Boolean) = set(BACKGROUND_AUDIO, on)

    suspend fun setSubtitleSize(percent: Int) =
        set(SUBTITLE_SIZE, percent.coerceIn(SubtitleSizes.first, SubtitleSizes.last))

    suspend fun setSubtitlePosition(percent: Int) =
        set(SUBTITLE_POSITION, percent.coerceIn(SubtitlePositions.first, SubtitlePositions.last))

    suspend fun setNotificationsAsked() = set(NOTIFICATIONS_ASKED, true)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    private companion object {
        val AUTO_PIP = booleanPreferencesKey("player_auto_pip")
        val BACKGROUND_AUDIO = booleanPreferencesKey("player_background_audio")
        val SUBTITLE_SIZE = intPreferencesKey("subtitle_size")
        val SUBTITLE_POSITION = intPreferencesKey("subtitle_position")
        val NOTIFICATIONS_ASKED = booleanPreferencesKey("notifications_asked")
    }
}
