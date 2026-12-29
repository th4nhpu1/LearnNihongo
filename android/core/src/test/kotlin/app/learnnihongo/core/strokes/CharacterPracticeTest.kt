package app.learnnihongo.core.strokes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterPracticeTest {
    private val strokes = KANJI.getValue("大")
    private val start = CharacterPractice(strokes, WritingMode.MEMORY)
    private val scribble = listOf(Point(5.0, 100.0), Point(8.0, 40.0))

    private fun CharacterPractice.right() = submit(expectedStroke!!.sample(30)).practice
    private fun CharacterPractice.wrong(times: Int = 1) = (1..times).fold(this) { p, _ -> p.submit(scribble).practice }

    @Test fun `uc05 step4 a correct stroke advances the counter`() {
        val result = start.submit(strokes[0].sample(30))
        assertEquals(StrokeVerdict.CORRECT, result.verdict)
        assertEquals(1, result.practice.doneStrokes)
    }

    @Test fun `uc05 step6 a full character in memory mode without help is clean`() {
        val done = start.right().right().right()
        assertTrue(done.isComplete)
        assertEquals(WritingResult(WritingMode.MEMORY, 0, 0, 0), done.result)
        assertTrue(done.result!!.isClean)
        assertNull(start.result)
    }

    @Test fun `uc05 rule trace mode is never clean`() {
        assertFalse(start.restart(WritingMode.TRACE).right().right().right().result!!.isClean)
    }

    @Test fun `uc05 2a a tap is not a mistake`() {
        val result = start.submit(listOf(Point(3.0, 3.0)))
        assertEquals(StrokeVerdict.IGNORED, result.verdict)
        assertEquals(start, result.practice)
    }

    @Test fun `uc05 3d 3e 3f help grows after the second, third and fifth failure`() {
        assertEquals(Assist.NONE, start.wrong(1).assist)
        assertEquals(Assist.START_AND_DIRECTION, start.wrong(2).assist)
        assertEquals(Assist.ANIMATE, start.wrong(3).assist)
        assertFalse(start.wrong(4).canSkip)
        assertTrue(start.wrong(5).canSkip)
        assertEquals(Assist.NONE, start.wrong(3).right().assist)
    }

    @Test fun `uc05 3f a skipped stroke is filled in and counted as missed`() {
        assertEquals(start.wrong(4), start.wrong(4).skip())
        val done = start.wrong(5).skip().right().right()
        assertTrue(done.isComplete)
        assertEquals(WritingResult(WritingMode.MEMORY, 5, 0, 1), done.result)
        assertFalse(done.result!!.isClean)
    }

    @Test fun `uc05 2c a hint is counted once per stroke and spoils clean`() {
        val hinted = start.hint().hint()
        assertTrue(hinted.isHintShown)
        assertFalse(hinted.right().isHintShown)
        val result = hinted.right().right().right().result!!
        assertEquals(1, result.hintsUsed)
        assertFalse(result.isClean)
    }

    @Test fun `uc05 1a a replay in memory mode spoils clean without showing the hint`() {
        val replayed = start.replayed()
        assertFalse(replayed.isHintShown)
        assertEquals(Assist.NONE, replayed.assist)
        val result = replayed.right().right().right().result!!
        assertEquals(WritingResult(WritingMode.MEMORY, 0, 1, 0), result)
        assertFalse(result.isClean)
    }

    @Test fun `uc05 1a replays and hints on one stroke count once`() {
        val helped = start.right().replayed().replayed().hint()
        assertTrue(helped.isHintShown)
        assertEquals(1, helped.right().right().result!!.hintsUsed)
        assertEquals(2, start.replayed().right().replayed().right().right().result!!.hintsUsed)
    }

    @Test fun `uc05 1a a replay in trace mode or after the last stroke changes nothing`() {
        val trace = start.restart(WritingMode.TRACE)
        assertEquals(trace, trace.replayed())
        val done = start.right().right().right()
        assertEquals(done, done.replayed())
        assertTrue(done.replayed().result!!.isClean)
    }

    @Test fun `uc05 2d restart clears the box`() {
        assertEquals(start, start.right().wrong(2).hint().replayed().restart())
    }

    @Test fun `uc05 step5 nothing is judged after the last stroke`() {
        val done = start.right().right().right()
        assertEquals(StrokeVerdict.IGNORED, done.submit(scribble).verdict)
    }
}
