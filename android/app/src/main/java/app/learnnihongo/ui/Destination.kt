package app.learnnihongo.ui

import app.learnnihongo.core.lesson.LessonPart

/** Routes. Those with a [Placeholder] are screens still to be built. */
object Routes {
    const val TODAY = "today"
    const val PATH = "path"
    const val LESSON = "lesson/{lessonId}"
    fun lesson(lessonId: String) = "lesson/$lessonId"

    /** S06 for one word or kanji. Without an item the screen says it was not found. */
    const val WORD = "word/{lessonId}?item={itemId}"
    fun word(lessonId: String, itemId: String) = "word/$lessonId?item=${android.net.Uri.encode(itemId)}"

    /** S07 for one character; without it, the lesson's own set. */
    const val WRITE = "write/{lessonId}?char={char}"
    fun write(lessonId: String, char: String) = "write/$lessonId?char=${android.net.Uri.encode(char)}"

    /** S05 at [point] is a look at the rule from a question of S09. */
    const val GRAMMAR = "grammar/{lessonId}?point={point}"
    fun grammarPoint(lessonId: String, grammarId: String) = "grammar/$lessonId?point=${android.net.Uri.encode(grammarId)}"

    const val SOURCES = "sources"

    fun placeholder(screen: Placeholder, lessonId: String) = "${screen.route}/$lessonId"

    fun part(part: LessonPart, lessonId: String) = placeholder(
        when (part) {
            LessonPart.VOCABULARY -> Placeholder.VOCAB_LIST
            LessonPart.GRAMMAR -> Placeholder.GRAMMAR
            LessonPart.KANJI -> Placeholder.KANJI_LIST
            LessonPart.EXERCISES -> Placeholder.EXERCISE
            LessonPart.READING -> Placeholder.READING
            LessonPart.LISTENING -> Placeholder.LISTENING
            LessonPart.SPEAKING -> Placeholder.SPEAKING
            LessonPart.WRITING -> Placeholder.WRITING
        },
        lessonId,
    )
}

/** In scope for the first version but not built yet. Replace each with its real screen. */
enum class Placeholder(val route: String, val code: String, val title: String, val part: LessonPart?) {
    SETUP("setup", "S01", "Chuẩn bị", null),
    GRAMMAR("grammar", "S05", "Ngữ pháp", LessonPart.GRAMMAR),
    WORD_DETAIL("word", "S06", "Chi tiết từ", null),
    WRITING("writing", "S07", "Viết", LessonPart.WRITING),
    SPEAKING("speaking", "S08", "Nói", LessonPart.SPEAKING),
    EXERCISE("exercise", "S09", "Bài tập ngữ pháp", LessonPart.EXERCISES),
    REVIEW("review", "S10", "Ôn tập", null),
    READING("reading", "S13", "Đọc", LessonPart.READING),
    LISTENING("listening", "S14", "Nghe", LessonPart.LISTENING),
    VOCAB_LIST("words-vocab", "S15", "Danh sách từ: Từ vựng", LessonPart.VOCABULARY),
    KANJI_LIST("words-kanji", "S15", "Danh sách từ: Kanji", LessonPart.KANJI),
}
