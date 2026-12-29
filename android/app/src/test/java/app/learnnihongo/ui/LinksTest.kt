package app.learnnihongo.ui

import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.ui.detail.detail
import app.learnnihongo.ui.study.bundled
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The addresses the screens of the two halves use to reach each other. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class LinksTest {
    @Test
    fun `S06 finds the lesson of a word or kanji for links from the review cards`() {
        val lesson = bundled.lessons.first()
        assertEquals(lesson.id, detail(bundled, lesson.vocab.first())!!.lessonId)
        assertEquals(lesson.id, detail(bundled, lesson.kanji.first())!!.lessonId)
    }

    @Test
    fun `every part has one route and a character is encoded`() {
        assertEquals("write/l01", Routes.part(LessonPart.WRITING, "l01"))
        assertEquals("write/l01?char=%E4%BA%BA", Routes.write("l01", "人"))
        assertEquals("grammar/l01", Routes.part(LessonPart.GRAMMAR, "l01"))
        LessonPart.entries.forEach { assertEquals(false, "{" in Routes.part(it, "l01")) }
    }
}
