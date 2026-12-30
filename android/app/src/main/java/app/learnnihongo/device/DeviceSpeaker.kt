package app.learnnihongo.device

import android.content.Intent
import android.speech.tts.TextToSpeech
import app.learnnihongo.core.speech.LineVoice
import app.learnnihongo.core.speech.VoiceCast
import app.learnnihongo.core.speech.VoiceKind
import app.learnnihongo.core.speech.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DeviceSpeaker(
    private val factory: TtsFactory,
    private val audio: AudioSession,
    private val main: MainThread,
) : Speaker {
    override var preferredSpeed = Speed.NORMAL

    private val voiceState = MutableStateFlow(VoiceState.CHECKING)
    private val playbackState = MutableStateFlow(Playback())
    private val volume = MutableStateFlow(false)
    override val voice: StateFlow<VoiceState> = voiceState
    override val playback: StateFlow<Playback> = playbackState
    override val volumeZero: StateFlow<Boolean> = volume

    private class Request(val lines: List<SpokenLine>, val speed: Speed)

    private var engine: TtsEngine? = null

    /** The engine's usable Japanese voices, best first, and the one it speaks with now. */
    private var options: List<VoiceOption> = emptyList()
    private var defaultVoice: String? = null
    private var selected: String? = null

    /** Asked for while the voice was still being looked for. */
    private var waiting: Pair<Request, Int>? = null
    private var current: Request? = null
    private var index = 0
    private var cancelPause: (() -> Unit)? = null

    /** Callbacks of an earlier search or playback carry an old number and are dropped. */
    private var search = 0
    private var generation = 0
    private var failures = 0
    private var searching = false

    init {
        main.run {
            findVoice()
            refreshVolume()
        }
    }

    override fun refresh() = main.run {
        halt(interrupted = false)
        closeEngine()
        failures = 0
        findVoice()
        refreshVolume()
    }

    override fun refreshVolume() = main.run { volume.value = audio.isVolumeZero }

    private fun findVoice() {
        voiceState.value = VoiceState.CHECKING
        searching = true
        val run = ++search
        attempt(run, name = null, rest = null, broken = false)
        // An engine that never answers must not leave the screen waiting.
        main.after(SEARCH_TIMEOUT) { if (run == search && searching) finish(VoiceState.FAILED) }
    }

    /** Tries one engine; [rest] is null on the first, whose list of engines decides what follows. */
    private fun attempt(run: Int, name: String?, rest: List<String>?, broken: Boolean) {
        factory.create(name) { created ->
            main.run {
                if (run != search || !searching) {
                    runCatching { created?.shutdown() }
                    return@run
                }
                val others = rest ?: runCatching {
                    created?.let { it.engines() - setOfNotNull(it.defaultEngine()) }
                }.getOrNull().orEmpty()
                var failed = broken || created == null
                if (created != null) {
                    try {
                        if (use(created)) {
                            engine = created
                            finish(VoiceState.READY)
                            return@run
                        }
                    } catch (_: Exception) {
                        failed = true
                    }
                    runCatching { created.shutdown() }
                }
                if (others.isNotEmpty()) attempt(run, others.first(), others.drop(1), failed)
                else finish(if (failed) VoiceState.FAILED else VoiceState.NO_VOICE)
            }
        }
    }

    private fun use(candidate: TtsEngine): Boolean {
        val best = candidate.voices()
            .filter { it.language in JAPANESE && !it.needsNetwork && !it.notInstalled }
            .sortedWith(compareByDescending<TtsVoice> { it.quality }.thenBy { it.name })
        val chosen = best.firstOrNull { candidate.selectVoice(it.name) } ?: return false
        options = listOf(chosen).plus(best - chosen).map { VoiceOption(it.name, it.features) }
        defaultVoice = chosen.name
        selected = chosen.name
        candidate.listen(object : TtsListener {
            override fun onDone(utterance: String) = main.run { lineDone(utterance) }
            override fun onError(utterance: String) = main.run { lineFailed(utterance) }
        })
        return true
    }

    private fun finish(state: VoiceState) {
        searching = false
        voiceState.value = state
        val pending = waiting
        waiting = null
        if (state == VoiceState.READY && pending != null) begin(pending.first, pending.second)
        else if (pending != null) playbackState.value = Playback(error = state == VoiceState.FAILED)
    }

    override fun speak(text: String, speed: Speed) = play(listOf(SpokenLine(text)), speed, 0)

    override fun play(lines: List<SpokenLine>, speed: Speed, from: Int?) = main.run {
        if (lines.isEmpty()) return@run
        val resume = if (current?.lines == lines) playbackState.value.line else null
        val start = (from ?: resume ?: 0).coerceIn(0, lines.lastIndex)
        halt(interrupted = false)
        refreshVolume()
        val request = Request(lines, speed)
        current = request
        if (engine == null && voiceState.value != VoiceState.NO_VOICE) {
            waiting = request to start
            playbackState.value = Playback(line = start)
            if (!searching) findVoice()
        } else if (engine != null) {
            begin(request, start)
        }
    }

    private fun begin(request: Request, start: Int) {
        current = request
        index = start
        val run = ++generation
        if (!audio.begin { main.run { if (run == generation) interrupt() } }) {
            playbackState.value = Playback(line = start, interrupted = true)
            return
        }
        speakLine()
    }

    private fun speakLine() {
        val request = current ?: return
        val line = request.lines[index]
        playbackState.value = Playback(playing = true, line = index)
        val spoken = runCatching {
            val pitch = line.voice?.let(::cast) ?: run {
                switchTo(defaultVoice)
                PITCHES[line.speaker.mod(PITCHES.size)]
            }
            engine?.speak(line.text, request.speed.rate, pitch, "$generation:$index")
        }.getOrNull() == true
        if (!spoken) failed()
    }

    /** Selects the voice for a woman, a man or the narrator and returns the pitch to speak with. */
    private fun cast(voice: LineVoice): Float {
        val default = defaultVoice ?: return 1.0f
        val pick = VoiceCast.pick(options, default, voice)
        if (switchTo(pick.name)) return pick.pitch
        // That voice would not load: the usual one, with a pitch for the kind of speaker.
        switchTo(default)
        return when (voice.kind) {
            VoiceKind.WOMAN -> VoiceCast.WOMAN_PITCH
            VoiceKind.MAN -> VoiceCast.MAN_PITCH
            VoiceKind.NARRATOR -> 1.0f
        }
    }

    /** Switches the engine to [name] unless it already speaks with it. */
    private fun switchTo(name: String?): Boolean {
        if (name == null || name == selected) return name != null
        val switched = engine?.selectVoice(name) == true
        if (switched) selected = name
        return switched
    }

    private fun isCurrent(utterance: String) =
        playbackState.value.playing && utterance == "$generation:$index"

    private fun lineDone(utterance: String) {
        if (!isCurrent(utterance)) return
        failures = 0
        val request = current ?: return
        if (index == request.lines.lastIndex) {
            audio.end()
            current = null
            playbackState.value = Playback()
            return
        }
        index++
        playbackState.value = Playback(playing = true, line = index)
        val run = generation
        cancelPause = main.after(LINE_PAUSE) { if (run == generation) speakLine() }
    }

    private fun lineFailed(utterance: String) {
        if (isCurrent(utterance)) failed()
    }

    // One failure offers a retry; a second in a row means the voice is not usable (UC17 2d).
    private fun failed() {
        generation++
        audio.end()
        playbackState.value = Playback(line = index, error = true)
        if (++failures >= MAX_FAILURES) {
            closeEngine()
            voiceState.value = VoiceState.FAILED
        }
    }

    override fun stop() = main.run { halt(interrupted = false) }

    override fun interrupt() = main.run { halt(interrupted = true) }

    /** Stops the sound and keeps the line. */
    private fun halt(interrupted: Boolean) {
        waiting = null
        val state = playbackState.value
        if (!state.playing) return
        generation++
        cancelPause?.invoke()
        cancelPause = null
        runCatching { engine?.stop() }
        audio.end()
        playbackState.value = Playback(line = index, interrupted = interrupted)
    }

    override fun release() = main.run {
        halt(interrupted = false)
        search++
        searching = false
        closeEngine()
        current = null
        playbackState.value = Playback()
        // What was found stays true; the next play starts the engine again.
    }

    private fun closeEngine() {
        runCatching { engine?.shutdown() }
        engine = null
        options = emptyList()
        defaultVoice = null
        selected = null
    }

    override fun installVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private companion object {
        val JAPANESE = setOf("ja", "jpn")
        val PITCHES = floatArrayOf(1.0f, 0.8f, 1.2f)
        const val LINE_PAUSE = 450L
        const val SEARCH_TIMEOUT = 10_000L
        const val MAX_FAILURES = 2
    }
}
