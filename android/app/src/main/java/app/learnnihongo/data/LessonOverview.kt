package app.learnnihongo.data

import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape

/** A lesson with its saved progress, as S02 to S04 show it. */
data class LessonOverview(
    val lesson: Lesson,
    val progress: LessonProgress = LessonProgress(),
    /** From Availability: the parts that cannot be done on this phone right now. */
    val unavailable: Set<LessonPart> = emptySet(),
) {
    val shape: LessonShape = LessonShape.of(hasKanji = lesson.kanji.isNotEmpty(), unavailable = unavailable)
    val parts: List<LessonPart> = LessonPart.entries.filter { it in shape.parts }
    val total: Int get() = parts.size
    val done: Int get() = parts.count(::isDone)
    val completed: Boolean get() = progress.completed
    val started: Boolean get() = progress.parts.isNotEmpty()

    /** The first part that is not done, in study order; null when the lesson is completed. */
    val next: LessonPart? get() = progress.nextPart(shape)

    fun isDone(part: LessonPart): Boolean = progress.part(part).done

    fun isBegun(part: LessonPart): Boolean = part in progress.parts
}

fun overview(lesson: Lesson, saved: Map<String, LessonProgress>, unavailable: Set<LessonPart> = emptySet()) =
    LessonOverview(lesson, saved[lesson.id] ?: LessonProgress(), unavailable)

/** Where "Học tiếp" goes: the first lesson that is not completed, else the last one. */
fun currentLesson(
    lessons: List<Lesson>,
    saved: Map<String, LessonProgress>,
    unavailable: Set<LessonPart> = emptySet(),
): LessonOverview {
    val all = lessons.sortedBy { it.number }.map { overview(it, saved, unavailable) }
    return all.firstOrNull { !it.completed } ?: all.last()
}
