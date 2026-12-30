package app.learnnihongo.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.drawCatShapes
import app.learnnihongo.ui.theme.Baloo
import app.learnnihongo.ui.theme.BeVietnam
import app.learnnihongo.ui.theme.Palette

/**
 * Draws the 2x2 widget (the design approved on 2026-12-30) into a bitmap: a home screen widget cannot use the
 * app's fonts or draw the cat itself. The drawing is laid out on a 170 by 170 box and scaled to the size asked.
 */
object WidgetPainter {
    const val BOX = 170f

    /** Card under the cat, in box units. */
    private const val CARD_X = 16f
    private const val CARD_Y = 64f
    private const val CARD_W = 138f
    private const val CARD_H = 72f

    private val SkillVocab = Color(0xFF1FA36B)
    private val SkillKanji = Color(0xFFE8452F)
    private val FlameOut = Color(0xFFFFF3DC)
    private val FlameCore = Color(0xFFFFD23F)

    private val flameOuter: Path by lazy {
        PathParser().parsePathString(
            "M20 3C24 12 34 18 34 30C34 40 28 46 20 46C12 46 6 40 6 31C6 24 10 20 13 16C14 22 16 25 19 26C17 18 17 10 20 3Z",
        ).toPath()
    }
    private val flameInner: Path by lazy {
        PathParser().parsePathString(
            "M20 24C23 29 27 32 27 37C27 42 24 44 20 44C16 44 13 42 13 37C13 33 16 31 18 28C19 31 20 32 21 32C20 29 20 27 20 24Z",
        ).toPath()
    }

    // The cat's head is clipped at the card's edge; the edge line itself is the card.
    private val peekHead by lazy { CatPose.PEEK.shapes.filter { it.clip != null } }
    private val peekPaws by lazy { CatPose.PEEK.shapes.filter { it.clip == null && (it.fill != null || it.strokeWidth < 3f) } }

    /** [state] null draws the ground and the app's name, for when nothing can be read yet. */
    fun paint(context: Context, state: WidgetState?, sizePx: Int): Bitmap {
        val image = ImageBitmap(sizePx, sizePx)
        // One text unit is one box unit; the whole drawing is scaled once.
        val density = Density(1f, 1f)
        val measurer = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
        val size = sizePx.toFloat()
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(size, size)) {
            scale(size / BOX, size / BOX, pivot = Offset.Zero) {
                drawRoundRect(Palette.GroundToday, cornerRadius = CornerRadius(26f), size = Size(BOX, BOX))
                if (state == null) empty(measurer) else widget(state, measurer)
            }
        }
        return image.asAndroidBitmap()
    }

    private fun DrawScope.empty(measurer: TextMeasurer) {
        text(measurer, "LearnNihongo", 16f, 80f, style(Baloo, 22f), BOX - 32f, minSize = 16f)
        text(measurer, "Chạm để mở", 16f, 102f, style(BeVietnam, 12f, FontWeight.Bold), BOX - 32f)
    }

    private fun DrawScope.widget(state: WidgetState, measurer: TextMeasurer) {
        flame(lit = state.studiedToday)
        // The streak stops short of the cat: the peeking one starts near x = 84, the sleeping one's ear near x = 74.
        val streakWidth = if (state.card == WidgetCard.DUE) 38f else 28f
        text(measurer, state.streak.toString(), 44f, 40f, style(Baloo, 34f), streakWidth, minSize = 12f)

        pile()
        when (state.card) {
            WidgetCard.DUE -> {
                peek(head = true)
                card()
                peek(head = false)
                text(measurer, state.cardTitle, CARD_X + 12f, CARD_Y + 46f, style(Baloo, 44f), CARD_W - 24f, minSize = 24f)
                text(measurer, state.cardLine, CARD_X + 14f, CARD_Y + 62f, style(BeVietnam, 11f, FontWeight.Bold), CARD_W - 26f, minSize = 8f)
            }
            WidgetCard.ALL_DONE, WidgetCard.NO_CARDS -> {
                card()
                translate(58f, CARD_Y - 144f * 0.44f + 6f) {
                    scale(0.44f, 0.44f, pivot = Offset.Zero) { drawCatShapes(CatPose.SLEEP.shapes) }
                }
                text(measurer, state.cardTitle, CARD_X + 12f, CARD_Y + 38f, style(Baloo, 26f), CARD_W - 24f, minSize = 16f)
                text(measurer, state.cardLine, CARD_X + 13f, CARD_Y + 57f, style(BeVietnam, 11f, FontWeight.Bold), CARD_W - 26f, minSize = 8f)
            }
        }
        text(measurer, state.lessonLine, 16f, 161f, style(Baloo, 13f), BOX - 32f, minSize = 8f)
    }

    /** The head goes behind the card and the paws in front; the head's clip line y = 118 is the card's top edge. */
    private fun DrawScope.peek(head: Boolean) {
        translate(62f, CARD_Y - 118f * 0.5f) {
            scale(0.5f, 0.5f, pivot = Offset.Zero) { drawCatShapes(if (head) peekHead else peekPaws) }
        }
    }

    private fun DrawScope.flame(lit: Boolean) {
        translate(12f, 10f) {
            scale(0.72f, 0.72f, pivot = Offset.Zero) {
                drawPath(flameOuter, if (lit) Palette.CatOrange else FlameOut)
                drawPath(flameOuter, Palette.Ink, style = Stroke(3f, join = StrokeJoin.Round))
                if (lit) drawPath(flameInner, FlameCore)
            }
        }
    }

    /** Two cards fanned out behind the one in front. */
    private fun DrawScope.pile() {
        val pivot = Offset(CARD_X + CARD_W / 2, CARD_Y + CARD_H)
        listOf(-8f to SkillVocab, 7f to SkillKanji).forEach { (degrees, edge) ->
            rotate(degrees, pivot) { cardShape(CARD_X + 4f, CARD_W - 8f, edge, 6f) }
        }
    }

    private fun DrawScope.card() = cardShape(CARD_X, CARD_W, Palette.Cta, 7f)

    private fun DrawScope.cardShape(x: Float, width: Float, edge: Color, stroke: Float) {
        val corner = CornerRadius(14f)
        drawRoundRect(Palette.White, Offset(x, CARD_Y), Size(width, CARD_H), corner)
        drawRoundRect(edge, Offset(x, CARD_Y), Size(width, CARD_H), corner, style = Stroke(stroke))
    }

    private fun style(family: FontFamily, size: Float, weight: FontWeight = FontWeight.ExtraBold) =
        TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, color = Palette.Ink)

    /** One line with its baseline at [baseline]; shrinks to [maxWidth], down to [minSize], then cuts with "…". */
    private fun DrawScope.text(
        measurer: TextMeasurer,
        text: String,
        x: Float,
        baseline: Float,
        style: TextStyle,
        maxWidth: Float,
        minSize: Float = style.fontSize.value,
    ) {
        var current = style
        var layout = measurer.measure(text, current, maxLines = 1, softWrap = false)
        while (layout.size.width > maxWidth && current.fontSize.value > minSize) {
            current = current.copy(fontSize = (current.fontSize.value - 1f).coerceAtLeast(minSize).sp)
            layout = measurer.measure(text, current, maxLines = 1, softWrap = false)
        }
        if (layout.size.width > maxWidth) {
            layout = measurer.measure(
                text, current, overflow = TextOverflow.Ellipsis, softWrap = false, maxLines = 1,
                constraints = Constraints(maxWidth = maxWidth.toInt()),
            )
        }
        drawText(layout, topLeft = Offset(x, baseline - layout.firstBaseline))
    }
}
