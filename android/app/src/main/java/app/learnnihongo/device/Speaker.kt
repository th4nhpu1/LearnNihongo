package app.learnnihongo.device

import android.content.Intent
import app.learnnihongo.core.speech.LineVoice
import kotlinx.coroutines.flow.StateFlow

/** FAILED: a voice exists or may exist but does not work; [Speaker.refresh] tries again. */
enum class VoiceState { CHECKING, READY, NO_VOICE, FAILED }

enum class Speed(val rate: Float) { NORMAL(1.0f), SLOW(0.6f) }

/**
 * [speaker] indexes the dialogue's speakers. With a [voice], a woman or a man is read by an installed
 * voice of that kind when there is one; without, each speaker gets its own pitch.
 */
data class SpokenLine(val text: String, val speaker: Int = 0, val voice: LineVoice? = null)

data class Playback(
    val playing: Boolean = false,
    /** The line being spoken, or, after an interruption or stop, the one playing will continue from. */
    val line: Int? = null,
    /** Stopped by a call, another app, unplugged headphones or leaving the app. */
    val interrupted: Boolean = false,
    /** The last playback failed; offer a retry. */
    val error: Boolean = false,
)

/** Japanese text-to-speech with a voice that is installed and needs no network. Call from the main thread. */
interface Speaker {
    val voice: StateFlow<VoiceState>
    val playback: StateFlow<Playback>

    /** True when media volume is zero or muted. The app never changes it. */
    val volumeZero: StateFlow<Boolean>

    /** Looks for a voice again, for example after returning from [installVoiceIntent]. */
    fun refresh()

    fun refreshVolume()

    /** The learner's speed (UC14), for buttons that do not name one. The exam does not use it. */
    var preferredSpeed: Speed

    fun speak(text: String, speed: Speed = Speed.NORMAL)

    /**
     * Speaks the lines in order with a pause between them. With [from] null, the same lines that
     * were stopped or interrupted continue from that line, and anything else starts at the first.
     */
    fun play(lines: List<SpokenLine>, speed: Speed = Speed.NORMAL, from: Int? = null)

    /** The learner stopped, or the screen is left. */
    fun stop()

    /** The app went to the background. Nothing restarts by itself. */
    fun interrupt()

    /** Frees the engine; [voice] keeps its last value and the next [play] starts it again. */
    fun release()

    /** Opens the voice data installer; start it with a catch for ActivityNotFoundException. */
    fun installVoiceIntent(): Intent
}
