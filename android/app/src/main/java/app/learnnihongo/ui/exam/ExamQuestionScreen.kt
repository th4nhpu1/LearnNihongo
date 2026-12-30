package app.learnnihongo.ui.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

class SessionActions(
    val onClose: () -> Unit = {},
    val onBegin: () -> Unit = {},
    val onChoose: (Int) -> Unit = {},
    val onFlag: () -> Unit = {},
    val onShow: (Int) -> Unit = {},
    val onPlay: () -> Unit = {},
    val onAsk: (SessionDialog) -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onAbandon: () -> Unit = {},
    val onLater: () -> Unit = {},
    val onLeaveOut: () -> Unit = {},
    val onRetryVoice: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
)

/** S17 and the break between sections. No cat, no motion, no reading help. */
@Composable
fun ExamSessionScreen(ui: SessionUi, actions: SessionActions) {
    val question = ui.question
    if (question != null) QuestionScreen(question, actions) else ui.pause?.let { BreakScreen(it, actions) }
    SessionDialogs(ui, actions)
}

@Composable
private fun SessionDialogs(ui: SessionUi, actions: SessionActions) {
    val question = ui.question
    when (ui.dialog) {
        null -> Unit
        SessionDialog.SUBMIT -> {
            val blank = question?.blank ?: 0
            val back = DialogAction("Làm tiếp", actions.onDismiss)
            AppDialog(
                title = "Nộp phần thi?",
                text = if (blank > 0) {
                    "Còn $blank câu trống, tính là sai. Nộp rồi không mở lại được."
                } else {
                    "Không còn câu trống. Nộp rồi không mở lại được."
                },
                onDismiss = actions.onDismiss,
                primary = DialogAction("Nộp phần thi", actions.onSubmit),
                others = listOf(back),
                safe = back,
            )
        }
        SessionDialog.LEAVE -> {
            val untimed = question != null && question.clock == null
            AppDialog(
                title = "Rời bài thi?",
                text = if (untimed) {
                    "Bài làm được giữ để làm tiếp. Bỏ bài thi thì không lưu kết quả."
                } else {
                    "Đồng hồ vẫn chạy khi bạn rời đi. Bỏ bài thi thì không lưu kết quả."
                },
                onDismiss = actions.onDismiss,
                primary = DialogAction("Làm tiếp", actions.onDismiss),
                others = listOfNotNull(
                    DialogAction("Để làm sau", actions.onLater).takeIf { untimed },
                    DialogAction("Nộp phần thi", actions.onSubmit),
                    DialogAction("Bỏ bài thi", actions.onAbandon),
                ),
            )
        }
        SessionDialog.TIME_UP -> AppDialog(
            title = "Hết giờ",
            text = "Phần thi đã được nộp. Câu trống tính là sai.",
            onDismiss = actions.onDismiss,
            primary = DialogAction(if (ui.over) "Xem kết quả" else "Tiếp tục", actions.onDismiss),
        )
        SessionDialog.ABANDON -> {
            val back = DialogAction("Làm tiếp", actions.onDismiss)
            AppDialog(
                title = "Bỏ bài thi?",
                text = "Không lưu kết quả.",
                onDismiss = actions.onDismiss,
                primary = DialogAction("Bỏ bài thi", actions.onAbandon),
                others = listOf(back),
                safe = back,
            )
        }
    }
}

@Composable
private fun BreakScreen(ui: BreakUi, actions: SessionActions) {
    Column(Modifier.fillMaxSize().background(Palette.White)) {
        TopBar(actions.onClose)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (ui.number > 1) "Nghỉ giữa giờ" else "Chuẩn bị phần thi",
                Modifier.semantics { heading() },
                style = Type.headline,
                color = Indigo,
            )
            Text("${ui.level.name}, phần thi ${ui.number}/${ui.count}: ${ui.section.label}")
            Text(
                if (ui.timed) "Thời gian ${ui.minutes} phút. Đồng hồ chạy khi bạn bắt đầu." else "Không tính giờ.",
            )
            if (ui.section == SectionKind.LISTENING) Text("Mỗi câu chỉ nghe một lần.")
            if (ui.volumeZero) ExamNotice("Âm lượng đang tắt. Tăng âm lượng rồi bắt đầu.")
            if (ui.voiceLost) VoiceLost(actions)
        }
        FooterBar(Palette.White) {
            IndigoButton(
                "Bắt đầu phần thi",
                actions.onBegin,
                Modifier.fillMaxWidth(),
                enabled = !ui.volumeZero && !ui.voiceLost,
            )
            AppButton(
                "Bỏ bài thi",
                { actions.onAsk(SessionDialog.ABANDON) },
                Modifier.fillMaxWidth(),
                kind = ButtonKind.QUIET,
            )
        }
    }
}

@Composable
private fun VoiceLost(actions: SessionActions) {
    ExamNotice("Giọng đọc tiếng Nhật không dùng được. Thử lại, hoặc bỏ phần Nghe: kết quả sẽ chưa đầy đủ.")
    IndigoButton("Thử lại", actions.onRetryVoice, Modifier.fillMaxWidth())
    IndigoButton("Mở cài đặt", actions.onInstallVoice, Modifier.fillMaxWidth(), filled = false)
    IndigoButton("Bỏ phần Nghe", actions.onLeaveOut, Modifier.fillMaxWidth(), filled = false)
}

@Composable
private fun QuestionScreen(ui: QuestionUi, actions: SessionActions) {
    Column(Modifier.fillMaxSize().background(Palette.White)) {
        ExamBar(ui, actions)
        // Another question starts at its top.
        key(ui.questionId) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Question(ui, actions)
                }
                Overview(ui, actions)
            }
        }
        FooterBar(Palette.White) {
            val last = ui.number == ui.total
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IndigoButton(
                    "Câu trước",
                    { actions.onShow(ui.number - 1) },
                    Modifier.weight(1f),
                    filled = false,
                    enabled = ui.number > 1,
                )
                if (last) {
                    IndigoButton("Nộp phần thi", { actions.onAsk(SessionDialog.SUBMIT) }, Modifier.weight(1f))
                } else {
                    IndigoButton("Câu sau", { actions.onShow(ui.number + 1) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExamBar(ui: QuestionUi, actions: SessionActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Indigo)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcon.CLOSE, "Rời bài thi", { actions.onAsk(SessionDialog.LEAVE) }, raised = false)
        Column(Modifier.weight(1f)) {
            Text(ui.level.name, style = Type.buttonCompact, color = Palette.White)
            Text(ui.section.label, style = Type.small, color = Palette.White)
        }
        Column(
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = ui.clock?.let { "Còn lại $it" } ?: "Không tính giờ"
            },
            horizontalAlignment = Alignment.End,
        ) {
            if (ui.clock == null) {
                Text("Không tính giờ", style = Type.smallStrong, color = Palette.White)
            } else {
                Text(ui.clock, style = Type.headline.copy(fontSize = Type.headline.fontSize * 0.93f), color = Palette.White)
                Text("còn lại", style = Type.caption, color = Palette.White)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Question(ui: QuestionUi, actions: SessionActions) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Câu ${ui.number}/${ui.total}",
            Modifier.semantics { heading() },
            style = Type.headline.copy(fontSize = Type.headline.fontSize * 0.8f),
            color = Indigo,
        )
        val on = ui.flagged
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clip(Shapes.pill)
                .background(if (on) Indigo else Palette.White)
                .border(3.dp, Indigo, Shapes.pill)
                .toggleable(value = on, role = Role.Switch) { actions.onFlag() }
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(AppIcon.FLAG, size = 20.dp, tint = if (on) Palette.White else Indigo, width = 2.4f)
            Text(if (on) "Đã đánh dấu" else "Đánh dấu", style = Type.buttonCompact, color = if (on) Palette.White else Indigo)
        }
    }
    if (ui.instructionJa.isNotEmpty()) Text(japaneseInline(ui.instructionJa), style = Type.smallStrong)
    Text(japaneseInline(ui.instruction), style = Type.small)
    if (ui.passage.isNotEmpty()) Passage(ui.passage)
    ui.audio?.let { Audio(it, ui.voiceLost, actions) }
    if (ui.prompt.isNotEmpty()) {
        Text(
            keepBlanks(ui.prompt),
            style = Type.japaneseSentence.copy(lineHeight = Type.japaneseSentence.lineHeight * 1.2f),
            color = Palette.Ink,
        )
    }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ui.options.forEachIndexed { i, option ->
            Option(option.ifEmpty { "${i + 1}" }, ui.chosen == i) { actions.onChoose(i) }
        }
    }
}

@Composable
private fun Option(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(Shapes.small)
            .background(if (selected) Color(0xFFE8E9FA) else Palette.White)
            .border(3.dp, if (selected) Indigo else Palette.OutlineIdle, Shapes.small)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selected) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Indigo), Alignment.Center) {
                Icon(AppIcon.DOT, size = 18.dp, tint = Palette.White, width = 3.2f)
            }
        } else {
            Box(Modifier.size(28.dp).border(3.dp, Palette.OutlineStrong, CircleShape))
        }
        Text(
            text,
            Modifier.weight(1f),
            style = Type.japaneseSentence.copy(fontSize = Type.title.fontSize),
            color = Palette.Ink,
        )
    }
}

/** One listening item: it can be heard once. */
@Composable
private fun Audio(audio: AudioUi, voiceLost: Boolean, actions: SessionActions) {
    if (voiceLost) {
        VoiceLost(actions)
        return
    }
    val canPlay = (audio.phase == AudioPhase.READY || audio.phase == AudioPhase.AGAIN) && !audio.busy && !audio.volumeZero
    if (audio.volumeZero) ExamNotice("Âm lượng đang tắt. Tăng âm lượng để nghe.")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        IndigoButton(
            when (audio.phase) {
                AudioPhase.READY -> "Nghe"
                AudioPhase.PLAYING -> "Đang phát"
                AudioPhase.AGAIN -> "Nghe lại"
                AudioPhase.HEARD -> "Đã nghe"
            },
            actions.onPlay,
            Modifier.fillMaxWidth(),
            enabled = canPlay,
            icon = AppIcon.SOUND,
        )
        Text(
            when {
                audio.failed -> "Chưa phát được. Bấm Nghe để thử lại."
                audio.phase == AudioPhase.PLAYING -> "Chỉ nghe một lần."
                audio.busy -> "Đang phát câu khác."
                audio.phase == AudioPhase.READY -> "Chỉ nghe một lần."
                audio.phase == AudioPhase.AGAIN -> "Bị ngắt. Được nghe lại một lần từ đầu."
                else -> "Vẫn đổi được đáp án."
            },
            Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            style = Type.small,
            color = Palette.Ink2,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(ui: QuestionUi, actions: SessionActions) {
    Column(
        Modifier.fillMaxWidth().background(Palette.ExamPanel).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Danh sách câu", Modifier.semantics { heading() }, style = Type.title, color = Indigo)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Legend(AppIcon.CHECK, "Đã trả lời ${ui.answered}")
            Legend(AppIcon.FLAG, "Đánh dấu ${ui.cells.count { it.flagged }}")
            Legend(AppIcon.MINUS, "Bỏ trống ${ui.blank}")
        }
        ui.cells.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { Cell(it, Modifier.weight(1f)) { actions.onShow(it.number) } }
                repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        IndigoButton("Nộp phần thi", { actions.onAsk(SessionDialog.SUBMIT) }, Modifier.fillMaxWidth(), filled = false)
    }
}

private const val COLUMNS = 5

@Composable
private fun Legend(icon: AppIcon, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, size = 16.dp, tint = Palette.Ink, width = 3f)
        Text(text, style = Type.smallStrong, color = Palette.Ink)
    }
}

@Composable
private fun Cell(cell: CellUi, modifier: Modifier, onClick: () -> Unit) {
    val content = if (cell.answered) Palette.White else Palette.Ink
    val label = "Câu ${cell.number}" + (if (cell.answered) ", đã trả lời" else ", bỏ trống") +
        (if (cell.flagged) ", đánh dấu" else "") + (if (cell.current) ", đang làm" else "")
    Box(
        modifier
            // The ring of the current question sits around the cell, not on its fill.
            .border(3.dp, if (cell.current) Palette.Ink else Color.Transparent, Shapes.small)
            .padding(4.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(Shapes.small)
                .background(if (cell.answered) Indigo else Palette.White)
                .border(2.dp, Indigo, Shapes.small)
                .pressable(pressedScale = 1f, radius = 14.dp, onClick = onClick)
                .semantics { contentDescription = label },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("${cell.number}", style = Type.buttonCompact, color = content)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(if (cell.answered) AppIcon.CHECK else AppIcon.MINUS, size = 14.dp, tint = content, width = 3.2f)
                if (cell.flagged) Icon(AppIcon.FLAG, size = 14.dp, tint = content, width = 2.8f)
            }
        }
    }
}
