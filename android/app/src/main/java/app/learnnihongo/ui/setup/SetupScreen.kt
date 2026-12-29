package app.learnnihongo.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

data class SetupActions(
    val onDone: () -> Unit = {},
    val onTest: () -> Unit = {},
    val onRetryVoice: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onKana: () -> Unit = {},
)

/** S01: what works on this phone, and how to add what is missing (UC01). */
@Composable
fun SetupScreen(
    state: SetupState,
    actions: SetupActions,
    installFailed: Boolean = false,
    /** "Khôi phục từ bản sao lưu" (UC13). */
    restore: @Composable () -> Unit = {},
) {
    StudyScaffold(
        ground = Palette.GroundToday,
        top = {
            if (state.first) {
                Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)))
            } else {
                TopBar(actions.onDone, leaveIcon = AppIcon.BACK, leaveLabel = "Quay lại")
            }
        },
        footer = {
            AppButton(if (state.first) "Vào bài 1" else "Tiếp tục", actions.onDone, Modifier.fillMaxWidth())
        },
    ) {
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f).padding(bottom = 10.dp)) {
                    Text("Chuẩn bị", style = Type.display, modifier = Modifier.semantics { heading() })
                    Text("Học ngoại tuyến, không cần tài khoản.", style = Type.small)
                }
                Cat(CatPose.PEEK, Modifier.width(128.dp), hidden = true)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .cardShadow(Shapes.hero)
                    .clip(Shapes.hero)
                    .background(Palette.White)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Voice(state, actions)
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Palette.OutlineIdle).padding(top = 2.dp))
                Pack(state, actions)
            }
        }
        if (installFailed) Text("Máy này không mở được màn hình cài giọng đọc. Hãy cài trong Cài đặt của máy.")
        val missing = state.voice == VoiceState.NO_VOICE || state.voice == VoiceState.FAILED ||
            state.pack == RecognizerStatus.PACK_MISSING || state.pack == RecognizerStatus.UNSUPPORTED
        if (missing) {
            Text("Thiếu mục nào cũng vẫn vào học được.", Modifier.fillMaxWidth(), style = Type.bodyStrong)
        }
        AppButton("Ôn kana trước", actions.onKana, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        restore()
    }
}

private enum class Mark { OK, MISSING, WAIT }

@Composable
private fun Check(title: String, status: String, mark: Mark, text: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    when (mark) {
                        Mark.OK -> Palette.DeepGreen
                        Mark.MISSING -> Palette.Warning
                        Mark.WAIT -> Palette.Disabled
                    },
                )
                .then(if (mark == Mark.MISSING) Modifier.border(3.dp, Palette.Ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            val icon = when (mark) {
                Mark.OK -> AppIcon.CHECK
                Mark.MISSING -> AppIcon.WARN
                Mark.WAIT -> AppIcon.DOT
            }
            Icon(icon, size = 24.dp, tint = if (mark == Mark.OK) Palette.White else Palette.Ink, width = 3f)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(title, style = Type.title.copy(fontSize = Type.choice.fontSize))
                Text(status, style = Type.smallStrong, color = if (mark == Mark.OK) Palette.DeepGreen else Palette.Ink)
            }
            Text(text, style = Type.small, color = Palette.Ink2)
            action()
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit, icon: AppIcon? = null) {
    AppButton(label, onClick, Modifier.padding(top = 6.dp), kind = ButtonKind.SECONDARY, icon = icon)
}

@Composable
private fun Voice(state: SetupState, actions: SetupActions) {
    val title = "Giọng đọc"
    when (state.voice) {
        VoiceState.CHECKING -> Check(title, "Đang kiểm tra", Mark.WAIT, "Dùng để đọc mẫu tiếng Nhật.")
        VoiceState.READY -> Check(title, "Đã có trên máy", Mark.OK, "Dùng để đọc mẫu tiếng Nhật.") {
            if (state.testing) {
                Action("Đang phát", actions.onTest, AppIcon.STOP)
            } else {
                Action("Nghe thử", actions.onTest, AppIcon.SOUND)
            }
        }
        VoiceState.NO_VOICE -> Check(
            title, "Chưa cài", Mark.MISSING,
            "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.",
        ) { Action("Mở cài đặt", actions.onInstallVoice) }
        VoiceState.FAILED -> Check(
            title, "Không hoạt động", Mark.MISSING,
            "Giọng đọc đang lỗi. Phần Nghe tạm khóa cho đến khi chạy được.",
        ) {
            Action("Thử lại", actions.onRetryVoice)
            Action("Mở cài đặt", actions.onInstallVoice)
        }
    }
}

@Composable
private fun Pack(state: SetupState, actions: SetupActions) {
    val title = "Nhận dạng giọng nói"
    val used = "Dùng khi luyện nói, chạy ngoại tuyến."
    val without = "Vẫn ghi âm và nghe lại được."
    when (state.pack) {
        RecognizerStatus.CHECKING -> Check(title, "Đang kiểm tra", Mark.WAIT, used)
        RecognizerStatus.READY -> Check(title, "Đã có trên máy", Mark.OK, used)
        RecognizerStatus.DOWNLOADING -> Check(
            title,
            state.download.percent?.let { "Đang tải $it%" } ?: "Đang tải",
            Mark.WAIT,
            without,
        )
        RecognizerStatus.PACK_MISSING -> Check(
            title, "Chưa cài", Mark.MISSING,
            "Chưa có gói nhận dạng tiếng Nhật. $without" +
                if (state.download.failed) " Chưa tải được, hãy kiểm tra mạng rồi thử lại." else "",
        ) { Action("Mở cài đặt", actions.onDownload) }
        RecognizerStatus.UNSUPPORTED -> Check(
            title, "Máy không hỗ trợ", Mark.MISSING,
            "Máy không nhận dạng được tiếng Nhật ngoại tuyến. $without",
        )
    }
}
