package app.learnnihongo.data

import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape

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
