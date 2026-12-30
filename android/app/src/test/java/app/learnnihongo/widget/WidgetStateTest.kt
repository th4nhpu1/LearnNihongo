package app.learnnihongo.widget

import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.StudyStreak
import app.learnnihongo.ui.today.TodayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateTest {
    private fun today(due: Int, next: String?, part: LessonPart?) =
        TodayState(due, next, "l03", "Bài 3: Địa điểm và giá tiền", 2, 8, part, lessonNumber = 3)

    @Test
    fun dueCardsShowTheCountAndTheNextPart() {
        val state = widgetState(today(18, "ngày mai", LessonPart.KANJI), StudyStreak(7, true))
        assertEquals(WidgetCard.DUE, state.card)
        assertEquals("18", state.cardTitle)
        assertEquals("thẻ cần ôn", state.cardLine)
        assertEquals("Bài 3, học tiếp: Kanji", state.lessonLine)
        assertEquals(7, state.streak)
        assertTrue(state.studiedToday)
        assertEquals("Chuỗi 7 ngày học. 18 thẻ cần ôn. Bài 3, học tiếp: Kanji.", state.description)
    }

    @Test
    fun nothingDueSaysWhenTheNextReviewIs() {
        val state = widgetState(today(0, "ngày mai", LessonPart.KANJI), StudyStreak(7, false))
        assertEquals(WidgetCard.ALL_DONE, state.card)
        assertEquals("Hết thẻ", state.cardTitle)
        assertEquals("Ôn tiếp: ngày mai", state.cardLine)
        assertFalse(state.studiedToday)
        assertEquals(
            "Chuỗi 7 ngày học, hôm nay chưa học. Hết thẻ, Ôn tiếp: ngày mai. Bài 3, học tiếp: Kanji.",
            state.description,
        )
    }

    @Test
    fun noCardsYet() {
        val state = widgetState(today(0, null, LessonPart.VOCABULARY), StudyStreak(0, false))
        assertEquals(WidgetCard.NO_CARDS, state.card)
        assertEquals("Chưa có thẻ", state.cardTitle)
        assertEquals("Bài 3, học tiếp: Từ vựng", state.lessonLine)
    }

    @Test
    fun aFinishedLessonSaysSo() =
        assertEquals("Bài 3 đã xong", widgetState(today(0, "ngày mai", null), StudyStreak(1, true)).lessonLine)
}
