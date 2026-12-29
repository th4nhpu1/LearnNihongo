package app.learnnihongo.data

import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps progress while the process lives. To be replaced by the Room implementation. */
class InMemoryProgressRepository : ProgressRepository {
    private val lessonState = MutableStateFlow(emptyMap<String, LessonProgress>())
    private val reviewState = MutableStateFlow(emptyDeck)

    override val lessons: Flow<Map<String, LessonProgress>> = lessonState
    override val review: Flow<ReviewOverview> = reviewState

    override suspend fun updateLesson(lessonId: String, change: (LessonProgress) -> LessonProgress) {
        lessonState.update { it + (lessonId to change(it[lessonId] ?: LessonProgress())) }
    }

    /** Sample state for the debug gallery and tests. */
    fun seed(lessons: Map<String, LessonProgress>, review: ReviewOverview) {
        lessonState.value = lessons
        reviewState.value = review
    }

    private companion object {
        val emptyDeck = ReviewOverview(0, 0, 0, null, 0, false)
    }
}
