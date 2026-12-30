package app.learnnihongo.ui.lesson

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.overview
import app.learnnihongo.ui.StudyViewModel

data class LessonState(val overview: LessonOverview, val descriptions: Map<LessonPart, String>)

fun lessonState(
    content: Content,
    lessonId: String,
    saved: Map<String, LessonProgress>,
    unavailable: Set<LessonPart> = emptySet(),
): LessonState? {
    val lesson = content.lesson(lessonId) ?: return null
    val descriptions = mapOf(
        LessonPart.VOCABULARY to ("${lesson.vocab.size} từ"),
        LessonPart.GRAMMAR to "Mẫu câu: " + (lesson.grammar.firstOrNull()?.title ?: ""),
        LessonPart.KANJI to "Âm đọc và Hán Việt",
        LessonPart.EXERCISES to "${lesson.exercises.size} câu",
        LessonPart.READING to lesson.reading.title,
        LessonPart.LISTENING to lesson.listening.title,
        LessonPart.SPEAKING to "${lesson.speaking.size} câu",
        LessonPart.WRITING to "Theo thứ tự nét",
    )
    return LessonState(overview(lesson, saved, unavailable), descriptions)
}

class LessonViewModel(container: AppContainer, lessonId: String) :
    StudyViewModel<LessonState?>(
        container,
        { content, p -> lessonState(content, lessonId, p.saved, p.unavailable) },
    )
