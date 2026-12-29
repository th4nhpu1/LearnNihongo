package app.learnnihongo.ui.exam

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.exam.ExamNow
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.ExamCatalog
import app.learnnihongo.data.ExamClock
import app.learnnihongo.data.ExamStore
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.RoomProgressRepository
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.study.MovableClock
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.study.bundledJson
import app.learnnihongo.ui.study.settle
import app.learnnihongo.ui.study.until
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/** The real exams, an in-memory database, a fake voice and a clock the test moves. */
class ExamWorld {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    var millis = 0L
    val clock = ExamClock { ExamNow(1_773_144_000_000 + millis, 1_000_000 + millis, 1) }
    val db: ProgressDatabase = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
    val catalog = ExamCatalog.fromAssets(context.assets)
    val store = ExamStore(db, catalog, clock)
    val study = RoomProgressRepository(db, StudyCalendar(MovableClock(), ZoneOffset.UTC))
    val content = ContentRepository(::bundledJson, extraWords = catalog::words)
    val speaker = FakeSpeaker()
    private val collectors = CoroutineScope(Dispatchers.Main)

    fun <T> observe(state: StateFlow<T>): StateFlow<T> {
        collectors.launch { state.collect {} }
        return state
    }

    fun <T> read(block: suspend () -> T): T = runBlocking { block() }

    val n5 get() = read { catalog.exam("n5-1")!! }

    fun session() = read { store.session.first() }

    fun room(saved: SavedStateHandle = SavedStateHandle()) =
        ExamRoomViewModel(catalog, store, speaker, saved) { ZoneOffset.UTC }.also { observe(it.state) }

    fun sessionModel() = ExamSessionViewModel(catalog, store, speaker, tickMillis = 0).also { observe(it.state) }

    fun result(id: Long) = ExamResultViewModel(
        catalog, store, content, study, speaker, SavedStateHandle(), id,
    ) { ZoneOffset.UTC }.also { observe(it.state) }

    /** A finished full exam with the first [right] questions of each section right and one more wrong. */
    fun finished(right: List<Int>, voice: Boolean = true, single: SectionKind? = null): Long = read {
        store.start(n5, single, timed = true, voice = voice, begin = true)
        while (true) {
            val kind = store.session.first()!!.current.kind
            val items = n5.questions(kind)
            val count = right[kind.ordinal]
            store.update { s, now ->
                var next = s.start(now)
                items.take(count).forEach { next = next.answer(it.question.id, it.question.answer, now) }
                items.getOrNull(count)?.question?.let { q ->
                    next = next.answer(q.id, (q.answer + 1) % q.options.size, now).toggleFlag(q.id, now)
                }
                next
            }
            millis += 17 * 60_000
            val change = store.update { s, now -> s.submit(now) }
            if (change.finished != null) return@read change.finished
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }

    fun close() {
        collectors.cancel()
        settle()
        db.close()
    }
}

fun ExamSessionViewModel.question(what: String = "question", predicate: (QuestionUi) -> Boolean = { true }): QuestionUi =
    state.await(what) { it.question?.let(predicate) == true }.question!!

fun ExamSessionViewModel.ui(what: String = "session", predicate: (SessionUi) -> Boolean): SessionUi =
    state.await(what, predicate)

fun <T> kotlinx.coroutines.flow.MutableStateFlow<T?>.next(what: String = "event"): T {
    until(what) { value != null }
    return value!!
}

val StateFlow<UiState<ResultUi>>.ready get() = (value as UiState.Ready).data
