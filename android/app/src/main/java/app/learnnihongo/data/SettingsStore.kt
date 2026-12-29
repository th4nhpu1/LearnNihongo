package app.learnnihongo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class Settings(
    val alwaysShowFurigana: Boolean = false,
    /** Null follows the system's animation setting. */
    val reduceMotion: Boolean? = null,
    val setupDone: Boolean = false,
    /** The learner refused the microphone and it has not been granted since. */
    val microphoneRefused: Boolean = false,
)

/** Settings. A file that cannot be read gives the defaults; a change that cannot be written is dropped. */
class SettingsStore(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map {
            Settings(
                alwaysShowFurigana = it[FURIGANA] ?: false,
                reduceMotion = it[REDUCE_MOTION],
                setupDone = it[SETUP_DONE] ?: false,
                microphoneRefused = it[MICROPHONE_REFUSED] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun setAlwaysShowFurigana(value: Boolean) = edit { it[FURIGANA] = value }

    suspend fun setReduceMotion(value: Boolean?) = edit {
        if (value == null) it.remove(REDUCE_MOTION) else it[REDUCE_MOTION] = value
    }

    suspend fun setSetupDone(value: Boolean) = edit { it[SETUP_DONE] = value }

    suspend fun setMicrophoneRefused(value: Boolean) = edit { it[MICROPHONE_REFUSED] = value }

    private suspend fun edit(change: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            store.edit { change(it) }
        } catch (_: IOException) {
            // Nothing to do: the settings flow keeps showing what is really saved.
        }
    }

    companion object {
        private val FURIGANA = booleanPreferencesKey("always_show_furigana")
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val SETUP_DONE = booleanPreferencesKey("setup_done")
        private val MICROPHONE_REFUSED = booleanPreferencesKey("microphone_refused")

        /** Create once per process. */
        fun open(context: Context): SettingsStore = SettingsStore(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.applicationContext.preferencesDataStoreFile("settings") },
            ),
        )
    }
}
