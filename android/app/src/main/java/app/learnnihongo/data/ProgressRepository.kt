package app.learnnihongo.data

import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import kotlinx.coroutines.flow.Flow

/**
 * Saved study progress. The rules live in :core ([LessonProgress]); this only keeps the values.
 * Room will implement it; [InMemoryProgressRepository] forgets on exit.
 */
interface ProgressRepository {
    /** By lesson id; a lesson that was never touched is absent. */
    val lessons: Flow<Map<String, LessonProgress>>

    /** Counts for S02, recomputed when the deck changes. */
    val review: Flow<ReviewOverview>

    /**
     * Applies one change atomically, for example
     * `updateLesson("l01") { it.markGrammarUnderstood(LessonShape.of(hasKanji = true)) }`.
     */
    suspend fun updateLesson(lessonId: String, change: (LessonProgress) -> LessonProgress)
}
