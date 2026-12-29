package app.learnnihongo.ui.path

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.UpcomingLesson
import app.learnnihongo.data.UpcomingLessons
import app.learnnihongo.data.currentLesson
import app.learnnihongo.data.overview
import app.learnnihongo.ui.StudyViewModel

/** The picture of a lesson's card: a kanji or a few kana, and its Hán Việt when it has one. */
data class LessonGlyph(val text: String, val hanViet: String? = null)

data class PathState(
    val lessons: List<LessonOverview>,
    val currentId: String,
    val upcoming: List<UpcomingLesson>,
    /** By lesson id; a lesson without kanji or words has none. */
    val glyphs: Map<String, LessonGlyph> = emptyMap(),
)

/**
 * The design's picture while the lesson is the one the design drew it for; else the lesson's first kanji,
 * else the start of its first word.
 */
fun lessonGlyph(content: Content, lesson: Lesson): LessonGlyph? {
    if (lesson.number == 1 && lesson.title == "Giới thiệu bản thân") return LessonGlyph("人", "NHÂN")
    UpcomingLessons.firstOrNull { it.number == lesson.number && it.title == lesson.title }
        ?.let { return LessonGlyph(it.glyph, it.hanViet) }
    lesson.kanji.firstNotNullOfOrNull { content.kanjiById[it] }
        ?.let { return LessonGlyph(it.char, it.hv.firstOrNull()?.uppercase()) }
    return lesson.vocab.firstNotNullOfOrNull { content.vocabById[it] }?.let { LessonGlyph(it.kana.take(2)) }
}

fun pathState(
    content: Content,
    saved: Map<String, LessonProgress>,
    unavailable: Set<LessonPart> = emptySet(),
): PathState {
    val lessons = content.lessons.sortedBy { it.number }.map { overview(it, saved, unavailable) }
    val numbers = lessons.map { it.lesson.number }.toSet()
    return PathState(
        lessons = lessons,
        currentId = currentLesson(content.lessons, saved, unavailable).lesson.id,
        upcoming = UpcomingLessons.filterNot { it.number in numbers },
        glyphs = content.lessons.mapNotNull { l -> lessonGlyph(content, l)?.let { l.id to it } }.toMap(),
    )
}

class PathViewModel(container: AppContainer) :
    StudyViewModel<PathState>(container, { content, p -> pathState(content, p.saved, p.unavailable) })
