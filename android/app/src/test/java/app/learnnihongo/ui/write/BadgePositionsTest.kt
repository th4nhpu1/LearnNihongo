package app.learnnihongo.ui.write

import androidx.compose.ui.geometry.Offset
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.ui.study.bundled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No stroke number may cover another on the finished character. */
class BadgePositionsTest {
    @Test
    fun `no two numbers of a bundled character overlap`() {
        bundled.strokes.forEach { (char, paths) ->
            val starts = paths.map { KanjiVgPath.parse(it).points.first() }.map { Offset(it.x.toFloat(), it.y.toFloat()) }
            val at = badgePositions(starts)
            for (i in at.indices) {
                for (j in 0 until i) {
                    assertTrue("$char ${j + 1} and ${i + 1}", (at[i] - at[j]).getDistance() >= 9.99f)
                }
            }
        }
    }

    @Test
    fun `a free start keeps its place`() {
        val starts = listOf(Offset(20f, 20f), Offset(60f, 60f))
        assertEquals(starts, badgePositions(starts))
    }
}
