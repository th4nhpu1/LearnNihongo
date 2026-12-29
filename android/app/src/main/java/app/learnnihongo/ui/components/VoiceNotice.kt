package app.learnnihongo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.device.VoiceState

/** Why the speaker buttons are off, with the way to S01. Nothing when there is a voice. */
@Composable
fun VoiceNotice(audio: AudioUi, onSetup: () -> Unit, modifier: Modifier = Modifier) {
    if (!audio.unavailable) return
    WarningNotice(
        if (audio.voice == VoiceState.NO_VOICE) {
            "Chưa có giọng đọc tiếng Nhật nên chưa nghe được. Chữ vẫn xem được."
        } else {
            "Giọng đọc tiếng Nhật không hoạt động. Chữ vẫn xem được."
        },
        modifier,
        actionLabel = "Mở cài đặt",
        onAction = onSetup,
    )
}
