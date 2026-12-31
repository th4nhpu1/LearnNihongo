package app.learnnihongo.core.srs

import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoGradeTest {
    private fun written(mistakes: Int = 0, hints: Int = 0, skipped: Int = 0) =
        gradeOf(WritingResult(WritingMode.MEMORY, mistakes, hints, skipped))

    @Test fun `a word is right or wrong`() {
        assertEquals(Grade.DUOC, gradeOf(true))
        assertEquals(Grade.QUEN, gradeOf(false))
    }

    @Test fun `a clean character is remembered`() = assertEquals(Grade.DUOC, written())

    @Test fun `up to two mistakes and hints together are hard`() {
        assertEquals(Grade.KHO, written(mistakes = 1))
        assertEquals(Grade.KHO, written(hints = 1))
        assertEquals(Grade.KHO, written(mistakes = 1, hints = 1))
        assertEquals(Grade.KHO, written(mistakes = 2))
    }

    @Test fun `more slips or a skipped stroke are forgotten`() {
        assertEquals(Grade.QUEN, written(mistakes = 2, hints = 1))
        assertEquals(Grade.QUEN, written(hints = 3))
        assertEquals(Grade.QUEN, written(skipped = 1))
    }
}
