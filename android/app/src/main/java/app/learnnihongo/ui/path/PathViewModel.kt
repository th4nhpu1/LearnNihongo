package app.learnnihongo.ui.path

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.currentLesson
import app.learnnihongo.data.overview
import app.learnnihongo.ui.StudyViewModel

/** The picture of a lesson's card: a kanji or a few kana, and its Hán Việt when it has one. */
data class LessonGlyph(val text: String, val hanViet: String? = null)

data class PathState(
    val lessons: List<LessonOverview>,
    val currentId: String,
    /** By lesson id; a lesson without kanji or words has none. */
    val glyphs: Map<String, LessonGlyph> = emptyMap(),
)

/** Lessons whose first kanji does not stand for them, by number and title, so an imported replacement gets its own. */
private val chosenGlyphs = mapOf(
    (1 to "Giới thiệu bản thân") to LessonGlyph("人", "NHÂN"),
    (2 to "Cái này, cái đó") to LessonGlyph("これ"),
    (3 to "Địa điểm và giá tiền") to LessonGlyph("円", "VIÊN"),
    (4 to "Mấy giờ rồi") to LessonGlyph("時", "THỜI"),
    (5 to "Một ngày của tôi") to LessonGlyph("朝", "TRIÊU"),
)

/** The chosen picture, else the lesson's first kanji, else the start of its first word. */
fun lessonGlyph(content: Content, lesson: Lesson): LessonGlyph? {
    chosenGlyphs[lesson.number to lesson.title]?.let { return it }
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
    return PathState(
        lessons = lessons,
        currentId = currentLesson(content.lessons, saved, unavailable).lesson.id,
        glyphs = content.lessons.mapNotNull { l -> lessonGlyph(content, l)?.let { l.id to it } }.toMap(),
    )
}

class PathViewModel(container: AppContainer) :
    StudyViewModel<PathState>(container, { content, p -> pathState(content, p.saved, p.unavailable) })
