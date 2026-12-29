package app.learnnihongo.ui.preview

import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.PartProgress
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Listening
import app.learnnihongo.core.content.Reading
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.Token
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.UpcomingLessons
import app.learnnihongo.ui.lesson.LessonState
import app.learnnihongo.ui.path.PathState
import app.learnnihongo.ui.today.TodayState

/** Fixed data for previews, the debug gallery and screenshot tests. */
private fun word(text: String, reading: String? = null, vararg hanViet: String?) = RubyWord(
    Token(text),
    text.mapIndexed { i, c -> CharUnit(c.toString(), hanViet.getOrNull(i)) },
    reading,
)

val sampleSentence: List<RubyWord> = listOf(
    word("私", "わたし", "tư"),
    word("は"),
    word("大学生", "だいがくせい", "đại", "học", "sinh"),
    word("です"),
    word("。"),
    word("田中", "たなか", "điền", "trung"),
    word("さん"),
    word("は"),
    word("先生", "せんせい", "tiên", "sinh"),
    word("です"),
    word("。"),
)

private val sampleLesson = Lesson(
    id = "l01",
    number = 1,
    title = "Giới thiệu bản thân",
    genki = listOf(1),
    minna = listOf(1),
    vocab = emptyList(),
    kanji = listOf("k-学"),
    grammar = emptyList(),
    exercises = emptyList(),
    reading = Reading("r01", "Linh tự giới thiệu", emptyList(), emptyList()),
    listening = Listening("h01", "Chào hỏi", "", emptyList(), emptyList(), emptyList()),
    speaking = emptyList(),
)

private fun sampleOverview(done: Int) = LessonOverview(
    sampleLesson,
    LessonProgress(LessonPart.entries.take(done).associateWith { PartProgress(done = true) }),
)

val sampleTodayDue = TodayState(18, "ngày mai", "l01", "Bài 1: Giới thiệu bản thân", 2, 8, LessonPart.KANJI)
val sampleTodayRest = sampleTodayDue.copy(dueCount = 0)
val sampleTodayEmpty = TodayState(0, null, "l01", "Bài 1: Giới thiệu bản thân", 0, 8, LessonPart.VOCABULARY)

val samplePath = PathState(listOf(sampleOverview(2)), "l01", UpcomingLessons)

fun sampleLessonState(done: Int = 2) = LessonState(
    sampleOverview(done),
    mapOf(
        LessonPart.VOCABULARY to "Người, nghề nghiệp, quốc tịch",
        LessonPart.GRAMMAR to "Mẫu câu A は B です",
        LessonPart.KANJI to "Âm đọc và Hán Việt",
        LessonPart.EXERCISES to "Điền trợ từ",
        LessonPart.READING to "Đoạn tự giới thiệu ngắn",
        LessonPart.LISTENING to "Hội thoại chào hỏi",
        LessonPart.SPEAKING to "Chào và tự giới thiệu",
        LessonPart.WRITING to "Theo thứ tự nét",
    ),
)
