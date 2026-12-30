package app.learnnihongo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/** One painted path of the cat. [matrix] is an SVG matrix (a b c d e f); [clip] is left, top, right, bottom. */
class CatShape(
    d: String,
    fill: Long?,
    stroke: Long?,
    val strokeWidth: Float,
    val matrix: FloatArray? = null,
    val clip: FloatArray? = null,
    val group: String? = null,
) {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
    val fill: Color? = fill?.let { Color(it) }
    val stroke: Color? = stroke?.let { Color(it) }
    val transform: Matrix? by lazy {
        matrix?.let { m ->
            Matrix().apply {
                this[0, 0] = m[0]
                this[0, 1] = m[1]
                this[1, 0] = m[2]
                this[1, 1] = m[3]
                this[3, 0] = m[4]
                this[3, 1] = m[5]
            }
        }
    }
}

/**
 * Draws a pose in its own SVG units (the pose's viewBox is not applied). [pawMotion] is applied to the
 * "paw" group of [CatPose.REACH].
 */
fun DrawScope.drawCat(pose: CatPose, pawMotion: (androidx.compose.ui.graphics.drawscope.DrawTransform.() -> Unit)? = null) =
    drawCatShapes(pose.shapes, pawMotion)

/** Some of a pose's shapes, in the pose's own units; the home screen widget puts a card between them. */
fun DrawScope.drawCatShapes(
    shapes: List<CatShape>,
    pawMotion: (androidx.compose.ui.graphics.drawscope.DrawTransform.() -> Unit)? = null,
) {
    shapes.forEach { shape ->
        val draw: DrawScope.() -> Unit = {
            withTransform({
                if (shape.group == "paw") pawMotion?.invoke(this)
                shape.transform?.let { transform(it) }
            }) {
                shape.fill?.let { drawPath(shape.path, it) }
                shape.stroke?.let {
                    drawPath(shape.path, it, style = Stroke(shape.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        val c = shape.clip
        if (c == null) draw() else clipRect(c[0], c[1], c[2], c[3]) { draw() }
    }
}

/**
 * The cat at its pose's aspect ratio; give it a width. It blocks no touch. Pass [hidden] for small ones that
 * only repeat what the text says.
 */
@Composable
fun Cat(pose: CatPose, modifier: Modifier = Modifier, hidden: Boolean = false) {
    Canvas(
        modifier
            .aspectRatio(pose.width / pose.height)
            .then(
                if (hidden) Modifier else Modifier.semantics {
                    contentDescription = pose.description
                    role = Role.Image
                },
            ),
    ) {
        val factor = size.width / pose.width
        withTransform({
            scale(factor, factor, pivot = Offset.Zero)
            translate(-pose.left, -pose.top)
        }) { drawCat(pose) }
    }
}
