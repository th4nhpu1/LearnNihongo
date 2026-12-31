package app.learnnihongo.data.backup

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertThrows
import org.junit.Assert.assertArrayEquals
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.data.db.ExamSessionRow
import app.learnnihongo.data.db.LessonRow
import app.learnnihongo.data.db.LogRow
import app.learnnihongo.data.db.PartRow
import app.learnnihongo.data.db.QueueRow
import app.learnnihongo.data.db.RoomProgressRepository
import app.learnnihongo.core.exam.ExamNow
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import app.learnnihongo.data.ExamStore
import app.learnnihongo.data.LastOpened
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class BackupStoreTest {
    private val source = BackupWorld()
    private val target = BackupWorld()
    private val file: Uri = Uri.parse("content://test/backup.json")

    @After
    fun close() {
        source.close()
        target.close()
    }

    private fun exported(): ByteArray = runBlocking {
        source.study()
        assertTrue(source.backup.export(file))
        source.files.saved.getValue(file)
    }

    private fun read(bytes: ByteArray): ReadResult = runBlocking {
        target.files.saved[file] = bytes
        target.backup.read(file)
    }

    private fun document(bytes: ByteArray) = (read(bytes) as ReadResult.Ready).document

    /** Something on the target that a restore would have to replace. */
    private fun ownProgress() = runBlocking {
        target.db.dao().put(LessonRow("l09", true))
        target.settings.setCardsPerSession(80)
        target.db.examDao().put(ExamSessionRow("{}"))
    }

    private fun assertUntouched(before: BackupData) {
        assertEquals(before, target.snapshot())
        assertNotNull(runBlocking { target.db.examDao().session() })
        assertFalse(target.backup.interrupted)
        assertNull(target.backup.canUndo.value)
    }

    private fun rejects(reason: Rejection, bytes: ByteArray) {
        ownProgress()
        val before = target.snapshot()
        assertEquals(ReadResult.Rejected(reason), read(bytes))
        assertUntouched(before)
    }

    @Test
    fun aRoundTripBringsBackEveryTableAndTheSettings() = runBlocking {
        val bytes = exported()
        val original = source.snapshot()
        listOf(
            original.lessons, original.parts, original.cards, original.sessions, original.queue, original.log,
            original.reviewDays, original.exercises, original.comprehensions, original.answers, original.tapped,
            original.writing, original.phrases, original.lastOpened, original.attempts, original.taken,
        ).forEach { assertTrue(it.isNotEmpty()) }
        ownProgress()

        val document = document(bytes)
        assertEquals(source.clock.millis(), document.createdAt)
        assertTrue(target.backup.restore(document))

        assertEquals(original, target.snapshot())
        // An unfinished exam is discarded.
        assertNull(target.db.examDao().session())
        assertNotNull(target.backup.canUndo.value)
        // And the app's own reading of it works.
        val study = RoomProgressRepository(target.db, target.calendar)
        assertEquals(3, study.reviewState.first().cards.size)
        assertEquals(1, study.undoGrade().session!!.log.size + 1)
    }

    /** Files written before the sound effects existed do not name them. */
    @Test
    fun aBackupWithoutTheSoundSettingHasThemOn() {
        val data = Json.parseToJsonElement(exported().decodeToString()).jsonObject.getValue("data").toString()
        val old = data.replace(",\"soundEffects\":false", "")
        assertFalse(old == data)
        val checksum = MessageDigest.getInstance("SHA-256").digest(old.toByteArray()).joinToString("") { "%02x".format(it) }
        val text = """{"format":"learnnihongo-backup","version":1,"createdAt":0,"checksum":"$checksum","data":$old}"""
        assertTrue(document(text.toByteArray()).data.settings.soundEffects)
    }

    /** The checks must accept whatever the app itself saves. */
    @Test
    fun whatTheAppSavesPassesTheChecks() = runBlocking {
        val shape = LessonShape.of(hasKanji = true)
        val study = RoomProgressRepository(source.db, source.calendar)
        study.markLearned("l01", LessonPart.VOCABULARY, shape, listOf("v-gakusei", "v-sensei", "v-watashi"))
        study.addToReview("k-学", ItemKind.KANJI)
        // A week on, so that a grade starts a recall card, is forgotten, and one is taken back.
        val later = RoomProgressRepository(
            source.db,
            StudyCalendar(Clock.fixed(Instant.parse("2026-03-20T12:00:00Z"), ZoneOffset.UTC), ZoneOffset.UTC),
        )
        later.startReview()
        later.grade(Grade.DE)
        later.grade(Grade.DE)
        later.grade(Grade.QUEN)
        later.grade(Grade.DUOC)
        later.undoGrade()
        study.saveWriting("学", WritingResult(WritingMode.TRACE, 2, 1, 0), "l01", setOf("学"), shape)
        study.updatePhrase("l01", "p1", setOf("p1"), shape) { it.selfAssessed() }
        val questions = listOf(ExerciseQuestion("e01", "g-wa-desu"))
        study.resumeOrStartExercise("l01", questions)
        study.answerExercise("l01", "e01", false, false, shape)
        study.saveReadingPosition("l01", 0)
        study.setLastOpened(LastOpened("l01", null))
        val exam = source.exams.exam("n5-1")!!
        val store = ExamStore(source.db, source.exams) { ExamNow(1_773_144_000_000, 1_000, 1) }
        store.start(exam, SectionKind.VOCAB, timed = false, voice = true, begin = true)
        store.update { session, now ->
            val question = exam.questions(SectionKind.VOCAB).first().question
            session.answer(question.id, question.options.lastIndex, now).submit(now)
        }

        assertTrue(source.backup.export(file))
        val document = document(source.files.saved.getValue(file))
        assertEquals(1, document.data.attempts.size)
        assertTrue(target.backup.restore(document))
        assertEquals(source.snapshot(), target.snapshot())
    }

    @Test
    fun exportRecordsTheDateAndAFailedWriteDoesNot() = runBlocking {
        source.study()
        source.files.failWrite = true
        assertFalse(source.backup.export(file))
        assertNull(source.settings.settings.first().lastBackup)
        assertEquals(listOf(file), source.files.deleted)
        assertTrue(source.files.saved.isEmpty())

        // A location that does not allow removal still reports the failure only.
        source.files.failDelete = true
        assertFalse(source.backup.export(file))
        assertNull(source.settings.settings.first().lastBackup)

        source.files.failWrite = false
        assertTrue(source.backup.export(file))
        assertEquals(TODAY, source.settings.settings.first().lastBackup)
    }

    @Test
    fun whatIsNoBackupIsRefused() {
        rejects(Rejection.NOT_A_BACKUP, ByteArray(0))
        rejects(Rejection.NOT_A_BACKUP, "just some notes".toByteArray())
        rejects(Rejection.NOT_A_BACKUP, """{"format":"another","version":1}""".toByteArray())
        rejects(Rejection.NOT_A_BACKUP, "[1,2,3]".toByteArray())
        rejects(Rejection.NOT_A_BACKUP, byteArrayOf(-1, -40, -1, 0))
        rejects(Rejection.NOT_A_BACKUP, "[".repeat(1_000_000).toByteArray())
    }

    @Test
    fun aDamagedBackupIsRefused() {
        val bytes = exported()
        val text = bytes.decodeToString()
        rejects(Rejection.DAMAGED, bytes.copyOf(bytes.size / 2))
        rejects(Rejection.DAMAGED, text.replace("v-gakusei", "v-sensei").toByteArray())
        rejects(Rejection.DAMAGED, text.replace("\"checksum\":\"", "\"checksum\":\"0").toByteArray())
        rejects(Rejection.DAMAGED, """{"format":"learnnihongo-backup","version":1}""".toByteArray())
        rejects(Rejection.DAMAGED, """{"format":"learnnihongo-backup","version":"x"}""".toByteArray())
        rejects(
            Rejection.DAMAGED,
            """{"format":"learnnihongo-backup","version":1,"data":${"[".repeat(100_000)}""".toByteArray(),
        )
    }

    /** A correct checksum over rows that would break a screen or the database. */
    @Test
    fun valuesOutOfBoundsAreRefused() {
        source.study()
        val good = source.snapshot()
        val card = good.cards.first()
        val attempt = good.attempts.first()
        val bad = listOf(
            good.copy(cards = listOf(card.copy(step = 7)) + good.cards.drop(1)),
            good.copy(cards = good.cards + card),
            good.copy(cards = emptyList()),
            good.copy(queue = listOf(QueueRow(0, "nothing", Direction.RECALL, false))),
            good.copy(sessions = emptyList()),
            good.copy(log = listOf(good.log.first().copy(seq = 4))),
            good.copy(log = listOf(good.log.first().copy(startedRecallItemId = "x"))),
            good.copy(parts = listOf(PartRow("l01", LessonPart.READING, false, 3, 2, null, null, null))),
            good.copy(parts = listOf(PartRow("l01", LessonPart.READING, false, 0, 0, null, null, null))),
            good.copy(answers = good.answers.map { it.copy(chosen = -1) }),
            good.copy(lessons = listOf(LessonRow("x".repeat(500), true))),
            good.copy(attempts = listOf(attempt.copy(json = "{}"))),
            good.copy(attempts = listOf(attempt.copy(json = attempt.json.replace("\"total\":10", "\"total\":0")))),
            // An option the question does not have.
            good.copy(attempts = listOf(attempt.copy(json = attempt.json.replace(Regex("(\"answers\":\\{\"[^\"]+\":)0"), "$19")))),
            good.copy(attempts = listOf(ExamAttemptRow(attempt.examId, -1, attempt.json, 1))),
            good.copy(settings = good.settings.copy(cardsPerSession = 0)),
            good.copy(settings = good.settings.copy(reminderMinutes = 5000)),
        )
        ownProgress()
        val before = target.snapshot()
        bad.forEachIndexed { index, data ->
            assertEquals("case $index", ReadResult.Rejected(Rejection.DAMAGED), read(BackupFormat.encode(data, 0)))
        }
        // A day no calendar has.
        val huge = BackupFormat.encode(good, 0).decodeToString().replace("\"due\":${TODAY.toEpochDay()}", "\"due\":999999999999")
        assertEquals(ReadResult.Rejected(Rejection.DAMAGED), read(huge.toByteArray()))
        assertUntouched(before)
    }

    @Test
    fun aNewerOrAnUnknownOlderVersionIsRefused() {
        val text = exported().decodeToString()
        rejects(Rejection.NEWER_VERSION, text.replace("\"version\":1", "\"version\":2").toByteArray())
        rejects(Rejection.NEWER_VERSION, """{"format":"learnnihongo-backup","version":9,"new":{}}""".toByteArray())
        rejects(Rejection.DAMAGED, text.replace("\"version\":1", "\"version\":0").toByteArray())
    }

    @Test
    fun aFileTooLargeOrUnreadableIsRefused() = runBlocking {
        rejects(Rejection.TOO_LARGE, ByteArray(BackupFormat.MAX_BYTES + 1) { ' '.code.toByte() })
        assertEquals(
            ReadResult.Rejected(Rejection.UNREADABLE),
            target.backup.read(Uri.parse("content://test/gone")),
        )
    }

    @Test
    fun readingWithoutConfirmingChangesNothing() {
        val bytes = exported()
        ownProgress()
        val before = target.snapshot()
        document(bytes)
        assertUntouched(before)
    }

    @Test
    fun unknownIdsAreKeptAndHarmNothing() = runBlocking {
        source.study()
        val data = source.snapshot()
        val strange = data.copy(
            lessons = data.lessons + LessonRow("l99", true),
            attempts = data.attempts.map { it.copy(examId = "n1-9", json = it.json.replace("n5-1", "n1-9")) },
        )
        assertTrue(target.backup.restore(document(BackupFormat.encode(strange, 0))))
        assertEquals(strange, target.snapshot())
    }

    @Test
    fun aFailureDuringARestoreLeavesEverythingAsItWas() = runBlocking {
        val document = document(exported())
        ownProgress()
        val before = target.snapshot()
        target.backup.beforeCommit = { error("disk full") }
        assertFalse(target.backup.restore(document))
        assertUntouched(before)
    }

    @Test
    fun aSettingsFileThatCannotBeWrittenRollsTheTablesBack() = runBlocking {
        val document = document(exported())
        ownProgress()
        val before = target.snapshot()
        target.preferences.fail = true
        assertFalse(target.backup.restore(document))
        target.preferences.fail = false
        assertEquals(before, target.snapshot())
        assertFalse(target.backup.interrupted)
    }

    @Test
    fun anAppClosedBeforeTheCommitKeepsThePreviousProgress() = runBlocking {
        val document = document(exported())
        ownProgress()
        val before = target.snapshot()
        // An Error is not caught: like a process that dies there.
        target.backup.beforeCommit = { throw Killed() }
        runCatching { target.backup.restore(document) }
        val again = target.store()
        assertTrue(again.interrupted)
        again.recover()
        assertUntouched(before)
        assertFalse(again.interrupted)
    }

    @Test
    fun anAppClosedAfterTheCommitFinishesTheRestoreAtTheNextStart() = runBlocking {
        val document = document(exported())
        ownProgress()
        val before = target.snapshot()
        target.backup.afterCommit = { throw Killed() }
        runCatching { target.backup.restore(document) }
        assertEquals(before.settings, target.snapshot().settings)

        val again = target.store()
        assertTrue(again.interrupted)
        again.recover()
        assertEquals(document.data, target.snapshot())
        assertFalse(again.interrupted)
        // The safety copy is there to undo with.
        assertNotNull(again.canUndo.value)
        assertTrue(again.undo())
        assertEquals(before, target.snapshot())
    }

    @Test
    fun undoPutsThePreviousProgressBackOnce() = runBlocking {
        val document = document(exported())
        ownProgress()
        val before = target.snapshot()
        assertFalse(target.backup.undo())
        assertTrue(target.backup.restore(document))
        // It outlives the process.
        val again = target.store()
        assertNotNull(again.canUndo.value)
        assertTrue(again.undo())
        assertEquals(before, target.snapshot())
        assertNull(again.canUndo.value)
        assertFalse(again.undo())
    }

    @Test
    fun aFailedUndoKeepsTheRestoredProgressAndTheCopy() = runBlocking {
        val document = document(exported())
        ownProgress()
        assertTrue(target.backup.restore(document))
        target.backup.beforeCommit = { error("disk full") }
        assertFalse(target.backup.undo())
        assertEquals(document.data, target.snapshot())
        assertNotNull(target.backup.canUndo.value)
    }

    @Test
    fun aFileThatCannotBeOpenedKeepsWhatItHeld() = runBlocking {
        source.study()
        val file = Uri.parse("content://test/old")
        source.files.saved[file] = byteArrayOf(1, 2, 3)
        source.files.failOpen = true
        assertFalse(source.backup.export(file))
        assertEquals(emptyList<Uri>(), source.files.deleted)
        assertArrayEquals(byteArrayOf(1, 2, 3), source.files.saved[file])
    }

    @Test
    fun aUriThatDoesNotOpenIsReportedAsSuch() {
        val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver
        val nowhere = Uri.fromFile(java.io.File("/no/such/folder/backup.json"))
        assertThrows(CannotOpen::class.java) { AndroidBackupFiles(resolver).write(nowhere, byteArrayOf(1)) }
    }

    private class Killed : Error()
}
