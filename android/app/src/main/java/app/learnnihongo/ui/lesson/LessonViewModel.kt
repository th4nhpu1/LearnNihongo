package app.learnnihongo.ui.lesson

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.overview
import app.learnnihongo.ui.ContentViewModel

data class LessonState(val overview: LessonOverview, val descriptions: Map<LessonPart, String>)

// What a lesson's vocabulary covers is not in the content files.
private val vocabTopics = mapOf("l01" to "Người, nghề nghiệp, quốc tịch")

fun lessonState(content: Content, lessonId: String, saved: Map<String, LessonProgress>): LessonState? {
    val lesson = content.lesson(lessonId) ?: return null
    val descriptions = mapOf(
        LessonPart.VOCABULARY to (vocabTopics[lesson.id] ?: "${lesson.vocab.size} từ"),
        LessonPart.GRAMMAR to "Mẫu câu " + (lesson.grammar.firstOrNull()?.title ?: ""),
        LessonPart.KANJI to "Âm đọc và Hán Việt",
        LessonPart.EXERCISES to "Điền trợ từ",
        LessonPart.READING to lesson.reading.title,
        LessonPart.LISTENING to lesson.listening.title,
        LessonPart.SPEAKING to "Chào và tự giới thiệu",
        LessonPart.WRITING to "Theo thứ tự nét",
    )
    return LessonState(overview(lesson, saved), descriptions)
}

class LessonViewModel(container: AppContainer, lessonId: String) :
    ContentViewModel<LessonState?>(container, { content, saved, _ -> lessonState(content, lessonId, saved) })
