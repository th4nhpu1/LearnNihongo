package app.learnnihongo.core.strokes

import java.util.Random
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The default tolerances were chosen before looking at these seeds. */
private const val SEED = 7_000L
private const val RUNS = 200

private class Rate {
    var hit = 0
    var all = 0
    fun add(ok: Boolean) {
        all++
        if (ok) hit++
    }
    val value get() = hit.toDouble() / all
    override fun toString() = "%.2f%% (%d/%d)".format(value * 100, hit, all)
}

class StrokeCheckerTest {
    private val checker = StrokeChecker()

    private fun forEachStroke(block: (String, List<Stroke>, Int) -> Unit) {
        for (char in EIGHT) {
            val strokes = KANJI.getValue(char)
            strokes.indices.forEach { block(char, strokes, it) }
        }
    }

    private fun random(char: String, a: Int, b: Int = 0) = Random(SEED + char[0].code * 10_000L + a * 100L + b)

    private fun ideal(stroke: Stroke) = stroke.sample(40)

    @Test fun `uc05 step3 the ideal stroke is accepted`() = forEachStroke { char, strokes, i ->
        assertEquals("$char ${i + 1}", StrokeVerdict.CORRECT, checker.check(ideal(strokes[i]), strokes, i))
    }

    @Test fun `uc05 step3 hand drawn variations are accepted at 97 percent or more`() {
        val total = Rate()
        for (char in EIGHT) {
            val strokes = KANJI.getValue(char)
            val rate = Rate()
            val verdicts = mutableMapOf<StrokeVerdict, Int>()
            strokes.indices.forEach { i ->
                val random = random(char, i)
                val own = Rate()
                repeat(RUNS) {
                    val verdict = checker.check(vary(strokes[i], random), strokes, i)
                    verdicts.merge(verdict, 1, Int::plus)
                    own.add(verdict == StrokeVerdict.CORRECT)
                    rate.add(verdict == StrokeVerdict.CORRECT)
                    total.add(verdict == StrokeVerdict.CORRECT)
                }
                if (own.value < 0.97) println("  $char stroke ${i + 1} accept $own")
            }
            println("accept $char $rate $verdicts")
            assertTrue("$char $rate", rate.value >= 0.97)
        }
        println("accept all $total")
    }

    @Test fun `uc05 3b reversed strokes are rejected`() {
        val exact = Rate()
        val varied = Rate()
        val named = Rate()
        forEachStroke { char, strokes, i ->
            val verdict = checker.check(ideal(strokes[i]).asReversed(), strokes, i)
            exact.add(verdict != StrokeVerdict.CORRECT)
            assertEquals("$char ${i + 1}", StrokeVerdict.WRONG_DIRECTION, verdict)
            val random = random(char, i, 1)
            repeat(RUNS) {
                val v = checker.check(vary(strokes[i], random).asReversed(), strokes, i)
                varied.add(v != StrokeVerdict.CORRECT)
                named.add(v == StrokeVerdict.WRONG_DIRECTION)
            }
        }
        println("reversed rejected: ideal $exact, varied $varied, told wrong direction $named")
        assertEquals(exact.all, exact.hit)
        assertEquals(varied.all, varied.hit)
    }

    @Test fun `uc05 3a every other stroke drawn instead is rejected`() {
        val exact = Rate()
        val varied = Rate()
        val order = Rate()
        val leaks = mutableMapOf<String, Int>()
        forEachStroke { char, strokes, i ->
            strokes.indices.filter { it != i }.forEach { other ->
                val verdict = checker.check(ideal(strokes[other]), strokes, i)
                exact.add(verdict != StrokeVerdict.CORRECT)
                if (other > i) assertEquals("$char $other for $i", StrokeVerdict.WRONG_ORDER, verdict)
                val random = random(char, i, other + 2)
                repeat(RUNS) {
                    val v = checker.check(vary(strokes[other], random), strokes, i)
                    varied.add(v != StrokeVerdict.CORRECT)
                    if (other > i) order.add(v == StrokeVerdict.WRONG_ORDER)
                    if (v == StrokeVerdict.CORRECT) leaks.merge("$char ${other + 1} for ${i + 1}", 1, Int::plus)
                }
            }
        }
        println("other stroke rejected: ideal $exact, varied $varied, later one told wrong order $order")
        println("leaks $leaks")
        assertEquals(exact.all, exact.hit)
        assertTrue(varied.toString(), varied.value >= 0.99)
    }

    @Test fun `uc05 3a confusable parallel horizontals are told apart by position`() {
        // Stroke numbers as written, one based.
        val pairs = listOf("日" to (3 to 4), "本" to (1 to 5), "生" to (2 to 4), "生" to (2 to 5), "生" to (4 to 5), "先" to (2 to 4))
        for ((char, pair) in pairs) {
            val strokes = KANJI.getValue(char)
            val rate = Rate()
            for ((expected, drawn) in listOf(pair, pair.second to pair.first)) {
                val verdict = checker.check(ideal(strokes[drawn - 1]), strokes, expected - 1)
                assertNotEquals("$char $drawn for $expected", StrokeVerdict.CORRECT, verdict)
                val random = random(char, expected, 50 + drawn)
                repeat(RUNS) {
                    rate.add(checker.check(vary(strokes[drawn - 1], random), strokes, expected - 1) != StrokeVerdict.CORRECT)
                }
            }
            fun middle(n: Int) = strokes[n - 1].sample(20).let { p -> p.sumOf { it.y } / p.size }
            val apart = "%.1f".format(middle(pair.second) - middle(pair.first))
            println("pair $char ${pair.first}/${pair.second}: $apart units apart, swapped rejected $rate")
            assertTrue("$char $pair $rate", rate.value >= 0.97)
        }
    }

    @Test fun `uc05 2a taps and tiny marks are ignored`() {
        val strokes = KANJI.getValue("学")
        assertEquals(StrokeVerdict.IGNORED, checker.check(listOf(Point(30.0, 20.0)), strokes, 0))
        assertEquals(StrokeVerdict.IGNORED, checker.check(listOf(Point(30.0, 20.0), Point(32.0, 22.0)), strokes, 0))
        assertEquals(StrokeVerdict.IGNORED, checker.check(emptyList(), strokes, 0))
    }

    @Test fun `uc05 2a a genuine dot stroke is accepted`() {
        val strokes = KANJI.getValue("学")
        assertTrue(strokes[0].length < 16)
        assertEquals(StrokeVerdict.CORRECT, checker.check(listOf(strokes[0].start, strokes[0].end), strokes, 0))
    }

    @Test fun `uc05 rule a hook at the end of a stroke is forgiven`() {
        val rate = Rate()
        forEachStroke { char, strokes, i ->
            val stroke = strokes[i]
            val random = random(char, i, 90)
            repeat(20) {
                val flick = Point(random.nextDouble() * 8 - 4, -(2 + random.nextDouble() * 3))
                rate.add(checker.check(stroke.sample(40) + (stroke.end + flick), strokes, i) == StrokeVerdict.CORRECT)
            }
        }
        println("hooked end accepted $rate")
        assertTrue(rate.toString(), rate.value >= 0.97)
    }

    @Test fun `uc05 rule slightly curved straight strokes are accepted`() {
        val rate = Rate()
        forEachStroke { _, strokes, i ->
            val stroke = strokes[i]
            val chord = stroke.end - stroke.start
            val length = stroke.start.distanceTo(stroke.end)
            if (length / stroke.length < 0.98) return@forEachStroke
            val normal = Point(-chord.y, chord.x) * (1 / length)
            for (bulge in listOf(-0.08, 0.08)) {
                val points = stroke.sample(30).mapIndexed { k, p -> p + normal * (bulge * length * sin(PI * k / 29)) }
                rate.add(checker.check(points, strokes, i) == StrokeVerdict.CORRECT)
            }
        }
        println("curved straight strokes accepted $rate")
        assertEquals(rate.all, rate.hit)
    }

    @Test fun `uc05 3c a stroke far from its place or of the wrong size is wrong shape`() {
        val strokes = KANJI.getValue("大")
        val moved = strokes[0].sample(30).map { it + Point(0.0, -28.0) }
        assertEquals(StrokeVerdict.WRONG_SHAPE, checker.check(moved, strokes, 0))
        val short = listOf(strokes[0].start + Point(20.0, 0.0), strokes[0].start + Point(36.0, -2.0))
        assertEquals(StrokeVerdict.WRONG_SHAPE, checker.check(short, strokes, 0))
    }
}
