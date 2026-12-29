package app.learnnihongo.data

import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/**
 * The one place that settles lessons: after the content changes (a lesson was added or removed), after
 * progress is saved and when the phone can do more or less. Never returns.
 */
suspend fun StudyRepository.keepLessonsSettled(content: ContentRepository, unavailable: Flow<Set<LessonPart>>) {
    content.changes.collectLatest {
        val loaded = content.content().getOrNull()?.lessons ?: return@collectLatest
        combine(lessons, unavailable, ::Pair).collect { (saved, lost) -> settleLessons(loaded, saved, lost) }
    }
}

/**
 * Completes the lessons whose remaining parts can no longer be done on this phone. Nothing else would:
 * a lesson is otherwise only checked when one of its parts is saved.
 */
suspend fun StudyRepository.settleLessons(
    lessons: List<Lesson>,
    saved: Map<String, LessonProgress>,
    unavailable: Set<LessonPart>,
) {
    lessons.forEach { lesson ->
        val progress = saved[lesson.id] ?: return@forEach
        val shape = LessonShape.of(lesson.kanji.isNotEmpty(), unavailable)
        if (progress.settle(shape) != progress) updateLesson(lesson.id) { it.settle(shape) }
    }
}
