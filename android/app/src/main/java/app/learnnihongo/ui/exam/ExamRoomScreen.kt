package app.learnnihongo.ui.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.exam.ExamLevel
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.SwitchRow
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

class RoomActions(
    val onTab: (Int) -> Unit = {},
    val onLevel: (ExamLevel) -> Unit = {},
    val onSelect: (String) -> Unit = {},
    val onTimed: (Boolean) -> Unit = {},
    val onStart: (String, SectionKind?, RoomDialog?) -> Unit = { _, _, _ -> },
    val onContinue: () -> Unit = {},
    val onAbandon: () -> Unit = {},
    val onHistory: (Long) -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
)

/** S16: choose a level, the full exam or one section; the open exam and the history. */
@Composable
fun ExamRoomScreen(ui: RoomUi, actions: RoomActions) {
    Column(Modifier.fillMaxSize().background(Indigo)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(
                    "Phòng thi",
                    Modifier.weight(1f).padding(bottom = 4.dp).semantics { heading() },
                    style = Type.display,
                    color = Palette.White,
                )
                Cat(CatPose.HEADBAND, Modifier.width(92.dp), hidden = true)
            }
            SegmentedControl(
                ExamLevel.entries.map { it.name },
                ui.level.ordinal,
                { actions.onLevel(ExamLevel.entries[it]) },
            )
            if (ui.level == ExamLevel.N4) ExamNotice("Bài học hiện chỉ đến N5. Đề N4 có nội dung chưa học.")
            if (ui.voice.missing) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamNotice("Chưa có giọng đọc tiếng Nhật. Bài thi toàn bộ sẽ bỏ phần Nghe, không ước tính đạt hay không.")
                    AppButton("Mở cài đặt", actions.onInstallVoice, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                }
            }
            ui.resume?.let { Resume(it, actions) }
            ui.sets.forEach { set -> SetCard(ui, set, actions) }
            ui.selected?.let { Sections(ui, it, actions) }
            History(ui, actions)
            Text("Câu hỏi tự soạn theo kiểu JLPT. Kết quả là ước tính.", style = Type.small, color = OnIndigoSoft)
        }
        TabBar(MainTabs, 2, actions.onTab)
    }
    when (val dialog = ui.dialog) {
        null -> Unit
        is RoomDialog.NoVoice -> AppDialog(
            title = "Chưa có giọng đọc",
            text = "Bài thi sẽ bỏ phần Nghe và không ước tính đạt hay không.",
            onDismiss = actions.onDismiss,
            primary = DialogAction("Thi không có phần Nghe") { actions.onStart(dialog.examId, null, dialog) },
            others = listOf(
                DialogAction("Mở cài đặt") {
                    actions.onDismiss()
                    actions.onInstallVoice()
                },
                DialogAction("Để sau", actions.onDismiss),
            ),
        )
        is RoomDialog.Replace -> {
            val keep = DialogAction("Làm tiếp bài đang dở") {
                actions.onDismiss()
                actions.onContinue()
            }
            AppDialog(
                title = "Còn bài thi đang dở",
                text = "Bắt đầu bài mới sẽ bỏ bài đang dở, không lưu kết quả.",
                onDismiss = actions.onDismiss,
                primary = keep,
                others = listOf(DialogAction("Bỏ và bắt đầu bài mới") { actions.onStart(dialog.examId, dialog.single, dialog) }),
            )
        }
    }
}

@Composable
private fun Resume(resume: ResumeUi, actions: RoomActions) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Bài đang làm", style = Type.title, modifier = Modifier.semantics { heading() })
        Text("${resume.title}. ${resume.detail}")
        AppButton("Làm tiếp", actions.onContinue, Modifier.fillMaxWidth())
        AppButton("Bỏ bài thi", actions.onAbandon, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetCard(ui: RoomUi, set: SetUi, actions: RoomActions) {
    val selected = set.examId == ui.selected?.examId
    val voice = !ui.voice.missing
    val minutes = if (voice) set.minutes else set.minutes.take(2)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.hero)
            .background(Palette.White)
            .border(8.dp, Palette.Warning, Shapes.hero)
            .then(if (selected) Modifier else Modifier.pressable(radius = 22.dp) { actions.onSelect(set.examId) })
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(set.title, style = Type.headline, modifier = Modifier.semantics { heading() })
            if (selected) {
                Row(
                    Modifier.clip(Shapes.pill).background(Palette.Ink).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcon.CHECK, size = 16.dp, tint = Palette.White, width = 3.2f)
                    Text("Đang chọn", style = Type.smallStrong, color = Palette.White)
                }
            }
        }
        Text(
            "${ui.level.name}, ${if (voice) "ba" else "hai"} phần liên tiếp. " +
                (if (set.taken) "Đã làm, lần này tính là làm lại." else "Chưa làm."),
            style = Type.small,
        )
        set.last?.let { Text(it, style = Type.small, color = Palette.Ink2) }
        if (selected) {
            Row(Modifier.fillMaxWidth().height(14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                minutes.forEachIndexed { i, m ->
                    Box(Modifier.weight(m.toFloat()).fillMaxHeight().clip(Shapes.pill).background(SectionKind.entries[i].skill.edge))
                }
            }
            Text("Tổng cộng ${minutes.sum()} phút, luôn tính giờ", style = Type.small)
            AppButton("Thi toàn bài ${ui.level.name}", { actions.onStart(set.examId, null, null) }, Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sections(ui: RoomUi, set: SetUi, actions: RoomActions) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Thi từng phần",
            Modifier.semantics { heading() },
            style = Type.title.copy(fontSize = Type.title.fontSize * 1.1f),
            color = Palette.White,
        )
        Box(Modifier.clip(Shapes.pill).background(Palette.White).padding(horizontal = 16.dp)) {
            SwitchRow("Tính giờ", ui.timed, actions.onTimed, Modifier.width(if (largeText()) 200.dp else 140.dp))
        }
    }
    if (largeText()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionKind.entries.forEach { Part(ui, set, it, actions, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionKind.entries.forEach { Part(ui, set, it, actions, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun Part(ui: RoomUi, set: SetUi, kind: SectionKind, actions: RoomActions, modifier: Modifier) {
    val locked = kind == SectionKind.LISTENING && ui.voice.missing
    KarutaCard(
        kind.skill,
        modifier.heightIn(min = if (largeText()) 0.dp else 150.dp),
        size = CardSize.SMALL,
        onClick = if (locked) null else ({ actions.onStart(set.examId, kind, null) }),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Column(Modifier.padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(kind.label, style = Type.buttonCompact, textAlign = TextAlign.Center)
            when {
                locked -> Text("Đang khóa", style = Type.title, color = Palette.Ink2, textAlign = TextAlign.Center)
                ui.timed -> {
                    Text("${set.minutes[kind.ordinal]}", style = Type.headline, color = kind.skill.text)
                    Text("phút", style = Type.caption)
                }
                else -> Text("Không tính giờ", style = Type.title, color = kind.skill.text, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun History(ui: RoomUi, actions: RoomActions) {
    Text(
        "Bài thi thử đã làm",
        Modifier.semantics { heading() },
        style = Type.title.copy(fontSize = Type.title.fontSize * 1.1f),
        color = Palette.White,
    )
    if (ui.history.isEmpty()) {
        Text(
            "Chưa có bài thi thử ${ui.level.name} nào.",
            Modifier
                .fillMaxWidth()
                .border(3.dp, OnIndigoSoft, Shapes.medium)
                .padding(horizontal = 16.dp, vertical = 22.dp),
            color = Palette.White,
            textAlign = TextAlign.Center,
        )
        return
    }
    Column(Modifier.fillMaxWidth().clip(Shapes.medium).background(Palette.White).padding(horizontal = 14.dp, vertical = 2.dp)) {
        ui.history.forEachIndexed { i, entry ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(2.dp).background(Palette.ExamPanel))
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable(pressedScale = 0.98f, radius = 8.dp) { actions.onHistory(entry.id) }
                    .heightIn(min = 64.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = Type.buttonCompact)
                    Text(entry.date, style = Type.small, color = Palette.Ink2)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(entry.value, style = Type.buttonCompact)
                    Text(entry.note, style = Type.small, color = Palette.Ink2)
                }
                Icon(AppIcon.NEXT, size = 20.dp, width = 2.6f)
            }
        }
    }
}
