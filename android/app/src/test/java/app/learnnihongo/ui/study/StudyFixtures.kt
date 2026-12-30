package app.learnnihongo.ui.study

import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.RoomProgressRepository
import app.learnnihongo.ui.UiState
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf

private val folder = File("src/main/assets/content")

fun bundledJson(name: String): String? = File(folder, name).takeIf { it.isFile }?.readText()

val bundled: Content by lazy { ContentLoader(::bundledJson).load() }

class MovableClock(var local: LocalDateTime = LocalDateTime.of(2026, 3, 10, 12, 0)) : Clock() {
    override fun instant(): Instant = local.toInstant(ZoneOffset.UTC)
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
}

/** The real content, an in-memory database and a settings file, under a clock the test moves. */
class StudyWorld {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val clock = MovableClock()
    val calendar = StudyCalendar(clock, ZoneOffset.UTC)
    val db: ProgressDatabase = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
    val study = RoomProgressRepository(db, calendar)
    val content = ContentRepository(::bundledJson)
    private val scope = CoroutineScope(Dispatchers.IO)
    private val file = File.createTempFile("settings", ".preferences_pb").also { it.delete() }
    val settings = SettingsStore(PreferenceDataStoreFactory.create(scope = scope) { file })
    private val collectors = CoroutineScope(Dispatchers.Main)

    fun <T> observe(state: StateFlow<T>): StateFlow<T> {
        collectors.launch { state.collect {} }
        return state
    }

    fun <T> read(block: suspend () -> T): T = runBlocking { block() }

    fun close() {
        collectors.cancel()
        // Past the stop timeout of the models' state flows, so no query is left running on the closed database.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(6))
        settle()
        scope.cancel()
        db.close()
        file.delete()
    }
}

/** Runs the main looper until [done]; the database answers on other threads. */
fun until(what: String = "condition", done: () -> Boolean) {
    val end = System.currentTimeMillis() + 10_000
    while (true) {
        shadowOf(Looper.getMainLooper()).idle()
        if (done()) return
        check(System.currentTimeMillis() < end) { "timed out waiting for $what" }
        Thread.sleep(5)
    }
}

/** Lets anything already started finish. */
fun settle() {
    repeat(40) {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(5)
    }
}

fun <T> StateFlow<UiState<T>>.await(what: String = "state", predicate: (T) -> Boolean = { true }): T {
    until("$what, last was $value") { (value as? UiState.Ready)?.data?.let(predicate) == true }
    return (value as UiState.Ready).data
}

suspend fun <T> kotlinx.coroutines.flow.Flow<T>.now(): T = first()
