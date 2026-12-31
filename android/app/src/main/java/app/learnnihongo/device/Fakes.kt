package app.learnnihongo.device

import android.content.Intent
import app.learnnihongo.core.lesson.LessonPart
import kotlinx.coroutines.flow.MutableStateFlow

/** For previews and tests: state is set by hand, and calls only move it the obvious way. */
class FakeSpeaker(state: VoiceState = VoiceState.READY) : Speaker {
    override val voice = MutableStateFlow(state)
    override val playback = MutableStateFlow(Playback())
    override val volumeZero = MutableStateFlow(false)
    override var preferredSpeed = Speed.NORMAL

    /** Texts asked for, in order. */
    val spoken = mutableListOf<String>()

    override fun refresh() = Unit

    override fun refreshVolume() = Unit

    override fun speak(text: String, speed: Speed) = play(listOf(SpokenLine(text)), speed, 0)

    /** The speed of the last play. */
    var lastSpeed: Speed? = null

    override fun play(lines: List<SpokenLine>, speed: Speed, from: Int?) {
        lastSpeed = speed
        if (voice.value != VoiceState.READY || lines.isEmpty()) return
        val start = (from ?: playback.value.line ?: 0).coerceIn(0, lines.lastIndex)
        spoken += lines[start].text
        playback.value = Playback(playing = true, line = start)
    }

    override fun stop() {
        playback.value = Playback(line = playback.value.line)
    }

    override fun interrupt() {
        if (playback.value.playing) playback.value = Playback(line = playback.value.line, interrupted = true)
    }

    override fun release() {
        playback.value = Playback()
    }

    override fun installVoiceIntent() = Intent()
}

class FakeRecognizer(state: RecognizerStatus = RecognizerStatus.READY) : Recognizer {
    override val status = MutableStateFlow(state)
    override val listening = MutableStateFlow<Listening>(Listening.Idle)
    override val download = MutableStateFlow(Download())

    override fun check() = Unit

    override fun downloadModel() {
        if (status.value == RecognizerStatus.PACK_MISSING) status.value = RecognizerStatus.DOWNLOADING
    }

    override fun listen() {
        if (status.value == RecognizerStatus.READY) listening.value = Listening.Hearing
    }

    override fun stopListening() {
        if (listening.value == Listening.Hearing) listening.value = Listening.Processing
    }

    override fun cancel() {
        listening.value = Listening.Idle
    }

    override fun interrupt() {
        if (listening.value == Listening.Hearing) listening.value = Listening.Failed(RecognitionError.INTERRUPTED)
    }

    override fun release() = cancel()
}

class FakeRecorder : Recorder {
    override val state = MutableStateFlow<RecorderState>(RecorderState.Empty)

    override fun start() {
        state.value = RecorderState.Recording
    }

    override fun stop() {
        if (state.value == RecorderState.Recording) state.value = RecorderState.Recorded(millis = 2_000)
    }

    override fun play() = setPlaying(true)

    override fun stopPlayback() = setPlaying(false)

    private fun setPlaying(playing: Boolean) {
        (state.value as? RecorderState.Recorded)?.let { state.value = it.copy(playing = playing) }
    }

    override fun interrupt() {
        if (state.value == RecorderState.Recording) {
            state.value = RecorderState.Discarded(RecordingProblem.INTERRUPTED)
        } else {
            stopPlayback()
        }
    }

    override fun discard() {
        state.value = RecorderState.Empty
    }

    override fun release() = discard()
}

class FakeAvailability(vararg parts: LessonPart) : Availability {
    override val unavailable = MutableStateFlow(parts.toSet())

    override fun refresh() = Unit
}

/** Records what would have sounded. */
class FakeSoundEffects : SoundEffects {
    override var enabled: Boolean = true
    val played = mutableListOf<Sfx>()

    override fun play(sfx: Sfx) {
        if (enabled) played += sfx
    }
}
