package app.learnnihongo.ui.profile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.data.Settings
import app.learnnihongo.data.backup.BackupSummary
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.SwitchRow
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

data class ProfileActions(
    val onTab: (Int) -> Unit = {},
    val onReview: () -> Unit = {},
    val onFirstLesson: () -> Unit = {},
    val onExam: (Long) -> Unit = {},
    val onAllHistory: () -> Unit = {},
    val onReminder: (Boolean) -> Unit = {},
    val onTime: () -> Unit = {},
    val onFurigana: (Boolean) -> Unit = {},
    val onSoundEffects: (Boolean) -> Unit = {},
    val onSpeed: (Speed) -> Unit = {},
    val onCards: (Int) -> Unit = {},
    val onSetup: () -> Unit = {},
    val onNotificationSettings: () -> Unit = {},
    val onSystemSettings: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onRestore: () -> Unit = {},
    val onConfirmRestore: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onConfirmUndo: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/** S12: progress (UC12), settings (UC14) and backup (UC13). */
@Composable
fun ProfileScreen(
    ui: ProfileUi,
    actions: ProfileActions,
    tabs: List<TabItem>,
    selectedTab: Int,
    scroll: ScrollState = rememberScrollState(),
) {
    Column(Modifier.fillMaxSize().background(Palette.GroundMe)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .verticalScroll(scroll)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Cá nhân", Modifier.weight(1f).semantics { heading() }, style = Type.display)
                Cat(CatPose.PEEK, Modifier.width(96.dp), hidden = true)
            }
            if (ui.progress.empty) Empty(actions) else Progress(ui.progress, actions)
            if (!ui.progress.empty || ui.progress.history.isNotEmpty()) History(ui, actions)
            SettingsPanel(ui, actions)
            Device(ui, actions)
            Backup(ui, actions)
        }
        TabBar(tabs, selectedTab, actions.onTab)
    }
    Dialogs(ui, actions)
}

private val largeText: Boolean
    @Composable get() = LocalDensity.current.fontScale > 1.3f

@Composable
private fun Heading(text: String) {
    Text(text, Modifier.padding(top = 10.dp).semantics { heading() }, style = Type.title.copy(fontSize = 21.sp))
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.White).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(2.dp).background(Palette.CorrectGround))

@Composable
private fun Empty(actions: ProfileActions) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.White).padding(horizontal = 18.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Cat(CatPose.SLEEP, Modifier.width(180.dp), hidden = true)
        Text("Chưa có tiến độ", style = Type.title, textAlign = TextAlign.Center)
        Text("Số liệu hiện sau khi bạn học phần đầu tiên.", textAlign = TextAlign.Center)
        AppButton("Vào bài 1", actions.onFirstLesson, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Progress(progress: ProgressUi, actions: ProfileActions) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KarutaCard(
            Skill.VOCAB,
            Modifier.weight(1.15f).fillMaxHeight(),
            size = CardSize.MEDIUM,
            showKana = false,
            onClick = actions.onReview.takeIf { progress.due > 0 },
            onClickLabel = "Ôn ngay",
            padding = PaddingValues(6.dp),
        ) {
            // The circle has a row of its own, so that the number can never touch it.
            KanaBadge(Skill.VOCAB, 34.dp, Modifier.align(Alignment.End))
            Text("${progress.due}", style = Type.display.copy(fontSize = 52.sp), softWrap = false)
            Text("thẻ đến hạn", style = Type.title.copy(fontSize = 17.sp), textAlign = TextAlign.Center)
            if (progress.due > 0) {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Ôn ngay", style = Type.smallStrong, color = Palette.DeepGreen)
                    Icon(AppIcon.NEXT, size = 16.dp, tint = Palette.DeepGreen, width = 3f)
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(progress.days, "ngày đã học", Palette.DeepGreen, Palette.White, Modifier.weight(1f))
            Tile(progress.cards, "thẻ trong bộ ôn", Palette.Warning, Palette.Ink, Modifier.weight(1f))
        }
    }
    Heading("Theo kỹ năng")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Bài đã hoàn thành: ${progress.lessonsCompleted}/${progress.lessons}", Modifier.weight(1f), style = Type.small)
        if (progress.lessons in 1..10) {
            PipRow(
                pips(progress.lessonsCompleted, progress.lessons),
                "Đã xong ${progress.lessonsCompleted} trên ${progress.lessons} bài",
            )
        }
    }
    Words(progress)
    val columns = if (largeText) 2 else 3
    progress.skills.chunked(columns).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { SkillTile(it, Modifier.weight(1f).fillMaxHeight()) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Tile(value: Int, label: String, ground: Color, ink: Color, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().clip(Shapes.medium).background(ground).padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.Center,
    ) {
        Text("$value", style = Type.headline, color = ink, softWrap = false)
        Text(label, style = Type.smallStrong, color = ink)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Words(progress: ProgressUi) {
    KarutaCard(Skill.VOCAB, Modifier.fillMaxWidth(), showKana = false, horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Từ vựng và kanji", Modifier.weight(1f), style = Type.title.copy(fontSize = 17.sp))
            KanaBadge(Skill.KANJI, 30.dp)
            KanaBadge(Skill.VOCAB, 30.dp)
        }
        Row(
            Modifier.padding(vertical = 8.dp).fillMaxWidth().height(14.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            listOf(
                progress.fresh to Palette.OutlineIdle,
                progress.learning to Skill.VOCAB.edge,
                progress.known to Palette.DeepGreen,
            ).forEach { (count, color) ->
                if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().clip(Shapes.small).background(color))
            }
            if (progress.cards == 0) Box(Modifier.weight(1f).fillMaxHeight().clip(Shapes.small).background(Palette.Disabled))
        }
        // Wraps as whole figures when large text leaves no room for the three side by side.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            Text("${progress.fresh} mới", style = Type.smallStrong)
            Text("${progress.learning} đang học", style = Type.smallStrong)
            Text("${progress.known} đã thuộc", style = Type.smallStrong)
        }
    }
}

@Composable
private fun SkillTile(stat: SkillStat, modifier: Modifier) {
    KarutaCard(
        stat.skill,
        modifier,
        showKana = false,
        verticalArrangement = Arrangement.Top,
        padding = PaddingValues(4.dp),
    ) {
        KanaBadge(stat.skill, 30.dp, Modifier.align(Alignment.End))
        Text(stat.value, style = Type.headline.copy(fontSize = 26.sp), color = stat.skill.text, softWrap = false)
        Text(stat.name, style = Type.buttonCompact.copy(fontSize = 15.sp), textAlign = TextAlign.Center)
        Text(stat.note, style = Type.caption, textAlign = TextAlign.Center)
    }
}

private const val HISTORY_SHOWN = 3

@Composable
private fun History(ui: ProfileUi, actions: ProfileActions) {
    val history = ui.progress.history
    Heading("Bài thi thử đã làm")
    Panel {
        if (history.isEmpty()) Text("Chưa làm bài thi nào.", Modifier.padding(vertical = 14.dp))
        val shown = if (ui.allHistory) history else history.take(HISTORY_SHOWN)
        shown.forEachIndexed { index, row ->
            if (index > 0) Divider()
            val entry = row.entry
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .then(
                        if (row.opens) {
                            Modifier.pressable(onClickLabel = "Xem kết quả") { actions.onExam(entry.id) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = 8.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = Type.buttonCompact)
                    Text(entry.date, style = Type.small, color = Palette.Ink2)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(entry.value, style = Type.title, softWrap = false)
                    Text(entry.note, style = Type.caption, color = Palette.Ink2)
                }
                if (row.opens) Icon(AppIcon.NEXT, size = 20.dp, width = 2.8f)
            }
        }
        if (!ui.allHistory && history.size > HISTORY_SHOWN) {
            AppButton(
                "Xem tất cả ${history.size} bài", actions.onAllHistory, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET,
            )
        }
    }
}

fun timeText(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable
private fun Note(text: String) = Text(text, style = Type.small, color = Palette.Ink2)

@Composable
private fun SettingsPanel(ui: ProfileUi, actions: ProfileActions) {
    val settings = ui.settings
    Heading("Cài đặt")
    Panel {
        SwitchRow("Nhắc học", settings.reminderOn, actions.onReminder)
        Note("Mỗi ngày một lần, khi còn thẻ đến hạn. Giờ nhắc có thể muộn hơn đôi chút.")
        AppButton(
            "Giờ nhắc: ${timeText(settings.reminderMinutes)}",
            actions.onTime,
            Modifier.padding(vertical = 8.dp),
            kind = ButtonKind.SECONDARY,
        )
        if (ui.reminderRefused || ui.reminderBlocked) {
            WarningNotice(
                if (ui.reminderBlocked) {
                    "Nhắc học chưa hoạt động vì ứng dụng không được phép gửi thông báo."
                } else {
                    "Chưa bật được nhắc học vì bạn chưa cho phép thông báo."
                },
                Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                actionLabel = "Cài đặt thông báo",
                onAction = actions.onNotificationSettings,
            )
        }
        Divider()
        SwitchRow("Âm thanh hiệu ứng", settings.soundEffects, actions.onSoundEffects)
        Note("Tiếng báo đúng, sai, chuyển câu và hoàn thành.")
        Spacer(Modifier.height(8.dp))
        Divider()
        SwitchRow("Luôn hiện furigana", settings.alwaysShowFurigana, actions.onFurigana)
        Note("Tắt: chạm vào chữ Hán để xem.")
        Spacer(Modifier.height(8.dp))
        Divider()
        Text("Tốc độ đọc", Modifier.padding(vertical = 8.dp))
        SegmentedControl(
            listOf("Bình thường", "Nghe chậm"),
            if (settings.speechSpeed == Speed.SLOW) 1 else 0,
            { actions.onSpeed(if (it == 0) Speed.NORMAL else Speed.SLOW) },
            Modifier.border(2.dp, Palette.OutlineIdle, Shapes.pill),
        )
        Spacer(Modifier.height(8.dp))
        Divider()
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Số thẻ mỗi phiên", Modifier.weight(1f))
            RoundIconButton(
                AppIcon.MINUS, "Bớt 10 thẻ", { actions.onCards(-1) },
                ground = Palette.CorrectGround, raised = false, enabled = settings.cardsPerSession > Settings.CARDS.first,
            )
            Text(
                "${settings.cardsPerSession}",
                Modifier.width(if (largeText) 68.dp else 52.dp),
                style = Type.title,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
            RoundIconButton(
                AppIcon.PLUS, "Thêm 10 thẻ", { actions.onCards(1) },
                ground = Palette.CorrectGround, raised = false, enabled = settings.cardsPerSession < Settings.CARDS.last,
            )
        }
    }
}

private enum class Mark { OK, MISSING, WAIT }

@Composable
private fun Status(name: String, mark: Mark, text: String) {
    val color = when (mark) {
        Mark.OK -> Palette.DeepGreen
        Mark.MISSING -> Palette.Wrong
        Mark.WAIT -> Palette.Ink2
    }
    val icon = when (mark) {
        Mark.OK -> AppIcon.CHECK
        Mark.MISSING -> AppIcon.CROSS
        Mark.WAIT -> AppIcon.DOT
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}) {
        Text(name, style = Type.small)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, size = 18.dp, tint = color, width = 3f)
            Text(text, style = Type.smallStrong, color = color)
        }
    }
}

@Composable
private fun Device(ui: ProfileUi, actions: ProfileActions) {
    val voiceMissing = ui.voice == VoiceState.NO_VOICE || ui.voice == VoiceState.FAILED
    val packMissing = ui.recognition == RecognizerStatus.PACK_MISSING
    Heading("Giọng nói và quyền")
    if (voiceMissing) {
        WarningNotice(
            "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.",
            actionLabel = "Cài giọng đọc", onAction = actions.onSetup,
        )
    }
    if (packMissing) {
        WarningNotice(
            "Chưa có gói nhận dạng tiếng Nhật. Vẫn ghi âm và nghe lại được.",
            actionLabel = "Cài gói nhận dạng", onAction = actions.onSetup,
        )
    }
    Panel {
        when (ui.voice) {
            VoiceState.READY -> Status("Giọng đọc tiếng Nhật", Mark.OK, "Đã có")
            VoiceState.CHECKING -> Status("Giọng đọc tiếng Nhật", Mark.WAIT, "Đang kiểm tra")
            VoiceState.NO_VOICE -> Status("Giọng đọc tiếng Nhật", Mark.MISSING, "Chưa có")
            VoiceState.FAILED -> Status("Giọng đọc tiếng Nhật", Mark.MISSING, "Không hoạt động")
        }
        when (ui.recognition) {
            RecognizerStatus.READY -> Status("Nhận dạng giọng nói", Mark.OK, "Đã có")
            RecognizerStatus.CHECKING -> Status("Nhận dạng giọng nói", Mark.WAIT, "Đang kiểm tra")
            RecognizerStatus.DOWNLOADING -> Status("Nhận dạng giọng nói", Mark.WAIT, "Đang tải")
            RecognizerStatus.PACK_MISSING -> Status("Nhận dạng giọng nói", Mark.MISSING, "Chưa có")
            RecognizerStatus.UNSUPPORTED -> Status("Nhận dạng giọng nói", Mark.MISSING, "Máy không hỗ trợ")
        }
        Permission("Quyền micro", ui.phone.microphone)
        Permission("Quyền thông báo", ui.phone.notifications)
        AppButton("Mở cài đặt Android", actions.onSystemSettings, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@Composable
private fun Permission(name: String, granted: Boolean) {
    // Neither is needed until the learner uses what asks for it, so "not allowed" is no error.
    if (granted) Status(name, Mark.OK, "Đã cho phép") else Status(name, Mark.WAIT, "Chưa cho phép")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Backup(ui: ProfileUi, actions: ProfileActions) {
    val shown = remember { BringIntoViewRequester() }
    LaunchedEffect(ui.notice) { if (ui.notice != null) shown.bringIntoView() }
    Heading("Sao lưu")
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.DeepGreen).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            ui.lastBackup?.let { "Sao lưu gần nhất: $it" } ?: "Chưa có bản sao lưu",
            style = Type.title,
            color = Palette.White,
        )
        if (ui.backupOld) WarningNotice("Bản sao lưu đã quá 30 ngày. Hãy xuất bản mới.")
        Column(Modifier.bringIntoViewRequester(shown), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ui.notice?.let { Message(it) }
            ui.undoDate?.let {
                AppButton(
                    "Hoàn tác khôi phục", actions.onUndo, Modifier.fillMaxWidth(),
                    kind = ButtonKind.SECONDARY, enabled = !ui.busy, icon = AppIcon.UNDO,
                )
            }
        }
        Text("Khôi phục sẽ thay toàn bộ tiến độ hiện tại.", color = Palette.White)
        Text("Bài tự nạp trên máy không nằm trong bản sao lưu.", style = Type.small, color = Palette.White)
        AppButton(
            "Xuất bản sao lưu", actions.onExport, Modifier.fillMaxWidth(), enabled = !ui.busy && !ui.progress.empty,
        )
        AppButton(
            "Khôi phục", actions.onRestore, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, enabled = !ui.busy,
        )
        if (ui.progress.empty) Text("Chưa có tiến độ để xuất.", style = Type.small, color = Palette.White)
    }
}

@Composable
internal fun Message(notice: Notice) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.small)
            .background(if (notice.good) Palette.White else Palette.WrongGround)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val color = if (notice.good) Palette.DeepGreen else Palette.Wrong
        Icon(if (notice.good) AppIcon.CHECK else AppIcon.WARN, size = 20.dp, tint = color, width = 3f)
        Text(notice.text, Modifier.weight(1f), style = Type.bodyStrong, color = color)
    }
}

@Composable
private fun Dialogs(ui: ProfileUi, actions: ProfileActions) {
    when (val dialog = ui.dialog) {
        null -> Unit
        is ProfileDialog.Restore -> RestoreDialog(dialog, actions.onConfirmRestore, actions.onDismiss)
        is ProfileDialog.Undo -> {
            val cancel = DialogAction("Hủy", actions.onDismiss)
            AppDialog(
                title = "Hoàn tác khôi phục?",
                text = "Tiến độ trở về như trước lần khôi phục ngày ${dialog.date}. Phần học sau đó sẽ mất.",
                onDismiss = actions.onDismiss,
                primary = DialogAction("Hoàn tác khôi phục", actions.onConfirmUndo),
                others = listOf(cancel),
                safe = cancel,
            )
        }
    }
}

/** UC13 step 7: asks before anything is replaced. Also shown from S01. */
@Composable
internal fun RestoreDialog(dialog: ProfileDialog.Restore, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val cancel = DialogAction("Hủy", onDismiss)
    AppDialog(
        title = "Thay tiến độ hiện tại?",
        text = "Khôi phục sẽ thay toàn bộ tiến độ hiện tại." +
            if (dialog.dropsExam) " Bài thi đang làm dở sẽ bị bỏ." else "",
        onDismiss = onDismiss,
        primary = DialogAction("Khôi phục", onConfirm),
        others = listOf(cancel),
        safe = cancel,
    ) { Comparison(dialog.date, dialog.backup, dialog.current) }
}

@Composable
private fun Comparison(date: String, backup: BackupSummary, current: BackupSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Bản sao lưu ngày $date", style = Type.smallStrong)
        Figures("", "Sao lưu", "Hiện tại", Type.smallStrong)
        listOf(
            Triple("Ngày đã học", backup.daysStudied, current.daysStudied),
            Triple("Bài hoàn thành", backup.lessonsCompleted, current.lessonsCompleted),
            Triple("Thẻ trong bộ ôn", backup.cards, current.cards),
            Triple("Lần thi thử", backup.attempts, current.attempts),
        ).forEach { (name, a, b) -> Figures(name, "$a", "$b", Type.bodyStrong) }
    }
}

@Composable
private fun Figures(name: String, backup: String, current: String, style: androidx.compose.ui.text.TextStyle) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, Modifier.weight(1.3f), style = Type.small)
        Text(backup, Modifier.weight(1f), style = style, textAlign = TextAlign.End)
        Text(current, Modifier.weight(1f), style = style, textAlign = TextAlign.End)
    }
}
