package app.learnnihongo.data

import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.core.lesson.ComprehensionQuestion
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.ExerciseSession
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.speech.PhrasePractice
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.ReviewState
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** UC07 step 4: "ổn" or "cần luyện thêm". */
enum class SelfAssessment { GOOD, NEEDS_PRACTICE }

data class SavedPhrase(val practice: PhrasePractice, val assessment: SelfAssessment?)

data class SavedWriting(
    val character: String,
    val mode: WritingMode,
    val mistakes: Int,
    val hintsUsed: Int,
    val skippedStrokes: Int,
    val day: LocalDate,
)

/** [position] is the reading position: the index of a sentence. */
data class ComprehensionRecord(val attempt: ComprehensionAttempt, val position: Int)

/** UC03 5b. What [position] counts is up to the part's screen. */
data class LastOpened(val lessonId: String, val part: LessonPart?, val position: Int = 0)

/**
 * Everything the app saves. Each call is one transaction that reads, applies the rule from :core and
 * writes, so two quick calls cannot lose one another. Flows emit the saved value and every change.
 */
interface StudyRepository : ProgressRepository {
    /** The current study day; emits again after 04:00 and after [refresh] when the day changed. */
    val today: Flow<LocalDate>

    /** Call when the app returns to the foreground, so that the study day is read again at once. */
    fun refresh()

    // Review (UC09). Use core's Scheduler on the state for the current card, previews and summary.

    val reviewState: Flow<ReviewState>

    /** UC03 step 6: marks Từ vựng or Kanji done and queues [itemIds], both or neither. */
    suspend fun markLearned(lessonId: String, part: LessonPart, shape: LessonShape, itemIds: List<String>)

    /** S06 "thêm vào ôn tập". An item already queued keeps its schedule. */
    suspend fun addToReview(itemId: String, kind: ItemKind)

    /** Keeps today's unfinished session, else starts one. The session is null when nothing is due. */
    suspend fun resumeOrStartReview(): ReviewState

    /** Always starts a new session, for another 50 cards. */
    suspend fun startReview(): ReviewState

    /**
     * Saves card, session and log together. Pass the session's log size as shown on screen in
     * [atLogSize] so that a second tap on the same card does nothing.
     */
    suspend fun grade(grade: Grade, atLogSize: Int? = null): ReviewState

    suspend fun undoGrade(): ReviewState

    /** Number of grades per study day. */
    val reviewDays: Flow<Map<LocalDate, Int>>

    // Exercises (UC08)

    fun exercise(lessonId: String): Flow<ExerciseSession?>

    /** The unfinished saved session over the same questions, else a new one. */
    suspend fun resumeOrStartExercise(lessonId: String, questions: List<ExerciseQuestion>): ExerciseSession

    suspend fun restartExercise(lessonId: String, questions: List<ExerciseQuestion>): ExerciseSession

    /**
     * Applies an answer only while [questionId] is current in the same round ([retry]). The answer
     * that finishes the session also records the score on the lesson.
     */
    suspend fun answerExercise(
        lessonId: String,
        questionId: String,
        retry: Boolean,
        correct: Boolean,
        shape: LessonShape,
    ): ExerciseSession?

    // Reading and listening (UC16, UC17). [part] is READING or LISTENING.

    /** Null before anything was saved. */
    fun comprehension(
        lessonId: String,
        part: LessonPart,
        questions: List<ComprehensionQuestion>,
    ): Flow<ComprehensionRecord?>

    /**
     * For example `updateComprehension(id, part, questions, shape) { it.choose("q1", 2) }`.
     * The change that checks the attempt also records the score on the lesson.
     */
    suspend fun updateComprehension(
        lessonId: String,
        part: LessonPart,
        questions: List<ComprehensionQuestion>,
        shape: LessonShape,
        change: (ComprehensionAttempt) -> ComprehensionAttempt,
    ): ComprehensionAttempt

    suspend fun saveReadingPosition(lessonId: String, position: Int)

    /** Clears answers, translation, tapped words and position. Scores stay. */
    suspend fun restartComprehension(lessonId: String, part: LessonPart)

    // Writing (UC05)

    fun writingResults(character: String): Flow<List<SavedWriting>>

    /** Those finished from memory at least once; a traced character is not practised yet. */
    val writtenCharacters: Flow<Set<String>>

    /**
     * Saves a finished character. With a [lessonId] it also marks Viết once every character of
     * [required] (the lesson's kanji with stroke data) has a result from memory.
     */
    suspend fun saveWriting(
        character: String,
        result: WritingResult,
        lessonId: String? = null,
        required: Set<String> = emptySet(),
        shape: LessonShape? = null,
    )

    // Speaking (UC06, UC07)

    /** By phrase id. */
    fun speaking(lessonId: String): Flow<Map<String, SavedPhrase>>

    /** For example `updatePhrase(id, "p1", all, shape) { it.recognized(match) }`. */
    suspend fun updatePhrase(
        lessonId: String,
        phraseId: String,
        phrases: Set<String>,
        shape: LessonShape,
        change: (PhrasePractice) -> PhrasePractice,
    ): PhrasePractice

    suspend fun assessPhrase(
        lessonId: String,
        phraseId: String,
        assessment: SelfAssessment,
        phrases: Set<String>,
        shape: LessonShape,
    )

    // Where to continue

    val lastOpened: Flow<LastOpened?>

    suspend fun setLastOpened(opened: LastOpened)
}
