package app.learnnihongo.data.backup

import android.net.Uri
import androidx.room.withTransaction
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ExamCatalog
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.db.ProgressDatabase
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Written before a restore touches anything, so that a killed app can finish or forget it. */
@Serializable
private data class Pending(val token: String, val settings: BackupSettings, val keepSafety: Boolean)

/**
 * Export, restore and undo (UC13). The tables are replaced in one transaction. The settings live in another
 * file, so a journal carries them: the transaction also leaves a token in the database, and [recover] writes
 * the settings only if that token is there.
 */
class BackupStore(
    private val db: ProgressDatabase,
    private val settings: SettingsStore,
    private val files: BackupFiles,
    /** A private folder for the safety copy and the journal. */
    private val directory: File,
    private val exams: ExamCatalog,
    private val calendar: StudyCalendar,
    private val clock: Clock = Clock.systemUTC(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val dao = db.backupDao()
    private val mutex = Mutex()
    private val safety = File(directory, "undo.json")
    private val next = File(directory, "undo.new")
    private val journal = File(directory, "pending.json")

    private val undoable = MutableStateFlow(safetyDate())

    /** When the safety copy was taken, which is when the last restore ran; null when there is none. */
    val canUndo: StateFlow<Long?> = undoable

    /** Every change of the saved tables. */
    val data: Flow<BackupData> = db.invalidationTracker.createFlow(*TABLES).map { snapshot() }

    /** True if the app was closed during a restore; [recover] has to run. */
    val interrupted: Boolean get() = journal.exists()

    /** All tables as of one moment, with the settings. */
    suspend fun snapshot(): BackupData {
        val saved = settings.settings.first().forBackup()
        return db.withTransaction { tables(saved) }
    }

    private suspend fun tables(saved: BackupSettings) = BackupData(
        dao.lessons(), dao.parts(), dao.cards(), dao.sessions(), dao.queue(), dao.log(), dao.reviewDays(),
        dao.exercises(), dao.comprehensions(), dao.answers(), dao.tapped(), dao.writing(), dao.phrases(),
        dao.lastOpened(), dao.attempts(), dao.taken(), saved,
    )

    /** False when the file could not be written; the backup date is then left as it was. */
    suspend fun export(target: Uri): Boolean = mutex.withLock {
        val bytes = BackupFormat.encode(snapshot(), clock.millis())
        val written = withContext(io) {
            try {
                files.write(target, bytes)
                true
            } catch (_: CannotOpen) {
                // Nothing was written: the file may be an older backup that must stay.
                false
            } catch (_: Exception) {
                // Best effort: not every location lets the file be removed.
                runCatching { files.delete(target) }
                false
            }
        }
        if (written) settings.setLastBackup(calendar.today())
        written
    }

    /** Reads and checks a file. It changes nothing. */
    suspend fun read(source: Uri): ReadResult {
        val known = exams.exams()
        return withContext(io) {
            val bytes = try {
                files.read(source, BackupFormat.MAX_BYTES)
            } catch (_: Exception) {
                return@withContext ReadResult.Rejected(Rejection.UNREADABLE)
            }
            BackupFormat.read(bytes, known)
        }
    }

    /**
     * Replaces progress and settings with the backup, after saving a safety copy of what they are now.
     * False when it failed; everything is then as before.
     */
    suspend fun restore(document: BackupDocument): Boolean = mutex.withLock { apply(document.data, true) }

    /** Puts the safety copy of the last restore back. */
    suspend fun undo(): Boolean = mutex.withLock {
        val known = exams.exams()
        val bytes = withContext(io) { runCatching { safety.readBytes() }.getOrNull() } ?: return@withLock false
        val result = BackupFormat.read(bytes, known) as? ReadResult.Ready ?: return@withLock false
        apply(result.document.data, false)
    }

    private suspend fun apply(data: BackupData, keepSafety: Boolean): Boolean {
        val before = snapshot()
        val token = UUID.randomUUID().toString()
        // Once started it must not be cancelled between the database and the settings.
        return withContext(NonCancellable) {
            var committed = false
            try {
                if (keepSafety) write(next, BackupFormat.encode(before, clock.millis()))
                val pending = Pending(token, data.settings, keepSafety)
                write(journal, Json.encodeToString(Pending.serializer(), pending).toByteArray())
                db.withTransaction {
                    replaceTables(data)
                    mark(token)
                    beforeCommit()
                }
                committed = true
                afterCommit()
                settings.replace(data.settings)
                finish(keepSafety)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (committed) db.withTransaction { replaceTables(before) }
                journal.delete()
                next.delete()
                false
            }
        }
    }

    /** At the start of the app: finishes a restore whose tables were replaced, and forgets any other. */
    suspend fun recover() = mutex.withLock {
        if (!journal.exists()) return@withLock
        val pending = runCatching { Json.decodeFromString(Pending.serializer(), journal.readText()) }.getOrNull()
        if (pending != null && marked() == pending.token) {
            try {
                settings.replace(pending.settings)
            } catch (_: IOException) {
                return@withLock // Tried again at the next start.
            }
            finish(pending.keepSafety)
        } else {
            journal.delete()
            next.delete()
        }
    }

    private fun finish(keepSafety: Boolean) {
        if (keepSafety) {
            if (next.exists()) move(next, safety)
        } else {
            safety.delete()
            next.delete()
        }
        journal.delete()
        undoable.value = safetyDate()
    }

    private fun safetyDate(): Long? = safety.takeIf { it.exists() }?.lastModified()

    private suspend fun replaceTables(data: BackupData) {
        dao.deleteExamSession()
        dao.deleteLessons(); dao.insertLessons(data.lessons)
        dao.deleteParts(); dao.insertParts(data.parts)
        dao.deleteCards(); dao.insertCards(data.cards)
        dao.deleteSessions(); dao.insertSessions(data.sessions)
        dao.deleteQueue(); dao.insertQueue(data.queue)
        dao.deleteLog(); dao.insertLog(data.log)
        dao.deleteReviewDays(); dao.insertReviewDays(data.reviewDays)
        dao.deleteExercises(); dao.insertExercises(data.exercises)
        dao.deleteComprehensions(); dao.insertComprehensions(data.comprehensions)
        dao.deleteAnswers(); dao.insertAnswers(data.answers)
        dao.deleteTapped(); dao.insertTapped(data.tapped)
        dao.deleteWriting(); dao.insertWriting(data.writing)
        dao.deletePhrases(); dao.insertPhrases(data.phrases)
        dao.deleteLastOpened(); dao.insertLastOpened(data.lastOpened)
        dao.deleteAttempts(); dao.insertAttempts(data.attempts)
        dao.deleteTaken(); dao.insertTaken(data.taken)
    }

    // A table of its own, outside Room's entities: it needs no migration and no backup.
    private fun mark(token: String) {
        val database = db.openHelper.writableDatabase
        database.execSQL("CREATE TABLE IF NOT EXISTS restore_marker (token TEXT NOT NULL)")
        database.execSQL("DELETE FROM restore_marker")
        database.execSQL("INSERT INTO restore_marker (token) VALUES (?)", arrayOf<Any>(token))
    }

    private suspend fun marked(): String? = db.withTransaction {
        val database = db.openHelper.writableDatabase
        database.execSQL("CREATE TABLE IF NOT EXISTS restore_marker (token TEXT NOT NULL)")
        database.query("SELECT token FROM restore_marker").use { if (it.moveToFirst()) it.getString(0) else null }
    }

    private fun write(file: File, bytes: ByteArray) {
        directory.mkdirs()
        val temporary = File(directory, file.name + ".tmp")
        FileOutputStream(temporary).use {
            it.write(bytes)
            it.fd.sync()
        }
        move(temporary, file)
    }

    private fun move(from: File, to: File) {
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    /** For tests: a failure just before the tables are committed, and just after. */
    internal var beforeCommit: () -> Unit = {}
    internal var afterCommit: () -> Unit = {}

    private companion object {
        val TABLES = arrayOf(
            "lesson_progress", "part_progress", "review_card", "review_session", "review_queue", "review_log",
            "review_day", "exercise_question", "comprehension", "comprehension_answer", "tapped_word",
            "writing_result", "speaking_phrase", "last_opened", "exam_attempt", "exam_taken",
        )
    }
}
