package app.learnnihongo.data.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.exam.ExamAttempt
import app.learnnihongo.core.exam.ExamLevel
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.exam.SectionResult
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.ExamCatalog
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.db.AnswerRow
import app.learnnihongo.data.db.CardRow
import app.learnnihongo.data.db.ComprehensionRow
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.data.db.ExamTakenRow
import app.learnnihongo.data.db.ExerciseRow
import app.learnnihongo.data.db.LastOpenedRow
import app.learnnihongo.data.db.LessonRow
import app.learnnihongo.data.db.LogRow
import app.learnnihongo.data.db.PartRow
import app.learnnihongo.data.db.PhraseRow
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.QueueRow
import app.learnnihongo.data.db.ReviewDayRow
import app.learnnihongo.data.db.SessionRow
import app.learnnihongo.data.db.TappedRow
import app.learnnihongo.data.db.WritingRow
import app.learnnihongo.device.Speed
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

val TODAY: LocalDate = LocalDate.of(2026, 3, 10)

/** The picker's files, kept in memory. */
class FakeFiles : BackupFiles {
    val saved = mutableMapOf<Uri, ByteArray>()
    var failWrite = false
    var failOpen = false
    var failDelete = false
    val deleted = mutableListOf<Uri>()

    override fun read(uri: Uri, limit: Int): ByteArray {
        val bytes = saved[uri] ?: throw IOException("gone")
        return bytes.copyOf(minOf(bytes.size, limit + 1))
    }

    override fun write(uri: Uri, bytes: ByteArray) {
        if (failOpen) throw CannotOpen()
        if (failWrite) {
            saved[uri] = bytes.copyOf(bytes.size / 2)
            throw IOException("no space")
        }
        saved[uri] = bytes
    }

    override fun delete(uri: Uri) {
        if (failDelete) throw UnsupportedOperationException()
        deleted += uri
        saved.remove(uri)
    }
}

/** A settings file that can be made to refuse writes. */
class FailingStore(private val real: DataStore<Preferences>) : DataStore<Preferences> {
    var fail = false
    override val data = real.data
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        if (fail) throw IOException("disk")
        return real.updateData(transform)
    }
}

/** A database, a settings file and a folder of their own. */
class BackupWorld {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val directory = File(context.cacheDir, "backup-" + UUID.randomUUID())
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    val db: ProgressDatabase = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
    val preferences = FailingStore(
        PreferenceDataStoreFactory.create(scope = scope) { File(directory, "s.preferences_pb") },
    )
    val settings = SettingsStore(preferences)
    val files = FakeFiles()
    val exams = ExamCatalog.fromAssets(context.assets)
    val calendar = StudyCalendar(Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC), ZoneOffset.UTC)
    val clock: Clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)

    /** A new one stands for the app after it was started again. */
    fun store() = BackupStore(db, settings, files, File(directory, "restore"), exams, calendar, clock)

    val backup = store()
    val dao = db.backupDao()

    /** Some of everything that is saved. */
    fun study() = runBlocking {
        val exam = exams.exam("n5-1")!!
        val question = exam.questions(SectionKind.VOCAB).first().question
        val attempt = ExamAttempt(
            exam.id, ExamLevel.N5, exam.title, SectionKind.VOCAB, true, false,
            listOf(SectionResult(SectionKind.VOCAB, 10, 7, mapOf(question.id to 0), setOf(question.id), 60_000)),
            clock.millis(),
        )
        db.withTransaction {
            dao.insertLessons(listOf(LessonRow("l01", false)))
            dao.insertParts(
                listOf(
                    PartRow("l01", LessonPart.VOCABULARY, true, null, null, null, null, null),
                    PartRow("l01", LessonPart.READING, false, 1, 2, 1, 2, TODAY.minusDays(1)),
                ),
            )
            dao.insertCards(
                listOf(
                    CardRow("v-gakusei", Direction.RECOGNITION, ItemKind.WORD, 4, TODAY, TODAY.minusDays(30)),
                    CardRow("v-gakusei", Direction.RECALL, ItemKind.WORD, 0, TODAY.plusDays(1), null),
                    CardRow("k-学", Direction.RECOGNITION, ItemKind.KANJI, 1, TODAY.plusDays(3), TODAY),
                ),
            )
            dao.insertSessions(listOf(SessionRow(TODAY)))
            dao.insertQueue(listOf(QueueRow(0, "v-gakusei", Direction.RECOGNITION, false)))
            dao.insertLog(
                listOf(
                    LogRow(
                        0, "k-学", Direction.RECOGNITION, false, Grade.DUOC, ItemKind.KANJI, 0, TODAY, null, null, null,
                    ),
                ),
            )
            dao.insertReviewDays(listOf(ReviewDayRow(TODAY, 1)))
            dao.insertExercises(listOf(ExerciseRow("l01", 0, "e01", "g-wa-desu", true, false)))
            dao.insertComprehensions(listOf(ComprehensionRow("l01", LessonPart.READING, true, false, 2)))
            dao.insertAnswers(listOf(AnswerRow("l01", LessonPart.READING, "q1", 1)))
            dao.insertTapped(listOf(TappedRow("l01", LessonPart.READING, "v-gakusei", 0)))
            dao.insertWriting(listOf(WritingRow("学", WritingMode.MEMORY, 0, 0, 0, TODAY, 3)))
            dao.insertPhrases(
                listOf(PhraseRow("l01", "p1", true, 1, false, SelfAssessment.GOOD, TODAY.minusDays(2))),
            )
            dao.insertLastOpened(listOf(LastOpenedRow("l01", LessonPart.GRAMMAR, 1)))
            dao.insertAttempts(
                listOf(
                    ExamAttemptRow(exam.id, clock.millis(), Json.encodeToString(ExamAttempt.serializer(), attempt), 5),
                ),
            )
            dao.insertTaken(listOf(ExamTakenRow(exam.id)))
        }
        settings.setAlwaysShowFurigana(true)
        settings.setSoundEffects(false)
        settings.setSpeechSpeed(Speed.SLOW)
        settings.setReminderOn(true)
        settings.setReminderMinutes(7 * 60 + 30)
        settings.setCardsPerSession(30)
    }

    fun snapshot() = runBlocking { backup.snapshot() }

    fun close() {
        db.close()
        scope.cancel()
        directory.deleteRecursively()
    }
}
