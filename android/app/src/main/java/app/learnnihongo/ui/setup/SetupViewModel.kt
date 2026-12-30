package app.learnnihongo.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.device.Download
import app.learnnihongo.device.Recognizer
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.ScreenAudio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SetupState(
    val voice: VoiceState = VoiceState.CHECKING,
    val testing: Boolean = false,
    val pack: RecognizerStatus = RecognizerStatus.CHECKING,
    val download: Download = Download(),
    /** Shown on the way into the app; else reached from a notice, and it only goes back. */
    val first: Boolean = true,
)

/** S01. It never asks for the microphone: that waits until something is recorded. */
class SetupViewModel(
    private val speaker: Speaker,
    private val recognizer: Recognizer,
    private val content: ContentRepository,
    private val first: Boolean,
) : ViewModel() {
    private val audio = ScreenAudio(speaker)

    val state: StateFlow<SetupState> =
        combine(speaker.voice, audio.ui, recognizer.status, recognizer.download) { voice, sound: AudioUi, pack, download ->
            SetupState(voice, sound.playing != null, pack, download, first)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SetupState(speaker.voice.value, false, recognizer.status.value, recognizer.download.value, first),
        )

    /** On entering and on coming back from the system's settings. */
    fun check() {
        speaker.refresh()
        recognizer.check()
    }

    /** Says the first phrase of the first lesson. */
    fun test() {
        viewModelScope.launch {
            val phrase = content.content().getOrNull()?.lessons?.firstOrNull()?.speaking?.firstOrNull() ?: return@launch
            audio.toggle("test", phrase.ja.spokenText())
        }
    }

    fun download() = recognizer.downloadModel()

    fun installVoiceIntent() = speaker.installVoiceIntent()

    fun stopAudio() = audio.stop()

    /** On leaving the screen; [check] takes the recogniser up again. */
    fun leave() {
        audio.stop()
        recognizer.release()
    }

    override fun onCleared() = recognizer.release()
}
