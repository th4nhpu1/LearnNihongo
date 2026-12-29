package app.learnnihongo.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.UpcomingLesson
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import kotlin.math.min
import kotlin.math.roundToInt

/** S03: lessons as cards along a winding path. */
@Composable
fun PathScreen(
    state: PathState,
    onLesson: (String) -> Unit,
    onTab: (Int) -> Unit,
    onSources: () -> Unit = {},
    onImport: () -> Unit = {},
    onKana: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(Palette.GroundPath)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 28.dp),
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Lộ trình N5", style = Type.headline.copy(fontSize = 34.sp), modifier = Modifier.semantics { heading() })
                Text("Một lộ trình gộp Genki và Minna no Nihongo.", style = Type.small)
            }
            Road(state, onLesson, onKana, Modifier.padding(top = 20.dp))
            AppButton(
                "Nạp bài mới",
                onImport,
                Modifier.padding(top = 24.dp).align(Alignment.CenterHorizontally),
                kind = ButtonKind.SECONDARY,
            )
            AppButton(
                "Nguồn dữ liệu",
                onSources,
                Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally),
                kind = ButtonKind.QUIET,
            )
        }
        TabBar(MainTabs, 1, onTab)
    }
}

/** Cards alternate left and right; the trail is drawn through their measured places. */
@Composable
private fun Road(state: PathState, onLesson: (String) -> Unit, onKana: () -> Unit, modifier: Modifier) {
    // The kana refresher is the first stop, before the lessons.
    val count = 1 + state.lessons.size + state.upcoming.size
    val centres = remember(count) { Array(count) { Offset.Zero } }
    val current = state.lessons.indexOfFirst { it.lesson.id == state.currentId }
    val catIndex = if (current < 0) -1 else current + 1
    Layout(
        modifier = modifier.fillMaxWidth().drawBehind { trail(centres) },
        content = {
            KanaStop(onKana)
            state.lessons.forEach { overview ->
                if (overview.lesson.id == state.currentId) {
                    CurrentLesson(overview, state.glyphs[overview.lesson.id]) { onLesson(overview.lesson.id) }
                } else {
                    OtherLesson(overview, state.glyphs[overview.lesson.id]) { onLesson(overview.lesson.id) }
                }
            }
            state.upcoming.forEach { Upcoming(it) }
            Cat(CatPose.REACH)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val margin = 20.dp.roundToPx()
        val gap = 30.dp.roundToPx()
        val cardWidth = min(252.dp.roundToPx(), width - margin - 90.dp.roundToPx())
        val cards = measurables.dropLast(1).map { it.measure(Constraints.fixedWidth(cardWidth)) }
        // The cat sits beside the current card and reaches over its border only.
        val cardRight = margin + cardWidth
        val catWidth = min(130.dp.roundToPx(), width - cardRight + 16.dp.roundToPx())
        val cat = measurables.last().measure(Constraints.fixedWidth(catWidth))

        val lefts = cards.indices.map { if (it % 2 == 0) width - margin - cardWidth else margin }
        val tops = IntArray(cards.size)
        var y = 0
        cards.forEachIndexed { i, card ->
            tops[i] = y
            centres[i] = Offset(lefts[i] + cardWidth / 2f, y + card.height / 2f)
            y += card.height + gap
        }
        layout(width, (y - gap).coerceAtLeast(0)) {
            cards.forEachIndexed { i, card -> card.place(lefts[i], tops[i]) }
            if (catIndex >= 0) {
                val x = if (catIndex % 2 == 1) lefts[catIndex] + cardWidth - 16.dp.roundToPx() else lefts[catIndex] - catWidth + 16.dp.roundToPx()
                cat.place(x.coerceIn(0, width - catWidth), tops[catIndex] + (cards[catIndex].height * 0.22f).roundToInt())
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.trail(centres: Array<Offset>) {
    if (centres.isEmpty()) return
    val near = 36.dp.toPx()
    val far = size.width - near
    val path = Path().apply {
        moveTo(centres[0].x, centres[0].y)
        for (i in 1 until centres.size) {
            val a = centres[i - 1]
            val b = centres[i]
            val side = if (i % 2 == 0) far + near else near - near
            cubicTo(side, a.y, side, b.y, b.x, b.y)
        }
    }
    drawPath(path, Palette.White, style = Stroke(30.dp.toPx(), cap = StrokeCap.Round))
    drawPath(
        path,
        Palette.PathEdge,
        style = Stroke(
            5.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 16.dp.toPx())),
        ),
    )
}

@Composable
private fun KanaStop(onClick: () -> Unit) {
    KarutaCard(
        Skill.VOCAB,
        size = CardSize.SMALL,
        showKana = false,
        edge = Palette.PathEdge,
        onClick = onClick,
        onClickLabel = "Mở phần ôn kana",
        horizontalAlignment = Alignment.Start,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Glyph(LessonGlyph("あア", null), Palette.Ink, Modifier.align(Alignment.CenterVertically))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ôn kana", style = Type.title.copy(fontSize = 16.sp))
                Text("Tuỳ chọn: hiragana, katakana", style = Type.smallStrong)
            }
        }
    }
}

@Composable
private fun NumberBadge(number: Int, size: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = size.dp).width(size.dp).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(number.toString(), style = Type.title.copy(fontSize = (size * 0.52f).sp), color = Palette.White)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tags(genki: List<Int>, minna: List<Int>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val tags = genki.map { "Genki $it" } + minna.map { "Minna $it" }
        tags.forEach {
            Text(
                it,
                style = Type.smallStrong.copy(fontSize = 12.sp),
                modifier = Modifier.clip(Shapes.small).background(Palette.PathTag).padding(horizontal = 8.dp, vertical = 1.dp),
            )
        }
    }
}

private fun status(overview: LessonOverview): String = when {
    overview.completed -> "Đã xong"
    overview.started -> "Đang học, ${overview.done}/${overview.total} phần"
    else -> "Chưa bắt đầu"
}

@Composable
private fun CurrentLesson(overview: LessonOverview, glyph: LessonGlyph?, onClick: () -> Unit) {
    val lesson = overview.lesson
    KarutaCard(
        Skill.KANJI,
        size = CardSize.HERO,
        showKana = false,
        edge = Palette.Cta,
        onClick = onClick,
        onClickLabel = "Mở bài ${lesson.number}",
        horizontalAlignment = Alignment.Start,
        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (glyph != null) {
                        Text(
                            glyph.text,
                            style = Type.japaneseHero.copy(fontSize = if (glyph.text.length > 1) 40.sp else 60.sp),
                            softWrap = false,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                        glyph.hanViet?.let {
                            Text(it, style = Type.hanVietHero.copy(fontSize = 13.sp), modifier = Modifier.padding(bottom = 10.dp))
                        }
                    }
                }
                NumberBadge(lesson.number, 48, Palette.Cta)
            }
            Text("Bài ${lesson.number}: ${lesson.title}", style = Type.title.copy(fontSize = 20.sp))
            Tags(lesson.genki, lesson.minna)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(if (overview.completed) AppIcon.CHECK else AppIcon.PEN, size = 18.dp, tint = Skill.KANJI.text, width = 2.6f)
                Text(status(overview), style = Type.smallStrong, color = Skill.KANJI.text)
            }
            PipRow(
                pips(overview.done, overview.total),
                "Đã xong ${overview.done} trên ${overview.total} phần",
                color = Palette.Cta,
                pipWidth = 18.dp,
                pipHeight = 24.dp,
            )
            val next = overview.next
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(Shapes.hero)
                    .background(Palette.WrongGround)
                    .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val label = when {
                    next == null -> "Xem lại bài"
                    overview.started -> "Học tiếp: ${next.skill.label}"
                    else -> "Bắt đầu: ${next.skill.label}"
                }
                Text(label, Modifier.weight(1f), style = Type.buttonCompact, color = Skill.KANJI.text)
                Icon(AppIcon.NEXT, size = 22.dp, tint = Skill.KANJI.text, width = 3f)
            }
        }
    }
}

@Composable
private fun OtherLesson(overview: LessonOverview, glyph: LessonGlyph?, onClick: () -> Unit) {
    val lesson = overview.lesson
    KarutaCard(
        Skill.VOCAB,
        size = CardSize.SMALL,
        showKana = false,
        edge = if (overview.completed) Palette.DeepGreen else Palette.PathEdge,
        onClick = onClick,
        horizontalAlignment = Alignment.Start,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (glyph != null) Glyph(glyph, Palette.Ink, Modifier.align(Alignment.CenterVertically))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Bài ${lesson.number}: ${lesson.title}", style = Type.title.copy(fontSize = 16.sp))
                Tags(lesson.genki, lesson.minna)
                Text(status(overview), style = Type.smallStrong)
            }
            NumberBadge(lesson.number, 30, Palette.PathEdge)
        }
    }
}

@Composable
private fun Glyph(glyph: LessonGlyph, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            glyph.text,
            style = Type.japaneseHero.copy(fontSize = if (glyph.text.length > 1) 28.sp else 36.sp),
            color = color,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
        glyph.hanViet?.let {
            Text(it, style = Type.hanVietHero.copy(fontSize = 13.sp), color = color, textAlign = TextAlign.Center)
        }
    }
}

/** Not available yet: a dashed outline, no white fill, secondary text. Not tappable. */
@Composable
private fun Upcoming(lesson: UpcomingLesson) {
    Row(
        Modifier
            .graphicsLayer { rotationZ = if (lesson.number % 2 == 0) 1.5f else -1.5f }
            .heightIn(min = 112.dp)
            .clip(Shapes.medium)
            .background(Palette.GroundPath)
            .drawBehind {
                val stroke = 3.dp.toPx()
                drawRoundRect(
                    Palette.OutlineStrong,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx()))),
                )
            }
            .semantics(mergeDescendants = true) {}
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Glyph(LessonGlyph(lesson.glyph, lesson.hanViet), Palette.Ink2)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bài ${lesson.number}: ${lesson.title}", style = Type.title.copy(fontSize = 16.sp), color = Palette.Ink2)
            Tags(listOf(lesson.genki), listOf(lesson.minna))
            Text("Sắp có", style = Type.smallStrong, color = Palette.Ink2)
        }
    }
}
