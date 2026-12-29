package app.learnnihongo.ui.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.drawCat
import app.learnnihongo.ui.components.pinnedEdge
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import kotlin.math.max
import kotlin.math.min

/** S02. The card picture shrinks to give the button and the lesson panel their room; then the page scrolls. */
@Composable
fun TodayScreen(state: TodayState, onReview: () -> Unit, onContinue: () -> Unit, onTab: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().background(Palette.GroundToday)) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        ) {
            val viewport = constraints.maxHeight
            StageLayout(
                minHeight = viewport,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                header = { Header(state) },
                stage = { if (state.dueCount > 0) DueStage(onReview) else RestStage() },
                actions = { Actions(state, onReview, onContinue) },
            )
        }
        TabBar(MainTabs, 0, onTab)
    }
}

/** Header at the top, actions at the bottom, the picture in what is left but never below 160dp. */
@Composable
private fun StageLayout(
    minHeight: Int,
    modifier: Modifier,
    header: @Composable () -> Unit,
    stage: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    Layout(contents = listOf(header, stage, actions), modifier = modifier) { (head, picture, foot), constraints ->
        val loose = Constraints(maxWidth = constraints.maxWidth)
        val top = head.map { it.measure(loose) }
        val bottom = foot.map { it.measure(loose) }
        val used = top.sumOf { it.height } + bottom.sumOf { it.height }
        val room = max(160.dp.roundToPx(), minHeight - used)
        val middle = picture.map { it.measure(Constraints.fixed(constraints.maxWidth, room)) }
        layout(constraints.maxWidth, used + room) {
            var y = 0
            (top + middle + bottom).forEach {
                it.place(0, y)
                y += it.height
            }
        }
    }
}

@Composable
private fun Header(state: TodayState) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Text("Hôm nay", style = Type.display, modifier = Modifier.semantics { heading() })
        val due = when {
            state.dueCount > 0 -> "${state.dueCount} thẻ đến hạn ôn"
            state.nextReview != null -> "Hết thẻ đến hạn"
            else -> "Chưa có thẻ ôn"
        }
        Text(due, style = Type.title)
        if (state.dueCount == 0 && state.nextReview != null) Text("Lần ôn tiếp theo: ${state.nextReview}")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(state: TodayState, onReview: () -> Unit, onContinue: () -> Unit) {
    val due = state.dueCount > 0
    val part = state.next?.skill?.label
    Column(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val button = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        if (due) {
            AppButton("Ôn ${state.dueCount} thẻ", onReview, button)
        } else {
            AppButton(if (part != null) "Học tiếp: $part" else "Xem lại bài", onContinue, button)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Shapes.hero)
                .background(Palette.DeepGreen)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(state.lessonTitle, style = Type.title.copy(fontSize = 18.sp), color = Palette.White)
            val count = "Đã xong ${state.done}/${state.total} phần"
            if (due) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(count, style = Type.small, color = Palette.White)
                        FlatBar(state.done, state.total)
                        Text(
                            if (part != null) "Tiếp theo: $part" else "Đã xong cả bài",
                            style = Type.small,
                            color = Palette.White,
                        )
                    }
                    Box(
                        Modifier
                            .heightIn(min = 48.dp)
                            .pressable(ring = Palette.Warning, onClick = onContinue)
                            .clip(Shapes.pill)
                            .background(Palette.White)
                            .padding(horizontal = 22.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (part != null) "Học tiếp" else "Xem lại", style = Type.buttonCompact, color = Palette.DeepGreen)
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    FlatBar(state.done, state.total)
                    Text(count, style = Type.small, color = Palette.White)
                }
            }
        }
    }
}

/** Flat yellow bars; the figure next to them says the same. */
@Composable
private fun FlatBar(done: Int, total: Int) {
    Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) {
            Box(
                Modifier
                    .size(17.dp, 8.dp)
                    .clip(Shapes.small)
                    .background(if (it < done) Palette.Warning else Color(0xFF4F9275)),
            )
        }
    }
}

// The pictures below are drawn in the units of the 390-wide design board.

private fun DrawScope.fitBoard(area: Rect, block: DrawScope.() -> Unit) {
    val scale = min(size.width / area.width, size.height / area.height)
    withTransform({
        translate((size.width - area.width * scale) / 2, (size.height - area.height * scale) / 2)
        scale(scale, scale, pivot = Offset.Zero)
        translate(-area.left, -area.top)
    }, block)
}

private fun DrawScope.card(left: Float, top: Float, width: Float, height: Float, radius: Float, edge: Float) {
    drawRoundRect(Palette.White, Offset(left, top), Size(width, height), CornerRadius(radius))
    drawRoundRect(Skill.VOCAB.edge, Offset(left, top), Size(width, height), CornerRadius(radius), style = Stroke(edge))
}

/** Text centred on x with its baseline on y, in board units whatever the system font size is. */
private fun DrawScope.boardText(measurer: TextMeasurer, text: String, x: Float, y: Float, size: Float, style: TextStyle) {
    val layout = measurer.measure(
        text,
        style.copy(fontSize = size.sp, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified),
        density = Density(1f, 1f),
    )
    drawText(layout, color = style.color, topLeft = Offset(x - layout.size.width / 2f, y - layout.firstBaseline))
}

private fun DrawScope.kanaDot(measurer: TextMeasurer, x: Float, y: Float, radius: Float) {
    drawCircle(Skill.VOCAB.edge, radius, Offset(x, y))
    boardText(measurer, "ご", x, y + radius * 0.42f, radius * 1.18f, Type.japaneseSentence.copy(color = Palette.White))
}

private val foldPath: Path by lazy { PathParser().parsePathString("M56 396Q164 382 272 396V462Q272 480 254 480H74Q56 480 56 462Z").toPath() }
private val foldEdge: Path by lazy { PathParser().parsePathString("M56 396Q164 382 272 396").toPath() }
private val foldArrow: Path by lazy { PathParser().parsePathString("M140 438q24-22 48 0m0 0l-1-13m1 13l-13-1").toPath() }

/** The fan of cards with the cat reaching for the top one. The reach plays once. */
@Composable
private fun DueStage(onReview: () -> Unit) {
    val measurer = rememberTextMeasurer()
    val reduced = LocalReducedMotion.current
    val time = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            time.snapTo(1f)
        } else {
            time.animateTo(1f, tween(Motion.REACH, Motion.REACH_DELAY, LinearEasing))
        }
    }
    // Rises and falls once between two points of the timeline, as in the design's keyframes.
    fun pulse(start: Float, peak: Float): Float {
        val t = time.value
        return when {
            t <= start || t >= 1f -> 0f
            t < peak -> Motion.Ease.transform((t - start) / (peak - start))
            else -> 1f - Motion.Ease.transform((t - peak) / (1f - peak))
        }
    }
    Canvas(
        Modifier
            .fillMaxSize()
            .pressable(pressedScale = 1f, role = Role.Button, onClickLabel = "Lật thẻ trên cùng để ôn", onClick = onReview)
            .semantics {
                contentDescription = "Thẻ karuta 学生, HỌC SINH, và chú mèo đang với tay lấy thẻ"
                role = Role.Button
            },
    ) {
        fitBoard(Rect(0f, 122f, 390f, 560f)) {
            val japanese = Type.japaneseSentence.copy(color = Palette.Ink)
            val hanViet = Type.hanVietHero.copy(color = Palette.Ink)
            withTransform({ rotate(-17f, Offset(130f, 330f)) }) { card(42f, 170f, 190f, 280f, 18f, 10f) }
            withTransform({ rotate(13f, Offset(235f, 290f)) }) {
                card(142f, 142f, 196f, 284f, 18f, 10f)
                boardText(measurer, "本", 284f, 236f, 58f, japanese)
                kanaDot(measurer, 301f, 178f, 21f)
            }
            val grab = pulse(0.52f, 0.68f)
            withTransform({
                translate(0f, -4f * grab)
                rotate(-2.5f * grab, Offset(150f, 420f))
                rotate(-5f, Offset(165f, 324f))
            }) {
                card(50f, 160f, 228f, 326f, 22f, 12f)
                kanaDot(measurer, 236f, 203f, 27f)
                boardText(measurer, "学生", 164f, 318f, 86f, japanese)
                boardText(measurer, "HỌC", 121f, 358f, 22f, hanViet)
                boardText(measurer, "SINH", 207f, 358f, 22f, hanViet)
                drawPath(foldPath, Palette.MintFold)
                drawPath(foldEdge, Skill.VOCAB.edge, style = Stroke(4f))
                drawPath(foldArrow, Palette.DeepGreen, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val reach = pulse(0.45f, 0.62f)
            withTransform({
                translate(206f, 368f)
                scale(0.99f, 0.99f, pivot = Offset.Zero)
            }) {
                drawCat(CatPose.REACH) {
                    translate(-6f * reach, -7f * reach)
                    rotate(5f * reach, Offset(118f, 128f))
                }
            }
        }
    }
}

/** Nothing due: the cat asleep on the cards, all face down. */
@Composable
private fun RestStage() {
    Canvas(
        Modifier.fillMaxSize().semantics {
            contentDescription = "Chú mèo đang ngủ trên chồng thẻ đã úp"
            role = Role.Image
        },
    ) {
        fitBoard(Rect(40f, 200f, 350f, 540f)) {
            listOf(Triple(-10f, 34f, -5f), Triple(8f, 18f, 4f), Triple(0f, 0f, 0f)).forEach { (dx, dy, angle) ->
                withTransform({
                    translate(dx, dy)
                    rotate(angle, Offset(195f, 400f))
                }) {
                    card(72f, 318f, 246f, 170f, 20f, 10f)
                    drawRoundRect(Palette.MintFold, Offset(88f, 334f), Size(214f, 138f), CornerRadius(10f))
                }
            }
            drawCircle(Palette.White, 30f, Offset(195f, 412f))
            drawCircle(Skill.VOCAB.edge, 30f, Offset(195f, 412f), style = Stroke(6f))
            drawCircle(Skill.VOCAB.edge, 12f, Offset(195f, 412f))
            withTransform({
                translate(69f, 202f)
                scale(1.1f, 1.1f, pivot = Offset.Zero)
            }) { drawCat(CatPose.SLEEP) }
        }
    }
}
