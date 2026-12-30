package app.learnnihongo.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.lesson.ComprehensionQuestion
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.lesson.Score
import app.learnnihongo.core.speech.PhrasePractice
import app.learnnihongo.core.speech.SpeechMatch
import app.learnnihongo.core.speech.WordMatch
import app.learnnihongo.core.srs.CardKey
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.ReviewState
import app.learnnihongo.core.srs.Scheduler
import app.learnnihongo.core.srs.SessionEntry
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.RoomProgressRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class TestClock(var local: LocalDateTime) : Clock() {
    override fun instant(): Instant = local.toInstant(ZoneOffset.UTC)
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
}

@RunWith(RobolectricTestRunner::class)
class RoomProgressRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val day = LocalDate.of(2026, 3, 10)
    private val clock = TestClock(day.atTime(12, 0))
    private val calendar = StudyCalendar(clock, ZoneOffset.UTC)
    private val scheduler = Scheduler(calendar)
    private val shape = LessonShape.of(hasKanji = true)
    private val opened = mutableListOf<ProgressDatabase>()

    private fun repository(db: ProgressDatabase) = RoomProgressRepository(db, calendar)

    private fun memory(): ProgressDatabase =
        Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build().also(opened::add)

    /** A database in a file, as after the process was started. */
    private fun file(): ProgressDatabase = ProgressDatabase.open(context, "test.db").also(opened::add)

    /** Nothing is kept in memory across this: what comes back was on disk. */
    private fun restart(db: ProgressDatabase): ProgressDatabase {
        db.close()
        return file()
    }

    @After
    fun close() {
        opened.forEach { it.close() }
        context.deleteDatabase("test.db")
    }

    private fun tomorrow(days: Long = 1) {
        clock.local = clock.local.plusDays(days)
    }

    private suspend fun RoomProgressRepository.queueWords(vararg ids: String) =
        markLearned("l01", LessonPart.VOCABULARY, shape, ids.toList())

    // Lessons and the review queue

    @Test
    fun markingLearnedSavesThePartAndQueuesTheItemsOnce() = runBlocking {
        val repository = repository(memory())

        repository.queueWords("v-a", "v-b")
        repository.markLearned("l01", LessonPart.KANJI, shape, listOf("k-a"))
        val first = repository.reviewState.first()
        tomorrow(3)
        repository.queueWords("v-a", "v-b")
        repository.addToReview("v-a", ItemKind.WORD)

        assertEquals(first, repository.reviewState.first())
        assertEquals(3, first.cards.size)
        assertEquals(ItemKind.KANJI, first.cards.getValue(CardKey("k-a", Direction.RECOGNITION)).kind)
        assertEquals(day.plusDays(1), first.cards.values.first().due)
        val lesson = repository.lessons.first().getValue("l01")
        assertTrue(lesson.part(LessonPart.VOCABULARY).done && lesson.part(LessonPart.KANJI).done)
    }

    @Test
    fun aFailedWriteLeavesNothingHalfSaved() = runBlocking {
        val db = memory()
        val repository = repository(db)
        fun block(table: String) = db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_$table BEFORE INSERT ON $table BEGIN SELECT RAISE(ABORT, 'full'); END",
        )

        block("review_card")
        assertTrue(runCatching { repository.queueWords("v-a") }.isFailure)
        assertEquals(emptyMap<String, Any>(), repository.lessons.first())

        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_review_card")
        repository.queueWords("v-a")
        tomorrow()
        val before = repository.resumeOrStartReview()
        block("review_log")

        assertTrue(runCatching { repository.grade(Grade.DUOC) }.isFailure)
        assertEquals(before, repository.reviewState.first())
        assertEquals(emptyMap<LocalDate, Int>(), repository.reviewDays.first())
    }

    @Test
    fun completedIsKeptEvenWhenAPartBecomesAvailableAgain() = runBlocking {
        var db = file()
        val silent = LessonShape(setOf(LessonPart.GRAMMAR, LessonPart.LISTENING), setOf(LessonPart.LISTENING))
        repository(db).updateLesson("l01") { it.markGrammarUnderstood(silent) }

        db = restart(db)

        val lesson = repository(db).lessons.first().getValue("l01")
        assertTrue(lesson.completed)
        assertTrue(!lesson.part(LessonPart.LISTENING).done)
    }

    // Review

    private fun RoomProgressRepository.current(state: ReviewState) = scheduler.currentCard(state)!!.key.itemId

    @Test
    fun aReviewSurvivesProcessDeathAndCanBeUndoneAfterwards() = runBlocking {
        var db = file()
        var repository = repository(db)
        repository.queueWords("v-a", "v-b", "v-c")
        tomorrow()
        val start = repository.resumeOrStartReview()
        val afterForgot = repository.grade(Grade.QUEN)
        val afterEasy = repository.grade(Grade.DE) // v-b reaches 7 days, which starts its recall card

        db = restart(db)
        repository = repository(db)

        assertEquals(afterEasy, repository.resumeOrStartReview())
        assertEquals(
            listOf(SessionEntry(CardKey("v-c", Direction.RECOGNITION)), SessionEntry(CardKey("v-a", Direction.RECOGNITION), true)),
            afterEasy.session!!.queue,
        )
        assertTrue(CardKey("v-b", Direction.RECALL) in afterEasy.cards)
        assertEquals(mapOf(calendar.today() to 2), repository.reviewDays.first())

        assertEquals(afterForgot, repository.undoGrade())
        db = restart(db)
        repository = repository(db)
        assertEquals(start, repository.undoGrade())
        assertEquals(start, repository.reviewState.first())
        assertEquals(emptyMap<LocalDate, Int>(), repository.reviewDays.first())
        assertEquals(start, repository.undoGrade())
    }

    @Test
    fun aWholeSessionKeepsItsLogInOrder() = runBlocking {
        var db = file()
        var repository = repository(db)
        repository.queueWords("v-a", "v-b")
        tomorrow()
        var expected = repository.resumeOrStartReview()
        val states = mutableListOf(expected)
        for (grade in listOf(Grade.QUEN, Grade.KHO, Grade.QUEN, Grade.DUOC)) {
            expected = scheduler.grade(expected, grade)
            assertEquals(expected, repository.grade(grade))
            states += expected
        }
        assertTrue(expected.session!!.isFinished)

        db = restart(db)
        repository = repository(db)
        for (state in states.dropLast(1).asReversed()) assertEquals(state, repository.undoGrade())
    }

    @Test
    fun aSecondTapOnTheSameCardDoesNothing() = runBlocking {
        val repository = repository(memory())
        repository.queueWords("v-a", "v-b")
        tomorrow()
        repository.resumeOrStartReview()

        coroutineScope {
            repeat(2) { launch(Dispatchers.Default) { repository.grade(Grade.DUOC, atLogSize = 0) } }
        }

        val state = repository.reviewState.first()
        assertEquals(1, state.session!!.log.size)
        assertEquals("v-b", repository.current(state))
    }

    @Test
    fun concurrentChangesAreNotLost() = runBlocking {
        val repository = repository(memory())
        val phrases = setOf("p1", "p2")
        val miss = SpeechMatch(listOf(WordMatch(0, "a", false)), "b")

        coroutineScope {
            launch(Dispatchers.Default) { repository.updateLesson("l01") { it.markGrammarUnderstood(shape) } }
            launch(Dispatchers.Default) {
                repository.updateLesson("l01") { it.recordScore(LessonPart.READING, Score(3, 3), shape) }
            }
            repeat(20) { i ->
                launch(Dispatchers.Default) { repository.updatePhrase("l01", "p1", phrases, shape) { it.recognized(miss) } }
                launch(Dispatchers.Default) { repository.addToReview("v-$i", ItemKind.WORD) }
            }
        }

        val lesson = repository.lessons.first().getValue("l01")
        assertTrue(lesson.part(LessonPart.GRAMMAR).done && lesson.part(LessonPart.READING).done)
        assertEquals(20, repository.speaking("l01").first().getValue("p1").practice.mismatches)
        assertEquals(20, repository.reviewState.first().cards.size)
    }

    @Test
    fun theStudyDayTurnsAtFourAndTheOverviewFollows() = runBlocking {
        val repository = repository(memory())
        clock.local = day.atTime(23, 0)
        repository.queueWords("v-a")
        clock.local = day.plusDays(1).atTime(3, 59)
        val seen = Channel<Int>(Channel.UNLIMITED)
        val job = launch { repository.review.collect { seen.send(it.dueCount) } }

        withTimeout(10_000) { assertEquals(0, seen.receive()) }
        clock.local = day.plusDays(1).atTime(4, 0)
        repository.refresh()
        withTimeout(10_000) { assertEquals(1, seen.receive()) }
        job.cancel()
        assertEquals(day.plusDays(1), repository.today.first())
    }

    @Test
    fun theDayIsAlsoNoticedWithoutARefresh() = runBlocking {
        val repository = RoomProgressRepository(memory(), calendar, dayCheckMillis = 10)
        val seen = Channel<LocalDate>(Channel.UNLIMITED)
        val job = launch { repository.today.collect { seen.send(it) } }

        withTimeout(10_000) { assertEquals(day, seen.receive()) }
        tomorrow()
        withTimeout(10_000) { assertEquals(day.plusDays(1), seen.receive()) }
        job.cancel()
    }

    @Test
    fun yesterdaysSessionIsNotResumed() = runBlocking {
        val repository = repository(memory())
        repository.queueWords("v-a", "v-b")
        tomorrow()
        repository.resumeOrStartReview()
        repository.grade(Grade.DUOC)
        tomorrow()

        val next = repository.resumeOrStartReview()

        assertEquals(calendar.today(), next.session!!.day)
        assertTrue(next.session!!.log.isEmpty())
        assertEquals(1, next.session!!.queue.size)
    }

    /** An exam word that a later lesson teaches changes its id; what was saved under the old one follows. */
    @Test
    fun cardsFollowAReplacedId() = runBlocking {
        val db = memory()
        val before = repository(db)
        before.addToReview("v-yasui", ItemKind.WORD)
        before.addToReview("v-nomu", ItemKind.WORD)
        tomorrow()
        before.resumeOrStartReview()
        before.grade(Grade.DUOC)
        // v-nomu was also added under the lesson id, and is less far along than the card under the old one.
        before.addToReview("v-飲む-のむ", ItemKind.WORD)
        val saved = before.reviewState.first().cards

        val renamed = mapOf("v-yasui" to "v-安い-やすい", "v-nomu" to "v-飲む-のむ", "v-kesa" to "v-今朝-けさ")
        val after = RoomProgressRepository(db, calendar, items = flowOf(renamed.values.toSet()), renamed = renamed)
        val state = after.reviewState.first()

        assertNull(state.session)
        assertEquals(saved.keys.map { it.itemId }.map { renamed[it] ?: it }.toSet(), state.cards.keys.map { it.itemId }.toSet())
        saved.values.filter { it.key.itemId == "v-yasui" || it.key.itemId == "v-nomu" }.forEach { card ->
            val moved = state.cards.getValue(card.key.copy(itemId = renamed.getValue(card.key.itemId)))
            assertEquals(card.step to card.due, moved.step to moved.due)
        }
        // Nothing is left under the old ids, and reading again changes nothing.
        assertTrue(db.dao().cards().none { it.itemId in renamed })
        assertEquals(state, after.reviewState.first())
    }

    @Test
    fun anIdTheContentStillHasIsNotReplaced() = runBlocking {
        val db = memory()
        repository(db).addToReview("v-yasui", ItemKind.WORD)
        val aliases = mapOf("v-yasui" to "v-安い-やすい")

        val state = RoomProgressRepository(db, calendar, items = flowOf(setOf("v-yasui", "v-安い-やすい")), renamed = aliases)
            .reviewState.first()

        assertEquals(setOf("v-yasui"), state.cards.keys.map { it.itemId }.toSet())
    }

    // Exercises

    private val questions = listOf(ExerciseQuestion("e1", "g1"), ExerciseQuestion("e2", "g2"), ExerciseQuestion("e3", "g1"))

    @Test
    fun anExerciseResumesAfterProcessDeathAndScoresFirstAnswers() = runBlocking {
        var db = file()
        var repository = repository(db)
        repository.resumeOrStartExercise("l01", questions)
        repository.answerExercise("l01", "e1", false, true, shape)
        repository.answerExercise("l01", "e2", false, false, shape)
        repository.answerExercise("l01", "e2", false, true, shape) // a second tap

        db = restart(db)
        repository = repository(db)
        val resumed = repository.resumeOrStartExercise("l01", questions)

        assertEquals("e3", resumed.current!!.id)
        assertEquals(mapOf("e1" to true, "e2" to false), resumed.firstAnswers)
        repository.answerExercise("l01", "e3", false, true, shape)
        assertEquals(emptyMap<String, Any>(), repository.lessons.first())

        db = restart(db)
        repository = repository(db)
        assertTrue(repository.resumeOrStartExercise("l01", questions).isRetry)
        val finished = repository.answerExercise("l01", "e2", true, true, shape)!!

        assertTrue(finished.isFinished)
        assertEquals(Score(2, 3), finished.score)
        assertEquals(finished, repository.exercise("l01").first())
        assertEquals(Score(2, 3), repository.lessons.first().getValue("l01").part(LessonPart.EXERCISES).lastScore)
        assertEquals("e1", repository.resumeOrStartExercise("l01", questions).current!!.id)
    }

    @Test
    fun lastAndBestScoresAreBothKept() = runBlocking {
        var db = file()
        repository(db).updateLesson("l01") { it.recordScore(LessonPart.READING, Score(3, 3), shape) }
        repository(db).updateLesson("l01") { it.recordScore(LessonPart.READING, Score(1, 3), shape) }

        db = restart(db)

        val reading = repository(db).lessons.first().getValue("l01").part(LessonPart.READING)
        assertEquals(Score(1, 3), reading.lastScore)
        assertEquals(Score(3, 3), reading.bestScore)
        assertTrue(reading.done)
    }

    // Reading and listening

    private val asked = listOf(ComprehensionQuestion("q1", 0), ComprehensionQuestion("q2", 1))

    @Test
    fun aReadingAttemptIsSavedAndScoredOnce() = runBlocking {
        var db = file()
        var repository = repository(db)
        val part = LessonPart.READING
        assertNull(repository.comprehension("l01", part, asked).first())
        repository.updateComprehension("l01", part, asked, shape) { it.choose("q1", 0) }
        repository.updateComprehension("l01", part, asked, shape) { it.tapWord("v-b").tapWord("v-a") }
        repository.updateComprehension("l01", part, asked, shape) { it.showTranslation() }
        repository.saveReadingPosition("l01", 4)

        db = restart(db)
        repository = repository(db)
        val saved = repository.comprehension("l01", part, asked).first()!!

        assertEquals(4, saved.position)
        assertEquals(mapOf("q1" to 0), saved.attempt.chosen)
        assertEquals(listOf("v-b", "v-a"), saved.attempt.tappedWords)
        assertTrue(saved.attempt.sawTranslationEarly && !saved.attempt.checked)
        assertNull(repository.comprehension("l01", LessonPart.LISTENING, asked).first())

        repository.updateComprehension("l01", part, asked, shape) { it.choose("q2", 1).check() }
        repository.updateComprehension("l01", part, asked, shape) { it.tapWord("v-c") }

        val checked = repository.comprehension("l01", part, asked).first()!!
        assertTrue(checked.attempt.checked)
        assertEquals(4, checked.position)
        assertEquals(Score(2, 2), repository.lessons.first().getValue("l01").part(part).lastScore)

        repository.restartComprehension("l01", part)
        assertNull(repository.comprehension("l01", part, asked).first())
        assertTrue(repository.lessons.first().getValue("l01").part(part).done)
    }

    // Writing, speaking, last opened

    @Test
    fun writingIsDoneOnceEveryRequiredKanjiHasAResult() = runBlocking {
        var db = file()
        var repository = repository(db)
        val result = WritingResult(WritingMode.MEMORY, mistakes = 2, hintsUsed = 1, skippedStrokes = 0)
        val required = setOf("人", "日")
        repository.saveWriting("人", result) // from the detail screen
        repository.saveWriting("人", result, "l01", required, shape)
        // Begun, not done.
        assertTrue(!repository.lessons.first().getValue("l01").part(LessonPart.WRITING).done)

        db = restart(db)
        repository = repository(db)
        repository.saveWriting("日", result, "l01", required, shape)

        assertTrue(repository.lessons.first().getValue("l01").part(LessonPart.WRITING).done)
        assertEquals(required, repository.writtenCharacters.first())
        assertEquals(
            SavedWriting("日", WritingMode.MEMORY, 2, 1, 0, day),
            repository.writingResults("日").first().single(),
        )
    }

    @Test
    fun speakingKeepsAttemptsAndSelfAssessment() = runBlocking {
        var db = file()
        var repository = repository(db)
        val phrases = setOf("p1", "p2")
        repository.updatePhrase("l01", "p1", phrases, shape) { it.recognized(null) }
        assertTrue(repository.speaking("l01").first().isEmpty())
        repository.assessPhrase("l01", "p1", SelfAssessment.NEEDS_PRACTICE, phrases, shape)
        repository.updatePhrase("l01", "p1", phrases, shape) { it.recognized(SpeechMatch(emptyList(), "x")) }

        db = restart(db)
        repository = repository(db)

        assertEquals(
            SavedPhrase(PhrasePractice(attempted = true), SelfAssessment.NEEDS_PRACTICE),
            repository.speaking("l01").first().getValue("p1"),
        )
        assertTrue(!repository.lessons.first().getValue("l01").part(LessonPart.SPEAKING).done)
        repository.assessPhrase("l01", "p2", SelfAssessment.GOOD, phrases, shape)
        assertTrue(repository.lessons.first().getValue("l01").part(LessonPart.SPEAKING).done)
    }

    @Test
    fun lastOpenedIsReplaced() = runBlocking {
        var db = file()
        repository(db).setLastOpened(LastOpened("l01", null))
        repository(db).setLastOpened(LastOpened("l01", LessonPart.GRAMMAR, 2))

        db = restart(db)

        assertEquals(LastOpened("l01", LessonPart.GRAMMAR, 2), repository(db).lastOpened.first())
    }
}
