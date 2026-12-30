package app.learnnihongo.ui

import app.learnnihongo.device.Speaker
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.components.AudioState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/** What the speaker buttons of one screen show. [playing] is the key of the button now speaking. */
data class AudioUi(val voice: VoiceState = VoiceState.READY, val playing: String? = null) {
    val unavailable: Boolean get() = voice == VoiceState.NO_VOICE || voice == VoiceState.FAILED

    fun state(key: String): AudioState = when {
        unavailable -> AudioState.UNAVAILABLE
        playing == key -> AudioState.PLAYING
        else -> AudioState.IDLE
    }
}

/** One speaker button plays at a time; tapping the playing one stops it. */
class ScreenAudio(private val speaker: Speaker) {
    private val key = MutableStateFlow<String?>(null)

    val ui: Flow<AudioUi> = combine(speaker.voice, speaker.playback, key) { voice, playback, key ->
        AudioUi(voice, key.takeIf { playback.playing })
    }

    fun toggle(id: String, text: String) {
        if (key.value == id && speaker.playback.value.playing) {
            stop()
        } else {
            speaker.stop()
            key.value = id
            speaker.play(listOf(app.learnnihongo.device.SpokenLine(text)), speaker.preferredSpeed, 0)
        }
    }

    fun stop() {
        key.value = null
        speaker.stop()
    }
}
