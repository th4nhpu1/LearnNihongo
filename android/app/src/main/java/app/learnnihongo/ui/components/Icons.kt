package app.learnnihongo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Decorative: the text next to it, or the button's own label, says what it means. */
@Composable
fun Icon(icon: AppIcon, modifier: Modifier = Modifier, size: Dp = 23.dp, tint: Color = LocalContentColor.current, width: Float = 2f) {
    val strokes = remember(icon) { icon.strokes.map { PathParser().parsePathString(it).toPath() } }
    val fills = remember(icon) { icon.fills.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val factor = this.size.minDimension / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            fills.forEach { drawPath(it, tint) }
            strokes.forEach { drawPath(it, tint, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}
