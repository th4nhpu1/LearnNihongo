package app.learnnihongo.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** Whole tables, for backup and restore. The running exam is left out: a restore only discards it. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM lesson_progress ORDER BY lessonId")
    suspend fun lessons(): List<LessonRow>

    @Insert
    suspend fun insertLessons(rows: List<LessonRow>)

    @Query("DELETE FROM lesson_progress")
    suspend fun deleteLessons()

    @Query("SELECT * FROM part_progress ORDER BY lessonId, part")
    suspend fun parts(): List<PartRow>

    @Insert
    suspend fun insertParts(rows: List<PartRow>)

    @Query("DELETE FROM part_progress")
    suspend fun deleteParts()

    @Query("SELECT * FROM review_card ORDER BY itemId, direction")
    suspend fun cards(): List<CardRow>

    @Insert
    suspend fun insertCards(rows: List<CardRow>)

    @Query("DELETE FROM review_card")
    suspend fun deleteCards()

    @Query("SELECT * FROM review_session ORDER BY id")
    suspend fun sessions(): List<SessionRow>

    @Insert
    suspend fun insertSessions(rows: List<SessionRow>)

    @Query("DELETE FROM review_session")
    suspend fun deleteSessions()

    @Query("SELECT * FROM review_queue ORDER BY position")
    suspend fun queue(): List<QueueRow>

    @Insert
    suspend fun insertQueue(rows: List<QueueRow>)

    @Query("DELETE FROM review_queue")
    suspend fun deleteQueue()

    @Query("SELECT * FROM review_log ORDER BY seq")
    suspend fun log(): List<LogRow>

    @Insert
    suspend fun insertLog(rows: List<LogRow>)

    @Query("DELETE FROM review_log")
    suspend fun deleteLog()

    @Query("SELECT * FROM review_day ORDER BY day")
    suspend fun reviewDays(): List<ReviewDayRow>

    @Insert
    suspend fun insertReviewDays(rows: List<ReviewDayRow>)

    @Query("DELETE FROM review_day")
    suspend fun deleteReviewDays()

    @Query("SELECT * FROM exercise_question ORDER BY lessonId, position")
    suspend fun exercises(): List<ExerciseRow>

    @Insert
    suspend fun insertExercises(rows: List<ExerciseRow>)

    @Query("DELETE FROM exercise_question")
    suspend fun deleteExercises()

    @Query("SELECT * FROM comprehension ORDER BY lessonId, part")
    suspend fun comprehensions(): List<ComprehensionRow>

    @Insert
    suspend fun insertComprehensions(rows: List<ComprehensionRow>)

    @Query("DELETE FROM comprehension")
    suspend fun deleteComprehensions()

    @Query("SELECT * FROM comprehension_answer ORDER BY lessonId, part, questionId")
    suspend fun answers(): List<AnswerRow>

    @Insert
    suspend fun insertAnswers(rows: List<AnswerRow>)

    @Query("DELETE FROM comprehension_answer")
    suspend fun deleteAnswers()

    @Query("SELECT * FROM tapped_word ORDER BY lessonId, part, position, vocabId")
    suspend fun tapped(): List<TappedRow>

    @Insert
    suspend fun insertTapped(rows: List<TappedRow>)

    @Query("DELETE FROM tapped_word")
    suspend fun deleteTapped()

    @Query("SELECT * FROM writing_result ORDER BY id")
    suspend fun writing(): List<WritingRow>

    @Insert
    suspend fun insertWriting(rows: List<WritingRow>)

    @Query("DELETE FROM writing_result")
    suspend fun deleteWriting()

    @Query("SELECT * FROM speaking_phrase ORDER BY lessonId, phraseId")
    suspend fun phrases(): List<PhraseRow>

    @Insert
    suspend fun insertPhrases(rows: List<PhraseRow>)

    @Query("DELETE FROM speaking_phrase")
    suspend fun deletePhrases()

    @Query("SELECT * FROM last_opened ORDER BY id")
    suspend fun lastOpened(): List<LastOpenedRow>

    @Insert
    suspend fun insertLastOpened(rows: List<LastOpenedRow>)

    @Query("DELETE FROM last_opened")
    suspend fun deleteLastOpened()

    @Query("SELECT * FROM exam_attempt ORDER BY id")
    suspend fun attempts(): List<ExamAttemptRow>

    @Insert
    suspend fun insertAttempts(rows: List<ExamAttemptRow>)

    @Query("DELETE FROM exam_attempt")
    suspend fun deleteAttempts()

    @Query("SELECT * FROM exam_taken ORDER BY examId")
    suspend fun taken(): List<ExamTakenRow>

    @Insert
    suspend fun insertTaken(rows: List<ExamTakenRow>)

    @Query("DELETE FROM exam_taken")
    suspend fun deleteTaken()

    @Query("DELETE FROM exam_session")
    suspend fun deleteExamSession()
}
