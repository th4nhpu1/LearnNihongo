package app.learnnihongo.ui

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Listening
import app.learnnihongo.core.content.Reading
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.InMemoryProgressRepository
import app.learnnihongo.data.overview
import app.learnnihongo.ui.lesson.lessonState
import app.learnnihongo.ui.path.pathState
import app.learnnihongo.ui.today.todayState
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenStateTest {
    private fun lesson(kanji: List<String> = listOf("k-学")) = Lesson(
        "l01", 1, "Giới thiệu bản thân", listOf(1), listOf(1), emptyList(), kanji, emptyList(), emptyList(),
        Reading("r01", "Linh tự giới thiệu", emptyList(), emptyList()),
        Listening("h01", "Chào hỏi", "", emptyList(), emptyList(), emptyList()),
        emptyList(),
    )

    private val content = Content(listOf(lesson()), emptyList(), emptyList(), emptyMap())
    private val today = LocalDate.of(2026, 1, 10)
    private val shape = LessonShape.of(hasKanji = true)

    private fun deck(total: Int, due: Int, next: LocalDate?) = ReviewOverview(total, due, 0, next, 0, false)

    @Test
    fun `a lesson without kanji has six parts`() {
        val parts = overview(lesson(kanji = emptyList()), emptyMap()).parts
        assertEquals(6, parts.size)
        assertEquals(false, LessonPart.KANJI in parts || LessonPart.WRITING in parts)
    }

    @Test
    fun `today names the next part and when the next review is`() {
        val saved = mapOf("l01" to LessonProgress().markLearned(LessonPart.VOCABULARY, shape).markGrammarUnderstood(shape))
        val state = todayState(content, saved, deck(4, 0, today.plusDays(1)), today)
        assertEquals(2, state.done)
        assertEquals(8, state.total)
        assertEquals(LessonPart.KANJI, state.next)
        assertEquals("ngày mai", state.nextReview)
        assertEquals("13/01/2026", todayState(content, saved, deck(4, 0, today.plusDays(3)), today).nextReview)
        assertNull(todayState(content, emptyMap(), deck(0, 0, null), today).nextReview)
    }

    @Test
    fun `the path lists lessons without content as upcoming`() {
        val state = pathState(content, emptyMap())
        assertEquals("l01", state.currentId)
        assertEquals(listOf(2, 3, 4, 5), state.upcoming.map { it.number })
    }

    @Test
    fun `lesson descriptions come from the content`() {
        val state = lessonState(content, "l01", emptyMap())!!
        assertEquals("Linh tự giới thiệu", state.descriptions[LessonPart.READING])
        assertNull(lessonState(content, "l02", emptyMap()))
    }

    @Test
    fun `saved progress is updated in place`() = runBlocking {
        val repository = InMemoryProgressRepository()
        repository.updateLesson("l01") { it.markGrammarUnderstood(shape) }
        assertEquals(true, repository.lessons.first().getValue("l01").part(LessonPart.GRAMMAR).done)
    }
}
