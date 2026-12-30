package app.learnnihongo.ui.lessonimport

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.lessonpack.Issue
import app.learnnihongo.data.lessonpack.AddedLesson
import app.learnnihongo.data.lessonpack.LessonPreview
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

data class ImportActions(
    val onClose: () -> Unit = {},
    val onText: (String) -> Unit = {},
    val onPickFile: () -> Unit = {},
    val onPreview: () -> Unit = {},
    val onCorrect: () -> Unit = {},
    val onInstall: () -> Unit = {},
    val onRemove: (AddedLesson) -> Unit = {},
    val onConfirmRemove: () -> Unit = {},
    val onKeep: () -> Unit = {},
    val onCopyPrompt: () -> Unit = {},
)

@Composable
fun ImportScreen(ui: ImportUi, actions: ImportActions) {
    val preview = ui.preview
    // A new step starts at its top.
    val scroll = key(preview != null, ui.installed) { rememberScrollState() }
    LaunchedEffect(ui.problems) { if (ui.problems.isNotEmpty()) scroll.scrollTo(0) }
    Box(Modifier.imePadding()) {
        StudyScaffold(
            ground = Palette.GroundPath,
            scroll = scroll,
            top = { TopBar(actions.onClose, leaveIcon = AppIcon.BACK, leaveLabel = "Quay lại lộ trình") },
            footer = { Footer(ui, actions) },
        ) {
            Text("Nạp bài mới", style = Type.headline, modifier = Modifier.semantics { heading() })
            if (ui.problems.isNotEmpty()) {
                WarningNotice(ui.problems.joinToString("\n"), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (preview != null) Preview(preview) else Source(ui, actions)
        }
    }
    ui.removing?.let { lesson ->
        val keep = DialogAction("Giữ lại", actions.onKeep)
        AppDialog(
            "Xoá bài ${lesson.number}?",
            "Tiến độ đã lưu vẫn còn và hiện lại khi nạp bài này lần nữa.",
            onDismiss = actions.onKeep,
            primary = DialogAction("Xoá bài", actions.onConfirmRemove),
            others = listOf(keep),
            safe = keep,
        )
    }
}

@Composable
private fun ColumnScope.Footer(ui: ImportUi, actions: ImportActions) {
    val preview = ui.preview
    val wide = Modifier.fillMaxWidth()
    when {
        preview != null -> {
            if (preview.canInstall) {
                AppButton(if (preview.replaces) "Thay bài ${preview.number}" else "Nạp bài", actions.onInstall, wide, enabled = !ui.busy)
            }
            AppButton("Sửa nội dung", actions.onCorrect, wide, kind = ButtonKind.SECONDARY)
        }
        ui.installed != null && ui.text.isEmpty() -> AppButton("Về lộ trình", actions.onClose, wide)
        else -> AppButton(
            if (ui.busy) "Đang xử lý" else "Xem trước",
            actions.onPreview,
            wide,
            enabled = !ui.busy && ui.text.isNotBlank(),
        )
    }
}

@Composable
private fun Source(ui: ImportUi, actions: ImportActions) {
    ui.installed?.let { number ->
        Panel(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Text("Đã nạp bài $number.", style = Type.title)
            Text("Bài đã có trên lộ trình.")
        }
    }
    Panel {
        Text("Chọn tệp .txt hoặc dán nội dung một bài.")
        AppButton("Chọn tệp", actions.onPickFile, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, enabled = !ui.busy)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(Shapes.row)
                .border(2.dp, Palette.OutlineStrong, Shapes.row)
                .padding(12.dp),
        ) {
            BasicTextField(
                ui.text,
                actions.onText,
                Modifier.fillMaxWidth().heightIn(min = 144.dp, max = 240.dp).semantics { contentDescription = "Nội dung bài" },
                textStyle = Type.body.copy(color = Palette.Ink),
            )
            if (ui.text.isEmpty()) Text("Dán nội dung bài vào đây", color = Palette.Ink2)
        }
    }
    Panel {
        Text("Soạn bài tiếp theo", style = Type.title, modifier = Modifier.semantics { heading() })
        Text("Sao chép yêu cầu, dán cho một trợ lý AI, rồi dán bài nhận được vào ô trên.")
        AppButton("Sao chép yêu cầu soạn bài", actions.onCopyPrompt, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, enabled = !ui.busy)
        if (ui.copied) Text("Đã sao chép.", style = Type.smallStrong, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    if (ui.added.isNotEmpty()) {
        Text("Bài đã nạp", style = Type.title, modifier = Modifier.semantics { heading() })
        ui.added.forEach { lesson ->
            Panel {
                Text(
                    japaneseInline(if (lesson.title.isEmpty()) "Bài ${lesson.number}" else "Bài ${lesson.number}: ${lesson.title}"),
                    style = Type.bodyStrong,
                )
                if (lesson.broken) {
                    Text("Bài này không nạp được nên không hiện trên lộ trình.", color = Palette.Wrong)
                    lesson.problems.forEach { Text(japaneseInline(it), style = Type.small) }
                }
                if (ui.canRemove(lesson)) {
                    AppButton("Xoá bài ${lesson.number}", { actions.onRemove(lesson) }, kind = ButtonKind.SECONDARY, enabled = !ui.busy)
                }
            }
        }
    }
}

@Composable
private fun Preview(preview: LessonPreview) {
    if (preview.number > 0 || preview.title.isNotEmpty()) {
        Panel {
            Text(
                japaneseInline(if (preview.title.isEmpty()) "Bài ${preview.number}" else "Bài ${preview.number}: ${preview.title}"),
                style = Type.title,
                modifier = Modifier.semantics { heading() },
            )
            if (preview.canInstall) {
                Count("Từ", preview.words, if (preview.newWords < preview.words) "${preview.newWords} từ mới" else null)
                Count("Chữ Hán", preview.kanji)
                Count("Ngữ pháp", preview.grammar)
                Count("Bài tập", preview.exercises)
                Count("Câu trong bài đọc", preview.readingSentences)
                Count("Câu trong bài nghe", preview.dialogueLines)
                Count("Câu luyện nói", preview.phrases)
            }
        }
    }
    if (preview.replaces && preview.canInstall) {
        WarningNotice("Đã nạp bài ${preview.number} trước đó. Nạp lại sẽ thay bài đó, tiến độ được giữ.")
    }
    Issues("Lỗi cần sửa (${preview.errors.size})", preview.errors)
    Issues("Lưu ý (${preview.warnings.size})", preview.warnings)
}

@Composable
private fun Count(label: String, count: Int, note: String? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Text(if (note == null) "$count" else "$count ($note)", style = Type.bodyStrong)
    }
}

@Composable
private fun Issues(title: String, issues: List<Issue>) {
    if (issues.isEmpty()) return
    Text(title, style = Type.title, modifier = Modifier.semantics { heading() })
    issues.forEach { issue ->
        Panel {
            Text(if (issue.line > 0) "Dòng ${issue.line}" else "Cả bài", style = Type.smallStrong)
            Text(japaneseInline(issue.message))
            if (issue.hint.isNotEmpty()) Text(japaneseInline("Cách sửa: ${issue.hint}"), style = Type.small, color = Palette.Ink2)
        }
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(Shapes.medium).background(Palette.White).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
