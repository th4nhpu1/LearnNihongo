package app.learnnihongo.ui

import android.net.Uri
import app.learnnihongo.core.lesson.LessonPart

/** Routes. */
object Routes {
    const val TODAY = "today"
    const val PATH = "path"
    const val SOURCES = "sources"

    /** "Nạp bài mới". */
    const val IMPORT = "lesson-import"

    const val LESSON = "lesson/{lessonId}"
    fun lesson(lessonId: String) = "lesson/$lessonId"

    /** S01, when opened from a screen; the first run shows it outside the graph. */
    const val SETUP = "setup/{lessonId}"
    fun setup(lessonId: String) = "setup/$lessonId"

    /** S15, one route for each tab. */
    const val VOCAB_LIST = "words-vocab/{lessonId}"
    const val KANJI_LIST = "words-kanji/{lessonId}"

    /** S05 at [point] is a look at the rule from a question of S09. */
    const val GRAMMAR = "grammar/{lessonId}?point={point}"
    fun grammarPoint(lessonId: String, grammarId: String) = "grammar/$lessonId?point=${Uri.encode(grammarId)}"

    /** S06 for one word or kanji. Without an item the screen says it was not found. */
    const val WORD = "word/{lessonId}?item={itemId}"
    fun word(lessonId: String, itemId: String) = "word/$lessonId?item=${Uri.encode(itemId)}"

    /** S07. Without [char] the screen goes through the lesson's kanji. */
    const val WRITE = "write/{lessonId}?char={char}"
    fun write(lessonId: String, char: String? = null) =
        if (char == null) "write/$lessonId" else "write/$lessonId?char=${Uri.encode(char)}"

    const val SPEAKING = "speaking/{lessonId}"
    const val EXERCISE = "exercise/{lessonId}"
    const val REVIEW = "review/{lessonId}"
    fun review(lessonId: String) = "review/$lessonId"
    const val READING = "reading/{lessonId}"
    const val LISTENING = "listening/{lessonId}"

    fun part(part: LessonPart, lessonId: String): String = when (part) {
        LessonPart.VOCABULARY -> VOCAB_LIST
        LessonPart.GRAMMAR -> "grammar/{lessonId}"
        LessonPart.KANJI -> KANJI_LIST
        LessonPart.EXERCISES -> EXERCISE
        LessonPart.READING -> READING
        LessonPart.LISTENING -> LISTENING
        LessonPart.SPEAKING -> SPEAKING
        LessonPart.WRITING -> "write/{lessonId}"
    }.replace("{lessonId}", lessonId)
}
