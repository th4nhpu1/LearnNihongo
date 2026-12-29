package app.learnnihongo.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.room.withTransaction
import app.learnnihongo.core.exam.Exam
import app.learnnihongo.core.exam.ExamAttempt
import app.learnnihongo.core.exam.ExamNow
import app.learnnihongo.core.exam.ExamPhase
import app.learnnihongo.core.exam.ExamSession
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.exam.result
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.data.db.ExamSessionRow
import app.learnnihongo.data.db.ExamTakenRow
import app.learnnihongo.data.db.ProgressDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

fun interface ExamClock {
    fun now(): ExamNow
}

class AndroidExamClock(private val context: Context) : ExamClock {
    override fun now() = ExamNow(
        wall = System.currentTimeMillis(),
        elapsed = SystemClock.elapsedRealtime(),
        boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )
}

data class SavedAttempt(val id: Long, val attempt: ExamAttempt)

/** What a change left: the running exam, or the id of the attempt it was saved as. */
data class ExamChange(val session: ExamSession?, val finished: Long? = null)

/**
 * The running exam and the history. Each change reads, applies and writes in one transaction; the change
 * that closes the last section moves the exam into the history.
 */
class ExamStore(
    private val db: ProgressDatabase,
    private val catalog: ExamCatalog,
    val clock: ExamClock,
) {
    private val dao = db.examDao()
    private val json = Json { ignoreUnknownKeys = true }

    val session: Flow<ExamSession?> = dao.sessionChanges().map { it?.let(::decodeSession) }.distinctUntilChanged()

    /** Newest first. */
    val attempts: Flow<List<SavedAttempt>> = dao.attemptChanges().map { rows -> rows.mapNotNull(::decode) }

    /** Ids of the sets that were started. */
    val taken: Flow<Set<String>> = dao.takenChanges().map { it.toSet() }

    suspend fun attempt(id: Long): SavedAttempt? = dao.attempt(id)?.let(::decode)

    /**
     * Starts an exam and replaces a running one. With [begin] the first section's clock starts at once;
     * without it the exam waits on the break screen.
     */
    suspend fun start(exam: Exam, single: SectionKind?, timed: Boolean, voice: Boolean, begin: Boolean): ExamSession =
        db.withTransaction {
            val repeat = dao.timesTaken(exam.id) > 0
            var session = ExamSession.create(exam, single, timed, repeat, voice)
            if (begin) session = session.start(clock.now())
            dao.insert(ExamTakenRow(exam.id))
            save(session)
            session
        }

    suspend fun update(change: (ExamSession, ExamNow) -> ExamSession): ExamChange {
        // Read the files before the transaction, not inside it.
        catalog.exams()
        return db.withTransaction {
            val old = dao.session()?.let(::decodeSession) ?: return@withTransaction ExamChange(null)
            val exam = catalog.exam(old.examId)
            if (exam == null) {
                dao.deleteSession()
                return@withTransaction ExamChange(null)
            }
            val new = change(old, clock.now())
            when {
                // One section that was left out is nothing to keep.
                new.phase == ExamPhase.FINISHED && new.sections.all { it.leftOut } -> {
                    dao.deleteSession()
                    ExamChange(null)
                }
                new.phase == ExamPhase.FINISHED -> {
                    val result = new.result(exam, clock.now().wall)
                    val id = dao.insert(
                        ExamAttemptRow(result.examId, result.finishedAt, json.encodeToString(ExamAttempt.serializer(), result)),
                    )
                    dao.deleteSession()
                    ExamChange(null, id)
                }
                else -> {
                    if (new != old) save(new)
                    ExamChange(new)
                }
            }
        }
    }

    /** "Bỏ bài thi": nothing goes into the history; the set stays taken. */
    suspend fun abandon() = dao.deleteSession()

    private suspend fun save(session: ExamSession) =
        dao.put(ExamSessionRow(json.encodeToString(ExamSession.serializer(), session)))

    // A row that cannot be read is skipped rather than crashing the room.
    private fun decodeSession(row: ExamSessionRow): ExamSession? =
        runCatching { json.decodeFromString(ExamSession.serializer(), row.json) }.getOrNull()

    private fun decode(row: ExamAttemptRow): SavedAttempt? =
        runCatching { SavedAttempt(row.id, json.decodeFromString(ExamAttempt.serializer(), row.json)) }.getOrNull()
}
