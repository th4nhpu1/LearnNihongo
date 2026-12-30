package app.learnnihongo.core.strokes

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.ln

enum class StrokeVerdict { IGNORED, CORRECT, WRONG_ORDER, WRONG_DIRECTION, WRONG_SHAPE }

/** All distances are in units of the 109 box. Tune on a phone. */
data class StrokeTolerance(
    /** A mark whose bounding box diagonal is smaller than this is a tap. */
    val tapSize: Double = 4.5,
    val maxOffset: Double = 15.0,
    val minLengthRatio: Double = 0.6,
    val maxLengthRatio: Double = 1.55,
    /** Largest mean shape error: this fraction of the stroke length, but never below [shapeFloor]. */
    val shapeFraction: Double = 0.1,
    val shapeFloor: Double = 4.0,
    /** Largest angle between the start-to-end arrows, in degrees. */
    val maxAngle: Double = 50.0,
    /** How much better another stroke of the character must fit to win over the expected one. */
    val competitorMargin: Double = 1.0,
)

class StrokeChecker(val tolerance: StrokeTolerance = StrokeTolerance()) {

    /**
     * Judges one drawn stroke. [drawn] is the touch points in box units; [strokes] is the whole
     * character, [expected] the index to be drawn now, later indices being those still to come.
     */
    fun check(drawn: List<Point>, strokes: List<Stroke>, expected: Int): StrokeVerdict {
        require(expected in strokes.indices)
        if (isTap(drawn)) return StrokeVerdict.IGNORED

        val candidates = candidates(drawn)
        val fits = strokes.map { fit(candidates, Template(it)) }
        val own = fits[expected]
        if (own.accepted) {
            val better = fits.indices
                .filter { it != expected && fits[it].cost < own.cost - tolerance.competitorMargin }
                .minByOrNull { fits[it].cost }
            return when {
                better == null -> StrokeVerdict.CORRECT
                better > expected -> StrokeVerdict.WRONG_ORDER
                else -> StrokeVerdict.WRONG_SHAPE
            }
        }
        if ((expected + 1..strokes.lastIndex).any { fits[it].accepted }) return StrokeVerdict.WRONG_ORDER
        val reversed = candidates.map { Candidate(it.points.asReversed(), it.length) }
        if (fit(reversed, Template(strokes[expected])).accepted) return StrokeVerdict.WRONG_DIRECTION
        return StrokeVerdict.WRONG_SHAPE
    }

    private fun isTap(drawn: List<Point>): Boolean {
        if (drawn.isEmpty()) return true
        val width = drawn.maxOf { it.x } - drawn.minOf { it.x }
        val height = drawn.maxOf { it.y } - drawn.minOf { it.y }
        return hypot(width, height) < tolerance.tapSize
    }

    private class Candidate(val points: List<Point>, val length: Double)

    private class Template(stroke: Stroke) {
        val points = stroke.sample(SAMPLES)
        val length = stroke.length
    }

    private class Fit(val cost: Double, val accepted: Boolean)

    // Smooths out jitter, then offers copies with the ends cut off so that a flick or hook there
    // does not count against the stroke. Real hooks still match through the uncut copy.
    private fun candidates(drawn: List<Point>): List<Candidate> {
        val even = resampleBySpacing(drawn, 1.0)
        val smooth = List(even.size) { i ->
            val radius = minOf(2, i, even.lastIndex - i)
            var sum = Point(0.0, 0.0)
            for (k in i - radius..i + radius) sum += even[k]
            sum * (1.0 / (2 * radius + 1))
        }
        val out = mutableListOf<Candidate>()
        for (head in HEAD_CUTS) for (tail in TAIL_CUTS) {
            val from = (smooth.size * head).toInt()
            val to = smooth.size - (smooth.size * tail).toInt()
            if (to - from < 2) continue
            val part = smooth.subList(from, to)
            out += Candidate(resample(part, SAMPLES), pathLength(part))
        }
        return out
    }

    private fun fit(candidates: List<Candidate>, template: Template): Fit {
        var best: Fit? = null
        for (candidate in candidates) {
            val next = fit(candidate, template)
            val current = best
            if (current == null || (next.accepted && !current.accepted) ||
                (next.accepted == current.accepted && next.cost < current.cost)
            ) {
                best = next
            }
        }
        return best!!
    }

    private fun fit(drawn: Candidate, template: Template): Fit {
        val c = centroid(drawn.points)
        val t = centroid(template.points)
        val offset = c.distanceTo(t)
        val ratio = (drawn.length / template.length).coerceAtLeast(0.01)
        // The size difference is forgiven before comparing shapes.
        val scale = ratio.coerceIn(0.8, 1.25)
        var shape = 0.0
        for (i in 0 until SAMPLES) {
            shape += (drawn.points[i] - c).distanceTo((template.points[i] - t) * scale)
        }
        shape /= SAMPLES
        val accepted = offset <= tolerance.maxOffset &&
            ratio in tolerance.minLengthRatio..tolerance.maxLengthRatio &&
            shape <= maxOf(tolerance.shapeFloor, tolerance.shapeFraction * template.length) &&
            angle(drawn.points, template.points) <= tolerance.maxAngle
        return Fit(offset + shape + 10 * abs(ln(ratio)), accepted)
    }

    private fun angle(a: List<Point>, b: List<Point>): Double {
        val u = a.last() - a.first()
        val v = b.last() - b.first()
        val product = hypot(u.x, u.y) * hypot(v.x, v.y)
        if (product == 0.0) return 0.0
        return Math.toDegrees(acos(((u.x * v.x + u.y * v.y) / product).coerceIn(-1.0, 1.0)))
    }

    private fun centroid(points: List<Point>): Point =
        Point(points.sumOf { it.x } / points.size, points.sumOf { it.y } / points.size)

    private companion object {
        const val SAMPLES = 32
        val HEAD_CUTS = doubleArrayOf(0.0, 0.08)
        val TAIL_CUTS = doubleArrayOf(0.0, 0.08, 0.16)
    }
}
