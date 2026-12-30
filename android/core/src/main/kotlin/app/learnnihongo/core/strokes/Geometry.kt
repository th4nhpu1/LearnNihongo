package app.learnnihongo.core.strokes

import kotlin.math.ceil
import kotlin.math.hypot

/** A position on the 109 x 109 KanjiVG box, y pointing down. */
data class Point(val x: Double, val y: Double) {
    operator fun plus(o: Point) = Point(x + o.x, y + o.y)
    operator fun minus(o: Point) = Point(x - o.x, y - o.y)
    operator fun times(k: Double) = Point(x * k, y * k)
    fun distanceTo(o: Point): Double = hypot(x - o.x, y - o.y)
}

/** A stroke as a polyline, first point first drawn. */
data class Stroke(val points: List<Point>) {
    init {
        require(points.isNotEmpty()) { "empty stroke" }
    }

    val length: Double get() = pathLength(points)
    val start: Point get() = points.first()
    val end: Point get() = points.last()

    /** Unit vector of the first few units, for the hint arrow. */
    val startDirection: Point
        get() {
            val ahead = pointAt(points, minOf(8.0, length))
            val d = start.distanceTo(ahead)
            return if (d == 0.0) Point(0.0, 0.0) else (ahead - start) * (1.0 / d)
        }

    /** [count] points evenly spaced by arc length. */
    fun sample(count: Int): List<Point> = resample(points, count)
}

internal fun pathLength(points: List<Point>): Double =
    points.zipWithNext { a, b -> a.distanceTo(b) }.sum()

internal fun pointAt(points: List<Point>, distance: Double): Point {
    var left = distance
    for (i in 1 until points.size) {
        val d = points[i - 1].distanceTo(points[i])
        if (d >= left && d > 0) return points[i - 1] + (points[i] - points[i - 1]) * (left / d)
        left -= d
    }
    return points.last()
}

internal fun resample(points: List<Point>, count: Int): List<Point> {
    require(count >= 2)
    val total = pathLength(points)
    val out = ArrayList<Point>(count)
    var segment = 1
    var before = 0.0
    for (k in 0 until count) {
        val target = total * k / (count - 1)
        while (segment < points.size - 1 && before + points[segment - 1].distanceTo(points[segment]) < target) {
            before += points[segment - 1].distanceTo(points[segment])
            segment++
        }
        if (points.size == 1) {
            out += points[0]
            continue
        }
        val a = points[segment - 1]
        val b = points[segment]
        val d = a.distanceTo(b)
        val t = if (d == 0.0) 0.0 else ((target - before) / d).coerceIn(0.0, 1.0)
        out += a + (b - a) * t
    }
    return out
}

internal fun resampleBySpacing(points: List<Point>, spacing: Double): List<Point> =
    resample(points, maxOf(2, ceil(pathLength(points) / spacing).toInt() + 1))
