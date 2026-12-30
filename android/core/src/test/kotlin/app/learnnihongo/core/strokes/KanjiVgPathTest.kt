package app.learnnihongo.core.strokes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KanjiVgPathTest {
    private fun near(x: Double, y: Double, p: Point) = assertTrue("$p is not ($x, $y)", p.distanceTo(Point(x, y)) < 0.01)

    @Test fun `uc05 data absolute and relative moves and lines`() {
        near(30.0, 10.0, KanjiVgPath.parse("M10,10L20,10l10,0").end)
        near(15.0, 5.0, KanjiVgPath.parse("m10,10 5-5").end)
    }

    @Test fun `uc05 data cubic commands with packed numbers and repeats`() {
        val relative = KanjiVgPath.parse("M10,10c1,0,2,0,3,0c1,0,2,0,3,0")
        val repeated = KanjiVgPath.parse("M10,10c1,0,2,0,3,0 1,0,2,0,3,0")
        assertEquals(relative, repeated)
        near(16.0, 10.0, relative.end)
        near(12.0, 8.5, KanjiVgPath.parse("M10,10C10.5.5,11-1,12,8.5").end)
    }

    @Test fun `uc05 data smooth cubic reflects the previous control point`() {
        val smooth = KanjiVgPath.parse("M0,0C0,10,10,10,10,0S20-10,20,0")
        val spelled = KanjiVgPath.parse("M0,0C0,10,10,10,10,0C10-10,20-10,20,0")
        assertEquals(spelled, smooth)
        assertEquals(spelled, KanjiVgPath.parse("M0,0c0,10,10,10,10,0s10-10,10,0"))
    }

    @Test fun `uc05 data an unknown command is an error`() {
        assertThrows(IllegalArgumentException::class.java) { KanjiVgPath.parse("M0,0Q1,1,2,2") }
    }

    @Test fun `uc05 data sampling is even by arc length`() {
        val points = KanjiVgPath.parse("M0,0L1,0L10,0").sample(11)
        points.forEachIndexed { i, p -> near(i.toDouble(), 0.0, p) }
    }

    @Test fun `uc05 data every lesson stroke parses inside the box`() {
        assertTrue(KANJI.keys.containsAll(EIGHT))
        KANJI.values.flatten().forEach { stroke ->
            assertTrue(stroke.points.all { it.x in 0.0..109.0 && it.y in 0.0..109.0 })
        }
    }
}
