package app.learnnihongo.ui.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.exam.AnswerStatus
import app.learnnihongo.core.exam.ReviewFilter
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type
import kotlinx.coroutines.launch

class ResultActions(
    val onClose: () -> Unit = {},
    val onFilter: (ReviewFilter) -> Unit = {},
    val onAddWord: (String) -> Unit = {},
    val onLesson: (String) -> Unit = {},
    val onReplay: (ReviewItemUi) -> Unit = {},
)

/** The fixed blocks above the question list. */
private const val HEADER_ITEMS = 2

/** S18: the estimate, correct answers per section and the review of every question. */
@Composable
fun ExamResultScreen(ui: ResultUi, actions: ResultActions, expanded: Set<String> = emptySet()) {
    var open by rememberSaveable { mutableStateOf(ArrayList(expanded)) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Indigo)) {
        TopBar(actions.onClose)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Summary(ui) {
                        actions.onFilter(ReviewFilter.WRONG)
                        scope.launch { list.animateScrollToItem(HEADER_ITEMS - 1) }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Xem lại câu hỏi",
                        Modifier.semantics { heading() },
                        style = Type.title.copy(fontSize = Type.title.fontSize * 1.15f),
                        color = Palette.White,
                    )
                    SegmentedControl(
                        listOf("Tất cả", "Sai", "Bỏ trống", "Đánh dấu"),
                        ui.filter.ordinal,
                        { actions.onFilter(ReviewFilter.entries[it]) },
                    )
                    if (ui.items.isEmpty()) Text("Không có câu nào.", color = Palette.White)
                }
            }
            items(ui.items, key = { it.id }) { item ->
                QuestionCard(item, item.id in open, ui, actions) {
                    open = ArrayList(if (item.id in open) open - item.id else open + item.id)
                }
            }
        }
        FooterBar(Indigo) {
            AppButton("Về phòng thi", actions.onClose, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Summary(ui: ResultUi, onWrong: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(ui.headline, Modifier.semantics { heading() }, style = Type.headline, color = Palette.White)
            Text(ui.meta, style = Type.small, color = OnIndigoSoft)
        }
        // The cat celebrates a pass and otherwise just reads: no scolding.
        val passed = ui.estimate?.passed == true
        Cat(if (passed) CatPose.HAPPY else CatPose.READ, Modifier.width(if (passed) 92.dp else 84.dp), hidden = true)
    }
    ui.estimate?.let { Score(ui, it) }
    ui.needsWork?.let {
        Column(
            Modifier.fillMaxWidth().clip(Shapes.medium).background(Palette.White).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(it, style = Type.bodyStrong)
            Text("Tiếp theo: xem lại câu sai, rồi thi riêng phần này.")
            AppButton("Xem câu sai", onWrong, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        }
    }
    ui.noEstimate?.let { ExamNotice(it) }
    if (ui.estimate != null) {
        ExamNotice("Điểm JLPT thật có thể chênh lệch đáng kể. Ước tính quy đổi từ số câu đúng của từng nhóm.")
    }
    ui.remarks.forEach { Text(it, style = Type.small, color = OnIndigoSoft) }
    Text(
        "Câu đúng theo phần",
        Modifier.semantics { heading() },
        style = Type.title.copy(fontSize = Type.title.fontSize * 1.15f),
        color = Palette.White,
    )
    if (largeText()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { ui.counts.forEach { Count(it, Modifier.fillMaxWidth()) } }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ui.counts.forEach { Count(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun Score(ui: ResultUi, estimate: EstimateUi) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.hero)
            .background(Palette.White)
            .border(8.dp, Palette.Warning, Shapes.hero)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Centered {
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("${estimate.total}", Modifier.alignByBaseline(), style = Type.display.copy(fontSize = Type.display.fontSize * 1.6f), color = Indigo)
                Text("/180 ước tính", Modifier.alignByBaseline(), style = Type.title)
            }
        }
        estimate.areas.forEach { Area(it) }
        Text(
            "Mốc đỗ ${ui.meta.substringBefore(',')}: ${estimate.passTotal}/180 và đủ điểm tối thiểu cả hai nhóm.",
            Modifier.fillMaxWidth(),
            style = Type.small,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Area(area: AreaUi) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(area.name, Modifier.weight(1f), style = Type.bodyStrong)
            Text("${area.points}/${area.max}", style = Type.title)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp).clearAndSetSemantics {}) {
            Box(Modifier.fillMaxSize().clip(Shapes.pill).background(Palette.ExamPanel)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(area.points.toFloat() / area.max).clip(Shapes.pill).background(Indigo))
            }
            Box(Modifier.offset(x = maxWidth * (area.minimum.toFloat() / area.max) - 2.dp).width(4.dp).fillMaxHeight().background(Palette.Ink))
        }
        Text("Tối thiểu ${area.minimum}, ${if (area.reached) "đã vượt" else "chưa đạt"}", style = Type.small)
    }
}

@Composable
private fun Count(count: CountUi, modifier: Modifier) {
    KarutaCard(count.kind.skill, modifier, size = CardSize.SMALL) {
        Column(Modifier.padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.kind.label, style = Type.smallStrong, textAlign = TextAlign.Center)
            Text(
                if (count.leftOut) "Bỏ" else "${count.correct}/${count.total}",
                style = Type.headline.copy(fontSize = Type.headline.fontSize * 0.8f),
                maxLines = 1,
                softWrap = false,
            )
            val minutes = count.minutes
            Text(
                when {
                    count.leftOut -> "không tính"
                    minutes == null -> "không tính giờ"
                    else -> "$minutes phút"
                },
                style = Type.caption,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionCard(item: ReviewItemUi, open: Boolean, ui: ResultUi, actions: ResultActions, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(Shapes.medium).background(Palette.White)) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(pressedScale = 1f, radius = 18.dp, onClick = onToggle)
                .semantics { stateDescription = if (open) "Đang mở" else "Đang đóng" }
                .heightIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusChip(item.status)
                    if (item.flagged) Chip(AppIcon.FLAG, "Đánh dấu", Palette.White, Palette.Ink)
                    Text("${item.section.shortLabel}, câu ${item.number}", style = Type.smallStrong)
                }
                val stem = item.prompt.ifEmpty { item.ask }.ifEmpty { item.script.firstOrNull()?.ja.orEmpty() }
                Text(japaneseInline(keepBlanks(stem)), style = Type.choice, maxLines = if (open) Int.MAX_VALUE else 2)
            }
            Icon(AppIcon.DOWN, Modifier.rotate(if (open) 180f else 0f), size = 20.dp, width = 3f)
        }
        if (open) Details(item, ui, actions)
    }
}

@Composable
private fun Details(item: ReviewItemUi, ui: ResultUi, actions: ResultActions) {
    Column(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Palette.ExamPanel))
        if (item.instructionJa.isNotEmpty()) Text(japaneseInline(item.instructionJa), style = Type.smallStrong)
        Text(japaneseInline(item.instruction), style = Type.small)
        if (item.passage.isNotEmpty()) Passage(item.passage)
        if (item.script.isNotEmpty()) Transcript(item, ui, actions)
        item.spokenOptions.forEach { Text(japaneseInline(it)) }
        Answer("Bạn chọn", item.chosen ?: "Bỏ trống", Palette.Ink)
        Answer("Đáp án đúng", item.right, Palette.Correct)
        Text(japaneseInline(item.explanation))
        item.words.forEach { Word(it, actions) }
        item.lesson?.let { (id, number) ->
            AppButton("Xem bài $number", { actions.onLesson(id) }, kind = ButtonKind.QUIET, icon = AppIcon.NEXT)
        }
    }
}

@Composable
private fun Answer(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = Type.smallStrong, color = color)
        Text(japaneseInline(value), style = Type.choice, color = color)
    }
}

@Composable
private fun Transcript(item: ReviewItemUi, ui: ResultUi, actions: ResultActions) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.small).background(app.learnnihongo.ui.theme.Skill.LISTENING.tint).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lời thoại", Modifier.weight(1f).semantics { heading() }, style = Type.title)
            if (ui.voice) {
                val playing = ui.playing == item.id
                RoundIconButton(
                    if (playing) AppIcon.STOP else AppIcon.SOUND,
                    if (playing) "Dừng" else "Nghe lại câu ${item.number}",
                    { actions.onReplay(item) },
                    raised = false,
                )
            }
        }
        item.script.forEach { line ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(line.speaker, style = Type.smallStrong)
                Text(japaneseInline(line.ja), style = Type.choice)
                Text(line.vi, style = Type.small)
            }
        }
        if (item.ask.isNotEmpty()) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text("Câu hỏi", style = Type.smallStrong)
                Text(japaneseInline(item.ask), style = Type.choice)
            }
        }
    }
}

@Composable
private fun Word(word: WordUi, actions: ResultActions) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.small).border(2.dp, Palette.OutlineIdle, Shapes.small).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            val reading = if (word.kana == word.ja) "" else "（${word.kana}）"
            Text(japaneseInline(word.ja + reading), style = Type.title)
            word.hanViet?.let { Text(it.uppercase(app.learnnihongo.ui.components.VietnameseLocale), style = Type.hanViet) }
            Text(word.meaning, style = Type.small)
        }
        AppButton(
            if (word.added) "Đã thêm vào thẻ ôn" else "Thêm vào thẻ ôn",
            { actions.onAddWord(word.cardId) },
            Modifier.fillMaxWidth(),
            kind = ButtonKind.SECONDARY,
            enabled = !word.added,
            icon = if (word.added) AppIcon.CHECK else AppIcon.PLUS,
        )
    }
}

@Composable
private fun StatusChip(status: AnswerStatus) {
    when (status) {
        AnswerStatus.RIGHT -> Chip(AppIcon.CHECK, "Đúng", Palette.Correct, Palette.CorrectGround)
        AnswerStatus.WRONG -> Chip(AppIcon.CROSS, "Chưa đúng", Palette.Wrong, Palette.WrongGround)
        AnswerStatus.BLANK -> Chip(AppIcon.MINUS, "Bỏ trống", Palette.Ink, Palette.ExamPanel)
    }
}

@Composable
private fun Chip(icon: AppIcon, label: String, color: androidx.compose.ui.graphics.Color, ground: androidx.compose.ui.graphics.Color) {
    Row(
        Modifier.clip(Shapes.pill).background(ground).padding(start = 7.dp, end = 9.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, size = 14.dp, tint = color, width = 3.2f)
        Text(label, style = Type.smallStrong, color = color)
    }
}
