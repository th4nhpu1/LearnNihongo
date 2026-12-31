package app.learnnihongo.ui.write

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.StrokeVerdict
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.MessageCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

class WriteActions(
    val onClose: () -> Unit = {},
    val onMode: (WritingMode) -> Unit = {},
    val onTouch: () -> Unit = {},
    val onStroke: (List<Point>) -> Unit = {},
    val onOrderShown: (Int) -> Unit = {},
    val onHint: () -> Unit = {},
    val onOrder: () -> Unit = {},
    val onRestart: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onNext: () -> Unit = {},
)

@Composable
fun WriteRoute(container: AppContainer, lessonId: String, char: String?, onClose: () -> Unit) {
    val model: WriteViewModel = viewModel(
        key = "write/$lessonId/$char",
        factory = viewModelFactory {
            initializer {
                WriteViewModel(container.content, container.study, container.availability, createSavedStateHandle(), lessonId, char, container.sfx)
            }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.WRITING.tint) { ui ->
        WriteScreen(
            ui,
            WriteActions(
                onClose = onClose,
                onMode = model::mode,
                onTouch = model::touch,
                onStroke = model::draw,
                onOrderShown = model::orderShown,
                onHint = model::hint,
                onOrder = model::showOrder,
                onRestart = model::restart,
                onSkip = model::skip,
                onNext = model::next,
            ),
        )
    }
}

private val Ground = Skill.WRITING.tint

/** S07: the writing box is the hero. One character can be traced; the lesson's practice is from memory only. */
@Composable
fun WriteScreen(ui: WriteUi?, actions: WriteActions) {
    if (ui == null) {
        Column(Modifier.fillMaxSize().background(Ground)) {
            TopBar(actions.onClose)
            MessageCard("Chưa có dữ liệu nét chữ để luyện.", Modifier.padding(20.dp))
        }
        return
    }
    val practice = ui.practice
    val finished = practice.isComplete
    val strokes = practice.strokes.size
    val scroll = rememberScrollState()
    // The skip offer appears below the box; bring it into view without the user looking for it.
    LaunchedEffect(practice.canSkip) {
        if (practice.canSkip) {
            withFrameNanos {}
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    Column(Modifier.fillMaxSize().background(Ground)) {
        TopBar(actions.onClose, count = if (finished) "Xong" else "Nét ${practice.doneStrokes + 1}/$strokes") {
            PipRow(
                pips(practice.doneStrokes, strokes),
                "Đã viết ${practice.doneStrokes} trên $strokes nét",
                color = Skill.WRITING.edge,
                pipWidth = if (strokes <= 4) 34.dp else 16.dp,
            )
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // Fits the box, the header and the feedback in one view where the screen is tall enough.
            val width = maxWidth - 40.dp
            // A short screen or large text: the feedback moves above the box, where it is seen
            // without scrolling, and the cat and the stroke chips give up their room.
            val compact = !finished && maxHeight / LocalDensity.current.fontScale < 440.dp
            val box = if (compact) {
                minOf(width, maxOf(220.dp, maxHeight - 300.dp))
            } else if (finished) {
                minOf(width, 264.dp, maxOf(200.dp, maxHeight - 260.dp))
            } else {
                minOf(width, 350.dp, maxOf(240.dp, maxHeight - 250.dp))
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Header(ui, cat = !compact)
                if (!finished && ui.single) {
                    SegmentedControl(
                        listOf("Tô theo mẫu", "Viết từ trí nhớ"),
                        if (practice.mode == WritingMode.TRACE) 0 else 1,
                        { actions.onMode(if (it == 0) WritingMode.TRACE else WritingMode.MEMORY) },
                    )
                }
                if (compact) Message(ui)
                WritingBox(
                    ui,
                    size = box,
                    description = when {
                        finished -> "Chữ đã viết xong"
                        else -> "Ô viết. Viết nét ${practice.doneStrokes + 1} trên $strokes"
                    },
                    onTouch = actions.onTouch,
                    onStroke = actions.onStroke,
                    onOrderShown = actions.onOrderShown,
                )
                if (finished) Finished(ui, actions) else {
                    if (!compact) {
                        Chips(ui)
                        Message(ui)
                    }
                    if (practice.canSkip) {
                        AppButton("Bỏ qua nét này", actions.onSkip, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                    }
                }
            }
        }
        FooterBar(Ground) {
            if (!finished) {
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tool("Gợi ý", Modifier.weight(4f), !practice.isHintShown && ui.demo == 0, actions.onHint)
                    // The order shows the answer, so the practice from memory has it only afterwards.
                    if (ui.single) Tool("Xem thứ tự nét", Modifier.weight(6f), true, actions.onOrder)
                    Tool("Viết lại chữ", Modifier.weight(5f), true, actions.onRestart)
                }
            } else {
                if (!ui.single && ui.index < ui.count - 1) {
                    AppButton("Chữ tiếp theo", actions.onNext, Modifier.fillMaxWidth())
                } else {
                    AppButton(if (ui.single) "Quay lại" else "Về bài học", actions.onClose, Modifier.fillMaxWidth())
                }
                if (!ui.single && ui.index < ui.count - 1) {
                    AppButton("Về bài học", actions.onClose, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
                }
            }
        }
    }
}

@Composable
private fun Header(ui: WriteUi, cat: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                japaneseInline(ui.meaning),
                style = Type.headline.copy(fontSize = 28.sp),
                color = Skill.WRITING.text,
                modifier = Modifier.semantics { heading() },
            )
            // In memory mode the character itself is not named.
            val readings = if (ui.readings.isEmpty()) "" else " Âm đọc ${ui.readings.joinToString("、")}"
            Text(japaneseInline("Viết, ${ui.practice.strokes.size} nét.$readings"))
        }
        if (cat && !ui.practice.isComplete) Cat(CatPose.BRUSH, Modifier.width(72.dp), hidden = true)
    }
}

/** The stroke before, the current one and the next: never colour alone. */
@Composable
private fun Chips(ui: WriteUi) {
    val practice = ui.practice
    val total = practice.strokes.size
    val current = practice.doneStrokes
    val from = (current - 1).coerceAtMost(total - 3).coerceAtLeast(0)
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (from until minOf(total, from + 3)).forEach { i ->
            val skipped = i in practice.skippedStrokes
            val done = i < current
            val bad = i == current && ui.rejected != null
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 36.dp)
                    .clip(shape)
                    .background(if (done) Skill.WRITING.text else if (bad) Palette.WrongGround else Palette.White)
                    .border(2.dp, if (done) Skill.WRITING.text else if (bad) Palette.Wrong else Palette.OutlineStrong, shape)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (done) Palette.White else if (bad) Palette.Wrong else Palette.Ink
                if (done && !skipped) Icon(AppIcon.CHECK, size = 16.dp, tint = color, width = 3.2f)
                if (bad) Icon(AppIcon.CROSS, size = 16.dp, tint = color, width = 3.2f)
                val word = if (skipped) " bỏ qua" else if (done) " đúng" else if (bad) " sai" else ""
                Text("Nét ${i + 1}$word", style = Type.smallStrong, color = color, textAlign = TextAlign.Center)
            }
        }
    }
}

/** What happened and what to do now; read out when it changes. */
fun writeMessage(ui: WriteUi): String {
    val practice = ui.practice
    val number = practice.doneStrokes + 1
    val rejected = ui.rejected
    return when {
        ui.demo != 0 -> "Đang xem thứ tự nét."
        rejected != null -> {
            val why = when (rejected.verdict) {
                StrokeVerdict.WRONG_ORDER -> "Nét $number sai thứ tự nét."
                StrokeVerdict.WRONG_DIRECTION -> "Nét $number sai hướng nét. Mũi tên chỉ hướng đúng."
                else -> "Nét $number chưa đúng."
            }
            val help = when {
                practice.canSkip -> " Có thể bỏ qua nét này."
                practice.failuresOnCurrent >= 3 -> " Tô theo nét đang chạy."
                practice.failuresOnCurrent >= 2 -> " Bắt đầu ở chấm số $number, theo mũi tên."
                else -> ""
            }
            why + help
        }
        practice.isHintShown -> "Nét $number: bắt đầu ở chấm số $number, theo mũi tên."
        practice.doneStrokes == 0 -> "Viết nét 1."
        practice.doneStrokes - 1 in practice.skippedStrokes -> "Đã điền nét ${number - 1}. Viết nét $number."
        else -> "Nét ${number - 1} đúng. Viết nét $number."
    }
}

/** [writeMessage] with its icon, or [done] once the character is finished. */
@Composable
internal fun Message(ui: WriteUi, done: String? = null) {
    val bad = ui.rejected != null && ui.demo == 0
    val color = if (bad) Palette.Wrong else Palette.Ink
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val icon = when {
            done != null -> AppIcon.CHECK
            bad -> AppIcon.WARN
            ui.demo != 0 -> AppIcon.REPLAY
            else -> AppIcon.PEN
        }
        Icon(icon, size = 22.dp, tint = color)
        Text(
            done ?: writeMessage(ui),
            style = Type.choice,
            color = color,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun Finished(ui: WriteUi, actions: WriteActions) {
    val practice = ui.practice
    val result = practice.result ?: return
    Text(
        japaneseInline("Viết xong chữ ${ui.char}"),
        style = Type.title,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
            contentDescription = "Viết xong chữ. Lần sai ${result.mistakes}, gợi ý đã dùng ${result.hintsUsed}"
        },
    )
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Cat(CatPose.HAPPY, Modifier.width(72.dp), hidden = true)
        Stat(result.mistakes, "Lần sai", Skill.KANJI, Modifier.weight(1f))
        Stat(result.hintsUsed, "Gợi ý đã dùng", Skill.WRITING, Modifier.weight(1f))
        if (result.skippedStrokes > 0) Stat(result.skippedStrokes, "Nét bỏ qua", Skill.LISTENING, Modifier.weight(1f))
    }
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tool("Xem thứ tự nét", Modifier.weight(1f), true, actions.onOrder)
        Tool("Viết lại chữ", Modifier.weight(1f), true, actions.onRestart)
    }
}

@Composable
private fun Stat(number: Int, label: String, skill: Skill, modifier: Modifier) {
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 92.dp)
            .clip(Shapes.small)
            .background(Palette.White)
            .border(5.dp, skill.edge, Shapes.small)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("$number", style = Type.headline)
        Text(label, style = Type.small, textAlign = TextAlign.Center)
    }
}

/** A compact secondary button: three fit side by side. */
@Composable
internal fun Tool(label: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxHeight()
            .heightIn(min = 56.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(Shapes.pill)
            .background(if (enabled) Palette.White else Palette.Disabled)
            .then(if (enabled) Modifier.border(2.dp, Palette.Ink, Shapes.pill) else Modifier)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        Alignment.Center,
    ) {
        Text(label, style = Type.buttonCompact.copy(fontSize = 15.sp), color = if (enabled) Palette.Ink else Palette.Ink2, textAlign = TextAlign.Center)
    }
}
