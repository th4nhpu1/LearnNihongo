package app.learnnihongo.core.strokes

import java.io.File
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal val KANJI: Map<String, List<Stroke>> by lazy {
    val text = File("../app/src/main/assets/content/strokes.json").readText()
    Json.parseToJsonElement(text).jsonObject.mapValues { (_, paths) ->
        paths.jsonArray.map { KanjiVgPath.parse(it.jsonPrimitive.content) }
    }
}

internal val EIGHT = listOf("私", "先", "生", "学", "大", "人", "日", "本")

/**
 * A hand-drawn copy: offset up to 8 units on each axis, scale 0.85 to 1.15 and rotation up to
 * 8 degrees about the stroke's middle, touch samples at uneven speed, and jitter.
 */
internal fun vary(stroke: Stroke, random: Random): List<Point> {
    fun between(a: Double, b: Double) = a + random.nextDouble() * (b - a)
    val even = stroke.sample(200)
    val middle = Point(even.sumOf { it.x } / even.size, even.sumOf { it.y } / even.size)
    val offset = Point(between(-8.0, 8.0), between(-8.0, 8.0))
    val scale = between(0.85, 1.15)
    val turn = Math.toRadians(between(-8.0, 8.0))
    val samples = mutableListOf<Point>()
    var along = 0.0
    val length = stroke.length
    while (along < length) {
        samples += pointAt(stroke.points, along)
        along += between(0.4, 6.0)
    }
    samples += stroke.end
    return samples.map {
        val d = (it - middle) * scale
        Point(d.x * cos(turn) - d.y * sin(turn), d.x * sin(turn) + d.y * cos(turn)) + middle + offset +
            Point(random.nextGaussian().coerceIn(-2.0, 2.0) * 0.5, random.nextGaussian().coerceIn(-2.0, 2.0) * 0.5)
    }
}
