package app.learnnihongo.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.strokes.WritingMode
import java.time.LocalDate

@Dao
interface ProgressDao {
    // Lessons
    @Query("SELECT * FROM lesson_progress")
    suspend fun lessons(): List<LessonRow>

    @Query("SELECT * FROM part_progress")
    suspend fun parts(): List<PartRow>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun lesson(lessonId: String): LessonRow?

    @Query("SELECT * FROM part_progress WHERE lessonId = :lessonId")
    suspend fun parts(lessonId: String): List<PartRow>

    @Upsert
    suspend fun put(row: LessonRow)

    @Upsert
    suspend fun put(rows: List<PartRow>)

    @Query("DELETE FROM part_progress WHERE lessonId = :lessonId AND part = :part")
    suspend fun deletePart(lessonId: String, part: LessonPart)

    // Review
    @Query("SELECT * FROM review_card")
    suspend fun cards(): List<CardRow>

    @Upsert
    suspend fun putCards(rows: List<CardRow>)

    @Query("DELETE FROM review_card WHERE itemId = :itemId AND direction = :direction")
    suspend fun deleteCard(itemId: String, direction: Direction)

    @Query("SELECT * FROM review_session WHERE id = 0")
    suspend fun session(): SessionRow?

    @Query("SELECT * FROM review_queue ORDER BY position")
    suspend fun queue(): List<QueueRow>

    @Query("SELECT * FROM review_log ORDER BY seq")
    suspend fun log(): List<LogRow>

    @Upsert
    suspend fun put(row: SessionRow)

    @Query("DELETE FROM review_session")
    suspend fun deleteSession()

    @Query("DELETE FROM review_queue")
    suspend fun deleteQueue()

    @Insert
    suspend fun insertQueue(rows: List<QueueRow>)

    @Query("DELETE FROM review_log WHERE seq >= :from")
    suspend fun deleteLogFrom(from: Int)

    @Insert
    suspend fun insertLog(rows: List<LogRow>)

    @Query("SELECT * FROM review_day")
    suspend fun reviewDays(): List<ReviewDayRow>

    @Query("SELECT grades FROM review_day WHERE day = :day")
    suspend fun gradesOn(day: LocalDate): Int?

    @Upsert
    suspend fun put(row: ReviewDayRow)

    @Query("DELETE FROM review_day WHERE day = :day")
    suspend fun deleteDay(day: LocalDate)

    // Exercises
    @Query("SELECT * FROM exercise_question WHERE lessonId = :lessonId ORDER BY position")
    suspend fun exercise(lessonId: String): List<ExerciseRow>

    @Query("DELETE FROM exercise_question WHERE lessonId = :lessonId")
    suspend fun deleteExercise(lessonId: String)

    @Insert
    suspend fun insertExercise(rows: List<ExerciseRow>)

    // Reading and listening
    @Query("SELECT * FROM comprehension WHERE lessonId = :lessonId AND part = :part")
    suspend fun comprehension(lessonId: String, part: LessonPart): ComprehensionRow?

    @Query("SELECT * FROM comprehension_answer WHERE lessonId = :lessonId AND part = :part")
    suspend fun answers(lessonId: String, part: LessonPart): List<AnswerRow>

    @Query("SELECT * FROM tapped_word WHERE lessonId = :lessonId AND part = :part ORDER BY position")
    suspend fun tapped(lessonId: String, part: LessonPart): List<TappedRow>

    @Upsert
    suspend fun put(row: ComprehensionRow)

    @Upsert
    suspend fun putAnswers(rows: List<AnswerRow>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTapped(rows: List<TappedRow>)

    @Query("DELETE FROM comprehension WHERE lessonId = :lessonId AND part = :part")
    suspend fun deleteComprehension(lessonId: String, part: LessonPart)

    @Query("DELETE FROM comprehension_answer WHERE lessonId = :lessonId AND part = :part")
    suspend fun deleteAnswers(lessonId: String, part: LessonPart)

    @Query("DELETE FROM tapped_word WHERE lessonId = :lessonId AND part = :part")
    suspend fun deleteTapped(lessonId: String, part: LessonPart)

    // Writing
    @Insert
    suspend fun insert(row: WritingRow)

    @Query("SELECT * FROM writing_result WHERE character = :character ORDER BY id")
    suspend fun writing(character: String): List<WritingRow>

    @Query("SELECT DISTINCT character FROM writing_result WHERE mode = :mode")
    suspend fun writtenCharacters(mode: WritingMode): List<String>

    // Speaking
    @Query("SELECT * FROM speaking_phrase WHERE lessonId = :lessonId")
    suspend fun phrases(lessonId: String): List<PhraseRow>

    @Upsert
    suspend fun put(row: PhraseRow)

    // Last opened
    @Query("SELECT * FROM last_opened WHERE id = 0")
    suspend fun lastOpened(): LastOpenedRow?

    @Upsert
    suspend fun put(row: LastOpenedRow)
}
