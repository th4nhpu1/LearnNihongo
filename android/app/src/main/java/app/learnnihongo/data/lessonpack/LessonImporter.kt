package app.learnnihongo.data.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lessonpack.Issue
import kotlinx.coroutines.flow.StateFlow

/** A lesson file the learner added. [problems] is empty when the lesson loads. */
data class AddedLesson(val number: Int, val title: String, val problems: List<String> = emptyList()) {
    val broken: Boolean get() = problems.isNotEmpty()
}

/** The bundled lessons and the added ones that load, as one content, and the state of every added file. */
data class LessonLibrary(val content: Content, val added: List<AddedLesson>) {
    val broken: List<AddedLesson> get() = added.filter { it.broken }
}

/** What a pasted or picked text would add. Nothing is saved yet. */
data class LessonPreview(
    /** The text that [LessonImporter.install] takes. */
    val source: String,
    val number: Int,
    val title: String,
    val words: Int = 0,
    val newWords: Int = 0,
    val kanji: Int = 0,
    val grammar: Int = 0,
    val exercises: Int = 0,
    val readingSentences: Int = 0,
    val dialogueLines: Int = 0,
    val phrases: Int = 0,
    val errors: List<Issue> = emptyList(),
    val warnings: List<Issue> = emptyList(),
    /** An added lesson with this number exists and would be replaced. Progress is kept. */
    val replaces: Boolean = false,
) {
    val canInstall: Boolean get() = errors.isEmpty()
}

sealed interface LessonChange {
    data class Done(val number: Int) : LessonChange

    /** Nothing changed. [reasons] are Vietnamese sentences for the screen. */
    data class Refused(val reasons: List<String>) : LessonChange
}

/**
 * Adding lessons on the phone, without a network: preview a text, then install it. All texts shown are
 * Vietnamese. The screen reads a picked file as UTF-8 and passes its text here.
 */
interface LessonImporter {
    /** Goes up after every change; collect it to read the content again. */
    val changes: StateFlow<Int>

    suspend fun added(): List<AddedLesson>

    suspend fun preview(text: String): LessonPreview

    /** Checks the text again, then saves it in one step. */
    suspend fun install(text: String): LessonChange

    /** Only the last added lesson that loads can be removed, so the path keeps no gap. Progress stays. */
    suspend fun remove(number: Int): LessonChange

    /** The saved text of an added lesson, to correct or copy it; null when there is none. */
    suspend fun source(number: Int): String?

    /** The request to paste into an AI assistant so that it writes the next lesson. */
    suspend fun prompt(): String
}
