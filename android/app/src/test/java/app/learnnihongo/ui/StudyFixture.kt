package app.learnnihongo.ui

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.Settings
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.RoomProgressRepository
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeSoundEffects
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.setup.SetupDeps
import app.learnnihongo.ui.study.settle
import java.io.File
import java.time.Duration
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf

/** The bundled content, a real database in memory and fake device services. */
class StudyFixture(voice: VoiceState = VoiceState.READY, recognition: RecognizerStatus = RecognizerStatus.READY) {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
    val calendar = StudyCalendar(Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC), ZoneOffset.UTC)
    val study = RoomProgressRepository(db, calendar)
    val repository = ContentRepository({ name -> File("src/main/assets/content/$name").takeIf { it.exists() }?.readText() })
    val content: Content = runBlocking { repository.content().getOrThrow() }
    val speaker = FakeSpeaker(voice)
    val recognizer = FakeRecognizer(recognition)
    val settings = MutableStateFlow(Settings())
    val availability = FakeAvailability()
    val sfx = FakeSoundEffects()
    val deps = StudyDeps(repository, study, settings, speaker, availability, sfx)
    val setupDone = MutableStateFlow(false)
    val setup = SetupDeps(speaker, repository, { recognizer }, setupDone) { setupDone.value = true }

    /** Screen models are never cleared here, so their database work is let go before the database is. */
    fun close() {
        // Past the stop timeout of the models' state flows.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))
        settle()
        db.close()
    }
}

/** Collects [flow] and pumps the main looper until [ready] holds. */
fun <T> awaitState(flow: StateFlow<T>, ready: (T) -> Boolean = { it !is UiState.Loading }): T {
    val scope = CoroutineScope(Dispatchers.Unconfined)
    scope.launch { flow.collect {} }
    try {
        repeat(1000) {
            shadowOf(Looper.getMainLooper()).idle()
            if (ready(flow.value)) return flow.value
            Thread.sleep(5)
        }
        error("state never arrived: ${flow.value}")
    } finally {
        scope.cancel()
    }
}

fun awaitUntil(what: String, ready: () -> Boolean) {
    repeat(1000) {
        shadowOf(Looper.getMainLooper()).idle()
        if (ready()) return
        Thread.sleep(5)
    }
    error("never: $what")
}

@Suppress("UNCHECKED_CAST")
fun <T> awaitReady(flow: StateFlow<UiState<T>>, ready: (T) -> Boolean = { true }): T =
    (awaitState(flow) { it is UiState.Ready && ready(it.data) } as UiState.Ready<T>).data
