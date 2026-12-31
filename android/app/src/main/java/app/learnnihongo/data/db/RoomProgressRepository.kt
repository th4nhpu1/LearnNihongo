package app.learnnihongo.data.db

import androidx.room.withTransaction
import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.core.lesson.ComprehensionQuestion
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.ExerciseSession
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.lesson.PartProgress
import app.learnnihongo.core.lesson.Score
import app.learnnihongo.core.speech.PhrasePractice
import app.learnnihongo.core.srs.CardKey
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.LogEntry
import app.learnnihongo.core.srs.ReviewCard
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.core.srs.ReviewSession
import app.learnnihongo.core.srs.ReviewState
import app.learnnihongo.core.srs.Scheduler
import app.learnnihongo.core.srs.SessionEntry
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import app.learnnihongo.data.ComprehensionRecord
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.SavedPhrase
import app.learnnihongo.data.SavedWriting
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.data.StudyRepository
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class RoomProgressRepository(
    private val db: ProgressDatabase,
    private val calendar: StudyCalendar,
    /** How often a collected [today] looks at the clock. */
    private val dayCheckMillis: Long = 30_000,
    /**
     * The ids the content has now, null when unknown. A saved card of another item, such as one of a removed
     * lesson, is left out of everything and kept in the database for when the item comes back.
     */
    private val items: Flow<Set<String>?> = flowOf(null),
    /** Ids the content gave up, to the id the same word has now (assets/exam-aliases.json). */
    private val renamed: Map<String, String> = emptyMap(),
) : StudyRepository {
    private val dao = db.dao()
    private val scheduler = Scheduler(calendar)
    private val refreshes = MutableStateFlow(0)

    /** Cards in a new review session (UC14); AppContainer points it at the setting. */
    var sessionLimit: suspend () -> Int = { Scheduler.SESSION_LIMIT }

    override val today: Flow<LocalDate> = refreshes.flatMapLatest {
        flow {
            while (true) {
                emit(calendar.today())
                delay(dayCheckMillis)
            }
        }
    }.distinctUntilChanged()

    override fun refresh() = refreshes.update { it + 1 }

    // One read per change of the named tables, in a transaction so that it is consistent.
    private fun <T> observe(vararg tables: String, read: suspend () -> T): Flow<T> =
        db.invalidationTracker.createFlow(*tables).map { db.withTransaction { read() } }.distinctUntilChanged()

    private suspend fun <T> write(block: suspend () -> T): T = db.withTransaction { block() }

    // Lessons

    override val lessons: Flow<Map<String, LessonProgress>> =
        observe("lesson_progress", "part_progress") {
            val parts = dao.parts().groupBy { it.lessonId }
            dao.lessons().associate { it.lessonId to progress(it, parts[it.lessonId].orEmpty()) }
        }

    override suspend fun updateLesson(lessonId: String, change: (LessonProgress) -> LessonProgress) =
        write { changeLesson(lessonId, change = change) }

    private fun progress(lesson: LessonRow?, parts: List<PartRow>) = LessonProgress(
        parts = parts.associate {
            it.part to PartProgress(it.done, score(it.lastCorrect, it.lastTotal), score(it.bestCorrect, it.bestTotal))
        },
        completed = lesson?.completed == true,
    )

    private fun score(correct: Int?, total: Int?) =
        if (correct == null || total == null) null else Score(correct, total)

    /** Only inside a transaction. [scored] marks a part whose score was just recorded. */
    private suspend fun changeLesson(
        lessonId: String,
        scored: LessonPart? = null,
        change: (LessonProgress) -> LessonProgress,
    ) {
        val rows = dao.parts(lessonId)
        val row = dao.lesson(lessonId)
        val old = progress(row, rows)
        val new = change(old)
        if (new == old && scored == null) return
        dao.put(LessonRow(lessonId, new.completed))
        (old.parts.keys - new.parts.keys).forEach { dao.deletePart(lessonId, it) }
        val days = rows.associate { it.part to it.scoredOn }
        dao.put(
            new.parts.map { (part, p) ->
                PartRow(
                    lessonId, part, p.done,
                    p.lastScore?.correct, p.lastScore?.total, p.bestScore?.correct, p.bestScore?.total,
                    if (part == scored) calendar.today() else days[part],
                )
            },
        )
    }

    private suspend fun record(lessonId: String, part: LessonPart, score: Score, shape: LessonShape) =
        changeLesson(lessonId, part) { it.recordScore(part, score, shape) }

    // Review

    private val reviewTables = arrayOf("review_card", "review_session", "review_queue", "review_log")

    override val reviewState: Flow<ReviewState> =
        items.distinctUntilChanged()
            .flatMapLatest { known -> observe(*reviewTables) { loadReview(known) } }
            .distinctUntilChanged()

    override val review: Flow<ReviewOverview> =
        combine(reviewState, today) { state, _ -> scheduler.overview(state) }.distinctUntilChanged()

    override val reviewDays: Flow<Map<LocalDate, Int>> =
        observe("review_day") { dao.reviewDays().associate { it.day to it.grades } }

    override suspend fun markLearned(
        lessonId: String,
        part: LessonPart,
        shape: LessonShape,
        itemIds: List<String>,
    ) {
        require(part == LessonPart.VOCABULARY || part == LessonPart.KANJI) { "$part cannot be marked learned" }
        val kind = if (part == LessonPart.KANJI) ItemKind.KANJI else ItemKind.WORD
        val known = items.first()
        write {
            changeLesson(lessonId) { it.markLearned(part, shape) }
            changeReview(known) { state -> itemIds.fold(state) { s, id -> scheduler.add(s, id, kind) } }
        }
    }

    override suspend fun addToReview(itemId: String, kind: ItemKind) {
        val known = items.first()
        write { changeReview(known) { scheduler.add(it, itemId, kind) } }
    }

    override suspend fun resumeOrStartReview(): ReviewState {
        val limit = sessionLimit()
        return reviewWrite { known ->
            changeReview(known) {
                if (scheduler.resumableSession(it) != null) it else scheduler.startSession(it, limit)
            }
        }
    }

    override suspend fun startReview(): ReviewState {
        val limit = sessionLimit()
        return reviewWrite { known -> changeReview(known) { scheduler.startSession(it, limit) } }
    }

    override suspend fun grade(grade: Grade, atLogSize: Int?): ReviewState = reviewWrite { known ->
        var graded = false
        val state = changeReview(known) {
            val session = it.session
            if (session == null || session.isFinished || (atLogSize != null && atLogSize != session.log.size)) {
                it
            } else {
                graded = true
                scheduler.grade(it, grade)
            }
        }
        if (graded) countGrade(calendar.today(), +1)
        state
    }

    override suspend fun undoGrade(): ReviewState = reviewWrite { known ->
        var day: LocalDate? = null
        val state = changeReview(known) {
            // The grade is counted on the day it was given, which is the day its card carries.
            day = it.session?.log?.lastOrNull()?.let { last -> it.cards[last.before.key]?.lastReviewed }
            scheduler.undo(it)
        }
        day?.let { countGrade(it, -1) }
        state
    }

    private suspend fun <T> reviewWrite(block: suspend (Set<String>?) -> T): T {
        val known = items.first()
        return write { block(known) }
    }

    private suspend fun countGrade(day: LocalDate, by: Int) {
        val grades = (dao.gradesOn(day) ?: 0) + by
        if (grades > 0) dao.put(ReviewDayRow(day, grades)) else dao.deleteDay(day)
    }

    private suspend fun loadReview(known: Set<String>?): ReviewState {
        fun known(itemId: String) = known == null || itemId in known
        if (known != null) rename(known)
        val cards = dao.cards().filter { known(it.itemId) }.associate {
            val key = CardKey(it.itemId, it.direction)
            key to ReviewCard(key, it.kind, it.step, it.due, it.lastReviewed)
        }
        val session = dao.session() ?: return ReviewState(cards)
        return ReviewState(
            cards,
            ReviewSession(
                day = session.day,
                queue = dao.queue().filter { known(it.itemId) }.map { SessionEntry(CardKey(it.itemId, it.direction), it.relearn) },
                log = dao.log().map {
                    val key = CardKey(it.itemId, it.direction)
                    LogEntry(
                        SessionEntry(key, it.relearn),
                        it.grade,
                        ReviewCard(key, it.beforeKind, it.beforeStep, it.beforeDue, it.beforeLastReviewed),
                        it.startedRecallItemId?.let { id -> CardKey(id, it.startedRecallDirection!!) },
                    )
                },
            ),
        )
    }

    /**
     * Only inside a transaction. Moves the cards saved under an id the content gave up to the word's id now;
     * of two cards of one direction the one further up the ladder stays. A review session that holds such a
     * card is dropped: the next one is built from the cards. Done on every read, so a restored backup is
     * covered too.
     */
    private suspend fun rename(known: Set<String>) {
        val moves = renamed.filter { (old, new) -> old !in known && new in known }
        if (moves.isEmpty()) return
        val cards = dao.cards()
        val old = cards.filter { it.itemId in moves }
        if (old.isEmpty()) return
        if (dao.queue().any { it.itemId in moves } || dao.log().any { it.itemId in moves || it.startedRecallItemId in moves }) {
            dao.deleteSession()
            dao.deleteQueue()
            dao.deleteLogFrom(0)
        }
        val kept = cards.associateByTo(HashMap()) { it.itemId to it.direction }
        old.forEach { card ->
            val moved = card.copy(itemId = moves.getValue(card.itemId))
            dao.deleteCard(card.itemId, card.direction)
            val there = kept[moved.itemId to moved.direction]
            if (there == null || moved.step > there.step) {
                kept[moved.itemId to moved.direction] = moved
                dao.putCards(listOf(moved))
            }
        }
    }

    /** Only inside a transaction: loads, applies [change] and writes what differs. */
    private suspend fun changeReview(known: Set<String>?, change: (ReviewState) -> ReviewState): ReviewState {
        val old = loadReview(known)
        val new = change(old)
        if (new == old) return old

        (old.cards.keys - new.cards.keys).forEach { dao.deleteCard(it.itemId, it.direction) }
        dao.putCards(
            new.cards.values.filter { old.cards[it.key] != it }.map {
                CardRow(it.key.itemId, it.key.direction, it.kind, it.step, it.due, it.lastReviewed)
            },
        )

        val session = new.session
        if (session != old.session) {
            if (session == null) dao.deleteSession() else dao.put(SessionRow(session.day))
            dao.deleteQueue()
            dao.insertQueue(
                session?.queue.orEmpty().mapIndexed { i, e -> QueueRow(i, e.key.itemId, e.key.direction, e.relearn) },
            )
            val before = old.session?.log.orEmpty()
            val after = session?.log.orEmpty()
            var kept = 0
            while (kept < before.size && kept < after.size && before[kept] == after[kept]) kept++
            dao.deleteLogFrom(kept)
            dao.insertLog(after.drop(kept).mapIndexed { i, e -> logRow(kept + i, e) })
        }
        return new
    }

    private fun logRow(seq: Int, e: LogEntry) = LogRow(
        seq, e.entry.key.itemId, e.entry.key.direction, e.entry.relearn, e.grade,
        e.before.kind, e.before.step, e.before.due, e.before.lastReviewed,
        e.startedRecall?.itemId, e.startedRecall?.direction,
    )

    // Exercises

    override fun exercise(lessonId: String): Flow<ExerciseSession?> =
        observe("exercise_question") { loadExercise(lessonId) }

    private suspend fun loadExercise(lessonId: String): ExerciseSession? {
        val rows = dao.exercise(lessonId)
        if (rows.isEmpty()) return null
        return ExerciseSession(
            questions = rows.map { ExerciseQuestion(it.questionId, it.grammarId) },
            firstAnswers = rows.mapNotNull { row -> row.firstCorrect?.let { row.questionId to it } }.toMap(),
            retried = rows.filter { it.retried }.map { it.questionId }.toSet(),
        )
    }

    private suspend fun saveExercise(lessonId: String, session: ExerciseSession) {
        dao.deleteExercise(lessonId)
        dao.insertExercise(
            session.questions.mapIndexed { i, q ->
                ExerciseRow(lessonId, i, q.id, q.grammarId, session.firstAnswers[q.id], q.id in session.retried)
            },
        )
    }

    override suspend fun resumeOrStartExercise(
        lessonId: String,
        questions: List<ExerciseQuestion>,
    ): ExerciseSession = write {
        loadExercise(lessonId)?.takeIf { !it.isFinished && it.questions == questions }
            ?: ExerciseSession(questions).also { saveExercise(lessonId, it) }
    }

    override suspend fun restartExercise(
        lessonId: String,
        questions: List<ExerciseQuestion>,
    ): ExerciseSession = write { ExerciseSession(questions).also { saveExercise(lessonId, it) } }

    override suspend fun answerExercise(
        lessonId: String,
        questionId: String,
        retry: Boolean,
        correct: Boolean,
        shape: LessonShape,
    ): ExerciseSession? = write {
        val old = loadExercise(lessonId)
        if (old == null || old.current?.id != questionId || old.isRetry != retry) return@write old
        val new = old.answer(correct)
        saveExercise(lessonId, new)
        new.score?.let { record(lessonId, LessonPart.EXERCISES, it, shape) }
        new
    }

    // Reading and listening

    override fun comprehension(
        lessonId: String,
        part: LessonPart,
        questions: List<ComprehensionQuestion>,
    ): Flow<ComprehensionRecord?> =
        observe("comprehension", "comprehension_answer", "tapped_word") {
            dao.comprehension(lessonId, part)?.let {
                ComprehensionRecord(attempt(it, questions), it.position)
            }
        }

    private suspend fun attempt(row: ComprehensionRow?, questions: List<ComprehensionQuestion>): ComprehensionAttempt {
        if (row == null) return ComprehensionAttempt(questions)
        return ComprehensionAttempt(
            questions = questions,
            chosen = dao.answers(row.lessonId, row.part).associate { it.questionId to it.chosen },
            checked = row.checked,
            sawTranslationEarly = row.sawTranslationEarly,
            tappedWords = dao.tapped(row.lessonId, row.part).map { it.vocabId },
        )
    }

    override suspend fun updateComprehension(
        lessonId: String,
        part: LessonPart,
        questions: List<ComprehensionQuestion>,
        shape: LessonShape,
        change: (ComprehensionAttempt) -> ComprehensionAttempt,
    ): ComprehensionAttempt {
        requireComprehension(part)
        return write {
            val row = dao.comprehension(lessonId, part)
            val old = attempt(row, questions)
            val new = change(old)
            if (new == old) return@write old
            dao.put(ComprehensionRow(lessonId, part, new.checked, new.sawTranslationEarly, row?.position ?: 0))
            dao.deleteAnswers(lessonId, part)
            dao.putAnswers(new.chosen.map { (question, option) -> AnswerRow(lessonId, part, question, option) })
            dao.deleteTapped(lessonId, part)
            dao.insertTapped(new.tappedWords.mapIndexed { i, word -> TappedRow(lessonId, part, word, i) })
            // A content change can leave a checked attempt without all its questions; only a new check scores.
            if (new.checked && !old.checked) new.score?.let { record(lessonId, part, it, shape) }
            new
        }
    }

    override suspend fun saveReadingPosition(lessonId: String, position: Int) = write {
        val row = dao.comprehension(lessonId, LessonPart.READING)
            ?: ComprehensionRow(lessonId, LessonPart.READING, false, false, 0)
        dao.put(row.copy(position = position))
    }

    override suspend fun restartComprehension(lessonId: String, part: LessonPart) {
        requireComprehension(part)
        write {
            dao.deleteComprehension(lessonId, part)
            dao.deleteAnswers(lessonId, part)
            dao.deleteTapped(lessonId, part)
        }
    }

    private fun requireComprehension(part: LessonPart) =
        require(part == LessonPart.READING || part == LessonPart.LISTENING) { "$part has no questions" }

    // Writing

    override fun writingResults(character: String): Flow<List<SavedWriting>> =
        observe("writing_result") {
            dao.writing(character).map {
                SavedWriting(it.character, it.mode, it.mistakes, it.hintsUsed, it.skippedStrokes, it.day)
            }
        }

    override val writtenCharacters: Flow<Set<String>> =
        observe("writing_result") { dao.writtenCharacters(WritingMode.MEMORY).toSet() }

    override suspend fun saveWriting(
        character: String,
        result: WritingResult,
        lessonId: String?,
        required: Set<String>,
        shape: LessonShape?,
    ) {
        require(lessonId == null || shape != null) { "a lesson needs its shape" }
        write {
            dao.insert(
                WritingRow(
                    character, result.mode, result.mistakes, result.hintsUsed, result.skippedStrokes,
                    calendar.today(),
                ),
            )
            // Tracing is learning: only what was written from memory is practice.
            if (lessonId != null && shape != null && result.mode == WritingMode.MEMORY) {
                val written = dao.writtenCharacters(WritingMode.MEMORY).toSet()
                changeLesson(lessonId) { it.recordWriting(written, required, shape) }
            }
        }
    }

    // Speaking

    private fun practice(row: PhraseRow) = PhrasePractice(row.attempted, row.mismatches, row.hasUnrecognized)

    override fun speaking(lessonId: String): Flow<Map<String, SavedPhrase>> =
        observe("speaking_phrase") {
            dao.phrases(lessonId).associate { it.phraseId to SavedPhrase(practice(it), it.assessment) }
        }

    override suspend fun updatePhrase(
        lessonId: String,
        phraseId: String,
        phrases: Set<String>,
        shape: LessonShape,
        change: (PhrasePractice) -> PhrasePractice,
    ): PhrasePractice = write { changePhrase(lessonId, phraseId, phrases, shape, null, change) }

    override suspend fun assessPhrase(
        lessonId: String,
        phraseId: String,
        assessment: SelfAssessment,
        phrases: Set<String>,
        shape: LessonShape,
    ) {
        write { changePhrase(lessonId, phraseId, phrases, shape, assessment) { it.selfAssessed() } }
    }

    private suspend fun changePhrase(
        lessonId: String,
        phraseId: String,
        phrases: Set<String>,
        shape: LessonShape,
        assessment: SelfAssessment?,
        change: (PhrasePractice) -> PhrasePractice,
    ): PhrasePractice {
        val rows = dao.phrases(lessonId)
        val row = rows.firstOrNull { it.phraseId == phraseId }
        val old = row?.let(::practice) ?: PhrasePractice()
        val new = change(old)
        val kept = assessment ?: row?.assessment
        if (new == old && kept == row?.assessment) return old
        dao.put(
            PhraseRow(
                lessonId, phraseId, new.attempted, new.mismatches, new.hasUnrecognized, kept, calendar.today(),
            ),
        )
        val attempted = rows.filter { it.attempted }.map { it.phraseId }.toMutableSet()
        if (new.attempted) attempted += phraseId
        changeLesson(lessonId) { it.recordSpeaking(attempted, phrases, shape) }
        return new
    }

    // Where to continue

    override val lastOpened: Flow<LastOpened?> =
        observe("last_opened") { dao.lastOpened()?.let { LastOpened(it.lessonId, it.part, it.position) } }

    override suspend fun setLastOpened(opened: LastOpened) =
        write { dao.put(LastOpenedRow(opened.lessonId, opened.part, opened.position)) }
}
