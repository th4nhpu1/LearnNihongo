package app.learnnihongo.data

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs on Robolectric so that DataStore replaces its file as it does on a phone; without an Android version it falls back
 * to File.renameTo, which on Windows cannot overwrite with some JDKs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun open(file: File, job: Job) =
        SettingsStore(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file })

    @Test
    fun settingsSurviveReopening() = runBlocking {
        val file = File(folder.root, "settings.preferences_pb")
        val first = Job()
        val store = open(file, first)
        assertEquals(Settings(), store.settings.first())
        assertEquals(true, store.settings.first().soundEffects)
        store.setAlwaysShowFurigana(true)
        store.setSoundEffects(false)
        store.setReduceMotion(false)
        store.setSetupDone(true)
        store.setMicrophoneRefused(true)
        first.cancelAndJoin()

        val second = Job()
        val again = open(file, second)
        assertEquals(
            Settings(
                alwaysShowFurigana = true,
                soundEffects = false,
                reduceMotion = false,
                setupDone = true,
                microphoneRefused = true,
            ),
            again.settings.first(),
        )
        again.setReduceMotion(null)
        assertEquals(null, again.settings.first().reduceMotion)
        second.cancelAndJoin()
    }
}
