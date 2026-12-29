package app.learnnihongo.ui.write

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.learnnihongo.R
import app.learnnihongo.core.strokes.Assist
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.StrokeVerdict
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import kotlin.math.cos
import kotlin.math.sin

private const val BOX = 109f
private val Grid = Color(0xFF9FCDD1)
private val Template = Color(0xFFD3E9EB)
private val Red = Color(0xFFE8452F)
private val Teal = Skill.WRITING.text

/**
 * The square the learner writes in. Only the first finger draws; every touch inside is consumed, so that
 * nothing scrolls, and the edges ask the system to leave its back gesture alone.
 */
@Composable
fun WritingBox(
    ui: WriteUi,
    size: Dp,
    description: String,
    onTouch: () -> Unit,
    onStroke: (List<Point>) -> Unit,
    onOrderShown: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paths = remember(ui.paths) { ui.paths.map { PathParser().parsePathString(it).toPath() } }
    val badges = remember(paths) { badgePositions(paths.map(::start)) }
    var drawn by remember(ui.char) { mutableStateOf(emptyList<Offset>()) }
    val touch by rememberUpdatedState(onTouch)
    val stroke by rememberUpdatedState(onStroke)
    val practice = ui.practice
    val writing = !practice.isComplete
    val current = practice.doneStrokes
    val reduced = LocalReducedMotion.current
    val resources = LocalResources.current
    val typeface = remember(resources) { resources.getFont(R.font.be_vietnam_pro_bold) }

    // The whole character, stroke by stroke; [progress] counts finished strokes.
    val progress = remember(ui.demo) { Animatable(if (reduced) paths.size.toFloat() else 0f) }
    LaunchedEffect(ui.demo) {
        if (ui.demo == 0 || reduced) return@LaunchedEffect
        for (i in paths.indices) {
            val millis = (Motion.STROKE_MIN + paths[i].length().toInt() * 4).coerceAtMost(Motion.STROKE_MAX)
            progress.animateTo(i + 1f, tween(millis, easing = FastOutSlowInEasing))
        }
        kotlinx.coroutines.delay(600)
        onOrderShown(ui.demo)
    }
    // The third failure traces the expected stroke again and again.
    val trace = remember(current, ui.demo) { Animatable(if (reduced) 1f else 0f) }
    val tracing = writing && practice.assist == Assist.ANIMATE
    LaunchedEffect(tracing, current, practice.failuresOnCurrent) {
        if (!tracing || reduced) return@LaunchedEffect
        repeat(3) {
            trace.snapTo(0f)
            trace.animateTo(1f, tween(Motion.STROKE_MAX, easing = FastOutSlowInEasing))
            kotlinx.coroutines.delay(300)
        }
    }

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .size(size)
            .systemGestureExclusion()
            .cardShadow(shape)
            .clip(shape)
            .background(Palette.White)
            .border(12.dp, Skill.WRITING.edge, shape),
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(12.dp)
                .testTag("writing-box")
                .semantics { contentDescription = description }
                .pointerInput(ui.char, writing) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (!writing) return@awaitEachGesture
                        touch()
                        val scale = BOX / this@pointerInput.size.width
                        var points = listOf(down.position)
                        drawn = points
                        var lifted = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            event.changes.forEach { it.consume() }
                            if (change == null) break
                            // The points between two frames, so that fast strokes stay smooth.
                            points = points + change.historical.map { it.position } + change.position
                            drawn = points
                            if (!change.pressed) {
                                lifted = true
                                break
                            }
                        }
                        drawn = emptyList()
                        if (lifted) stroke(points.map { Point(it.x * scale.toDouble(), it.y * scale.toDouble()) })
                    }
                },
        ) {
            val factor = this.size.width / BOX
            scale(factor, factor, pivot = Offset.Zero) {
                grid()
                if (ui.demo != 0) {
                    val done = progress.value.toInt()
                    paths.forEachIndexed { i, path ->
                        when {
                            i < done -> ink(path, Palette.Ink)
                            i == done -> ink(part(path, progress.value - done), Palette.Ink)
                        }
                    }
                    badges.forEachIndexed { i, at -> if (i <= done) number(i, at, typeface) }
                } else {
                    if (practice.mode == WritingMode.TRACE && writing) paths.forEach { ink(it, Template, 6.5f) }
                    paths.take(current).forEach { ink(it, Palette.Ink) }
                    ui.rejected?.let { polyline(it.points.map { p -> Offset(p.x.toFloat(), p.y.toFloat()) }, Red, 4.5f) }
                    if (writing) {
                        val wrongWay = ui.rejected?.verdict == StrokeVerdict.WRONG_DIRECTION
                        if (practice.isHintShown || wrongWay || practice.assist != Assist.NONE) {
                            guide(current, paths[current], typeface)
                        }
                        if (tracing) ink(part(paths[current], trace.value), Teal.copy(alpha = 0.55f))
                    }
                }
                polyline(drawn.map { it / (this@Canvas.size.width / BOX) }, Palette.Ink, 4.5f)
            }
        }
        KanaBadge(Skill.WRITING, 44.dp, Modifier.align(Alignment.TopEnd).padding(18.dp))
    }
}

private fun Path.length(): Float = PathMeasure().also { it.setPath(this, false) }.length

private fun part(path: Path, fraction: Float): Path {
    val measure = PathMeasure().also { it.setPath(path, false) }
    val out = Path()
    measure.getSegment(0f, measure.length * fraction.coerceIn(0f, 1f), out, true)
    return out
}

private fun DrawScope.grid() {
    val dash = PathEffect.dashPathEffect(floatArrayOf(2.7f, 2.7f))
    drawLine(Grid, Offset(BOX / 2, 3f), Offset(BOX / 2, BOX - 3f), 0.7f, pathEffect = dash)
    drawLine(Grid, Offset(3f, BOX / 2), Offset(BOX - 3f, BOX / 2), 0.7f, pathEffect = dash)
}

private fun DrawScope.ink(path: Path, color: Color, width: Float = 5.5f) =
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** A smooth line: curves through the midpoints of the touch points. */
private fun DrawScope.polyline(points: List<Offset>, color: Color, width: Float) {
    if (points.isEmpty()) return
    val path = Path()
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.lastIndex) {
        val middle = (points[i] + points[i + 1]) / 2f
        path.quadraticTo(points[i].x, points[i].y, middle.x, middle.y)
    }
    path.lineTo(points.last().x, points.last().y)
    ink(path, color, width)
}

/** The start point, numbered, the stroke as a dashed line and an arrow head at its end. */
private fun DrawScope.guide(index: Int, path: Path, typeface: android.graphics.Typeface) {
    drawPath(
        path, Teal,
        style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.3f, 3.3f))),
    )
    val measure = PathMeasure().also { it.setPath(path, false) }
    val end = measure.getPosition(measure.length)
    val tangent = measure.getTangent(measure.length)
    val length = tangent.getDistance()
    if (length > 0f) {
        val along = tangent / length
        val across = Offset(-along.y, along.x)
        val head = Path().apply {
            val tip = end + along * 4f
            val left = end - along * 3f + across * 4f
            val right = end - along * 3f - across * 4f
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(head, Teal)
    }
    number(index, inside(start(path)), typeface)
}

private const val BADGE = 5f

private fun start(path: Path): Offset = PathMeasure().also { it.setPath(path, false) }.getPosition(0f)

private fun inside(at: Offset) = Offset(at.x.coerceIn(BADGE, BOX - BADGE), at.y.coerceIn(BADGE, BOX - BADGE))

/** Where each stroke's number goes: on its start, or beside it when an earlier number is already there. */
internal fun badgePositions(starts: List<Offset>): List<Offset> {
    val placed = mutableListOf<Offset>()
    fun free(at: Offset) = placed.all { (it - at).getDistance() >= 2 * BADGE }
    starts.forEach { start ->
        val wanted = inside(start)
        placed += sequenceOf(wanted)
            .plus(
                (1..3).asSequence().flatMap { ring ->
                    (0 until 8).asSequence().map { turn ->
                        val angle = turn * Math.PI / 4
                        inside(wanted + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (ring * (2 * BADGE + 0.5f)))
                    }
                },
            )
            .firstOrNull(::free) ?: wanted
    }
    return placed
}

private fun DrawScope.number(index: Int, at: Offset, typeface: android.graphics.Typeface) {
    drawCircle(Teal, BADGE, at)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.White.toArgb()
        textSize = 6.5f
        textAlign = android.graphics.Paint.Align.CENTER
        this.typeface = typeface
    }
    drawContext.canvas.nativeCanvas.drawText("${index + 1}", at.x, at.y + 2.4f, paint)
}
