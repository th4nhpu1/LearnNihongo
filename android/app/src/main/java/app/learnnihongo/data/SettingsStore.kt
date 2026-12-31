package app.learnnihongo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import app.learnnihongo.data.backup.BackupSettings
import app.learnnihongo.device.Speed
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class Settings(
    val alwaysShowFurigana: Boolean = false,
    /** The sounds for right, wrong, next and finished. */
    val soundEffects: Boolean = true,
    /** Null follows the system's animation setting. */
    val reduceMotion: Boolean? = null,
    val setupDone: Boolean = false,
    /** The learner refused the microphone and it has not been granted since. */
    val microphoneRefused: Boolean = false,
    /** What the speaker buttons use that do not name a speed. The exam always reads at normal speed. */
    val speechSpeed: Speed = Speed.NORMAL,
    val reminderOn: Boolean = false,
    /** Local time of the reminder, in minutes after midnight. */
    val reminderMinutes: Int = DEFAULT_REMINDER_MINUTES,
    val cardsPerSession: Int = DEFAULT_CARDS,
    /** When a backup was last written. It describes this phone, so a backup does not carry it. */
    val lastBackup: LocalDate? = null,
) {
    companion object {
        const val DEFAULT_REMINDER_MINUTES = 20 * 60
        const val DEFAULT_CARDS = 50
        const val CARDS_STEP = 10
        val CARDS = 10..200
        val MINUTES = 0 until 24 * 60
    }
}

/** Settings. A file that cannot be read gives the defaults; a change that cannot be written is dropped. */
class SettingsStore(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map {
            Settings(
                alwaysShowFurigana = it[FURIGANA] ?: false,
                soundEffects = it[SOUND_EFFECTS] ?: true,
                reduceMotion = it[REDUCE_MOTION],
                setupDone = it[SETUP_DONE] ?: false,
                microphoneRefused = it[MICROPHONE_REFUSED] ?: false,
                speechSpeed = Speed.entries.firstOrNull { speed -> speed.name == it[SPEECH_SPEED] } ?: Speed.NORMAL,
                reminderOn = it[REMINDER_ON] ?: false,
                reminderMinutes = (it[REMINDER_MINUTES] ?: Settings.DEFAULT_REMINDER_MINUTES)
                    .coerceIn(Settings.MINUTES),
                cardsPerSession = (it[CARDS_PER_SESSION] ?: Settings.DEFAULT_CARDS).coerceIn(Settings.CARDS),
                lastBackup = it[LAST_BACKUP]?.let(LocalDate::ofEpochDay),
            )
        }
        .distinctUntilChanged()

    suspend fun setAlwaysShowFurigana(value: Boolean) = edit { it[FURIGANA] = value }

    suspend fun setSoundEffects(value: Boolean) = edit { it[SOUND_EFFECTS] = value }

    suspend fun setReduceMotion(value: Boolean?) = edit {
        if (value == null) it.remove(REDUCE_MOTION) else it[REDUCE_MOTION] = value
    }

    suspend fun setSetupDone(value: Boolean) = edit { it[SETUP_DONE] = value }

    suspend fun setMicrophoneRefused(value: Boolean) = edit { it[MICROPHONE_REFUSED] = value }

    suspend fun setSpeechSpeed(value: Speed) = edit { it[SPEECH_SPEED] = value.name }

    suspend fun setReminderOn(value: Boolean) = edit { it[REMINDER_ON] = value }

    suspend fun setReminderMinutes(value: Int) = edit { it[REMINDER_MINUTES] = value.coerceIn(Settings.MINUTES) }

    suspend fun setCardsPerSession(value: Int) = edit { it[CARDS_PER_SESSION] = value.coerceIn(Settings.CARDS) }

    /** Adds in the same write as it reads, so that two quick taps both count. */
    suspend fun addCardsPerSession(by: Int) = edit {
        val cards = it[CARDS_PER_SESSION] ?: Settings.DEFAULT_CARDS
        it[CARDS_PER_SESSION] = (cards + by).coerceIn(Settings.CARDS)
    }

    suspend fun setLastBackup(day: LocalDate) = edit { it[LAST_BACKUP] = day.toEpochDay() }

    /** A restore: all of them in one write, and a failure is passed on to the caller. */
    suspend fun replace(value: BackupSettings) {
        store.edit {
            it[FURIGANA] = value.alwaysShowFurigana
            it[SOUND_EFFECTS] = value.soundEffects
            val motion = value.reduceMotion
            if (motion == null) it.remove(REDUCE_MOTION) else it[REDUCE_MOTION] = motion
            it[SPEECH_SPEED] = value.speechSpeed.name
            it[REMINDER_ON] = value.reminderOn
            it[REMINDER_MINUTES] = value.reminderMinutes
            it[CARDS_PER_SESSION] = value.cardsPerSession
        }
    }

    private suspend fun edit(change: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            store.edit { change(it) }
        } catch (_: IOException) {
            // Nothing to do: the settings flow keeps showing what is really saved.
        }
    }

    companion object {
        private val FURIGANA = booleanPreferencesKey("always_show_furigana")
        private val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val SETUP_DONE = booleanPreferencesKey("setup_done")
        private val MICROPHONE_REFUSED = booleanPreferencesKey("microphone_refused")

        private val SPEECH_SPEED = stringPreferencesKey("speech_speed")
        private val REMINDER_ON = booleanPreferencesKey("reminder_on")
        private val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        private val CARDS_PER_SESSION = intPreferencesKey("cards_per_session")
        private val LAST_BACKUP = longPreferencesKey("last_backup_day")

        /** Create once per process. */
        fun open(context: Context): SettingsStore = SettingsStore(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.applicationContext.preferencesDataStoreFile("settings") },
            ),
        )
    }
}
