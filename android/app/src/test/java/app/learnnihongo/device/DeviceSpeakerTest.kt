package app.learnnihongo.device

import app.learnnihongo.core.speech.LineVoice
import app.learnnihongo.core.speech.VoiceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class Spoken(val text: String, val rate: Float, val pitch: Float, val id: String)

private class TestEngine(
    private val names: List<String>,
    private val default: String,
    var voices: List<TtsVoice>,
) : TtsEngine {
    val spoken = mutableListOf<Spoken>()
    var selected: String? = null
    var stops = 0
    var shutDown = false
    var accepts = true
    lateinit var listener: TtsListener

    override fun engines() = names
    override fun defaultEngine() = default
    override fun voices() = voices
    override fun selectVoice(name: String): Boolean {
        selected = name
        return true
    }

    override fun speak(text: String, rate: Float, pitch: Float, utterance: String): Boolean {
        spoken += Spoken(text, rate, pitch, utterance)
        return accepts
    }

    override fun listen(listener: TtsListener) {
        this.listener = listener
    }

    override fun stop() {
        stops++
    }

    override fun shutdown() {
        shutDown = true
    }

    fun done() = listener.onDone(spoken.last().id)
    fun fail() = listener.onError(spoken.last().id)
}

class DeviceSpeakerTest {
    private val good = TtsVoice("ja-local", "ja", needsNetwork = false, notInstalled = false, quality = 400)
    private val online = TtsVoice("ja-net", "ja", needsNetwork = true, notInstalled = false, quality = 500)
    private val absent = TtsVoice("ja-absent", "ja", needsNetwork = false, notInstalled = true, quality = 500)
    private val english = TtsVoice("en", "en", needsNetwork = false, notInstalled = false, quality = 500)

    private val main = TestMain()
    private val audio = TestAudio()
    private val engines = mutableMapOf<String, TestEngine?>()
    private var answers = true

    private fun engine(name: String, vararg voices: TtsVoice) =
        TestEngine(listOf("a", "b"), "a", voices.toList()).also { engines[name] = it }

    private fun speaker() = DeviceSpeaker(
        { name, ready -> if (answers) ready(engines[name ?: "a"]) },
        audio,
        main,
    )

    private val lines = listOf(SpokenLine("一", 0), SpokenLine("二", 1), SpokenLine("三", 0))

    @Test
    fun picksOnlyAnInstalledOfflineJapaneseVoice() {
        val engine = engine("a", online, absent, english, good)

        val speaker = speaker()

        assertEquals(VoiceState.READY, speaker.voice.value)
        assertEquals("ja-local", engine.selected)
    }

    @Test
    fun looksAtTheOtherEnginesWhenTheDefaultHasNoVoice() {
        val first = engine("a", online)
        val second = engine("b", good)

        val speaker = speaker()
        speaker.speak("こんにちは", Speed.SLOW)

        assertEquals(VoiceState.READY, speaker.voice.value)
        assertTrue(first.shutDown)
        assertEquals("こんにちは" to 0.6f, second.spoken.single().let { it.text to it.rate })
    }

    @Test
    fun reportsNoVoiceAndFindsOneAfterRefresh() {
        val first = engine("a", online)
        engine("b", absent)
        val speaker = speaker()
        speaker.play(lines)

        assertEquals(VoiceState.NO_VOICE, speaker.voice.value)
        assertFalse(speaker.playback.value.playing)

        first.voices = listOf(good)
        speaker.refresh()
        assertEquals(VoiceState.READY, speaker.voice.value)
    }

    @Test
    fun anEngineThatCannotStartOrNeverAnswersIsAFailure() {
        engines["a"] = null
        assertEquals(VoiceState.FAILED, speaker().voice.value)

        answers = false
        val silent = speaker()
        assertEquals(VoiceState.CHECKING, silent.voice.value)
        silent.speak("あ")
        main.advance(10_000)
        assertEquals(VoiceState.FAILED, silent.voice.value)
        assertTrue(silent.playback.value.error)
    }

    @Test
    fun playsTheLinesWithAPauseAndAPitchPerSpeaker() {
        val engine = engine("a", good)
        val speaker = speaker()

        speaker.play(lines)
        assertEquals(Playback(playing = true, line = 0), speaker.playback.value)
        engine.done()
        assertEquals(1, engine.spoken.size)
        assertEquals(1, speaker.playback.value.line)
        main.advance(450)
        engine.done()
        main.advance(450)
        engine.done()

        assertEquals(listOf("一", "二", "三"), engine.spoken.map { it.text })
        assertEquals(engine.spoken[0].pitch, engine.spoken[2].pitch)
        assertTrue(engine.spoken[0].pitch != engine.spoken[1].pitch)
        assertEquals(Playback(), speaker.playback.value)
        assertFalse(audio.active)
    }

    @Test
    fun aWomanAndAManAreReadByTheirOwnVoices() {
        val woman = TtsVoice("ja-jp-x-htm-local", "ja", needsNetwork = false, notInstalled = false, quality = 400)
        val man = TtsVoice("ja-jp-x-jac-local", "ja", needsNetwork = false, notInstalled = false, quality = 300)
        val engine = engine("a", woman, man)
        val speaker = speaker()
        val voiced = listOf(
            SpokenLine("一", 0, LineVoice(VoiceKind.NARRATOR)),
            SpokenLine("二", 1, LineVoice(VoiceKind.WOMAN)),
            SpokenLine("三", 2, LineVoice(VoiceKind.MAN)),
        )
        val used = mutableListOf<String?>()

        speaker.play(voiced)
        used += engine.selected
        engine.done()
        main.advance(450)
        used += engine.selected
        engine.done()
        main.advance(450)
        used += engine.selected

        assertEquals(listOf("ja-jp-x-htm-local", "ja-jp-x-htm-local", "ja-jp-x-jac-local"), used)
        assertEquals(listOf(1.0f, 1.0f, 1.0f), engine.spoken.map { it.pitch })
    }

    @Test
    fun withOnlyOneVoiceAManIsLower() {
        val engine = engine("a", good)
        val speaker = speaker()

        speaker.play(listOf(SpokenLine("一", 1, LineVoice(VoiceKind.WOMAN)), SpokenLine("二", 2, LineVoice(VoiceKind.MAN))))
        engine.done()
        main.advance(450)

        assertEquals("ja-local", engine.selected)
        assertTrue(engine.spoken[1].pitch < engine.spoken[0].pitch)
    }

    @Test
    fun anInterruptionNeverRestartsAndPlayingAgainContinuesFromThatLine() {
        val engine = engine("a", good)
        val speaker = speaker()
        speaker.play(lines)
        engine.done()
        main.advance(450)

        audio.interrupt()
        engine.done() // late callback of the stopped line
        main.advance(60_000)

        assertEquals(Playback(line = 1, interrupted = true), speaker.playback.value)
        assertEquals(2, engine.spoken.size)
        assertFalse(audio.active)

        speaker.play(lines, Speed.SLOW)
        assertEquals("二", engine.spoken.last().text)
        speaker.stop()
        speaker.play(lines, from = 0)
        assertEquals("一", engine.spoken.last().text)
        speaker.stop()
        speaker.play(listOf(SpokenLine("別")))
        assertEquals("別", engine.spoken.last().text)
    }

    @Test
    fun stoppingInThePauseKeepsTheNextLine() {
        val engine = engine("a", good)
        val speaker = speaker()
        speaker.play(lines)
        engine.done()

        speaker.interrupt()
        main.advance(1_000)

        assertEquals(1, engine.spoken.size)
        assertEquals(Playback(line = 1, interrupted = true), speaker.playback.value)
    }

    @Test
    fun refusedAudioFocusDoesNotSpeak() {
        val engine = engine("a", good)
        val speaker = speaker()
        audio.granted = false

        speaker.play(lines)

        assertTrue(engine.spoken.isEmpty())
        assertTrue(speaker.playback.value.interrupted)
    }

    @Test
    fun oneFailureOffersARetryAndASecondMeansTheVoiceFailed() {
        val engine = engine("a", good)
        val speaker = speaker()
        speaker.play(lines)

        engine.fail()
        assertEquals(Playback(line = 0, error = true), speaker.playback.value)
        assertEquals(VoiceState.READY, speaker.voice.value)

        engine.accepts = false
        speaker.play(lines)
        assertEquals(VoiceState.FAILED, speaker.voice.value)
        assertTrue(engine.shutDown)
    }

    @Test
    fun releaseFreesTheEngineAndALaterPlayStartsItAgain() {
        val engine = engine("a", good)
        val speaker = speaker()
        speaker.play(lines)

        speaker.release()
        assertTrue(engine.shutDown)
        assertEquals(VoiceState.READY, speaker.voice.value)

        val next = engine("a", good)
        speaker.play(lines)
        assertEquals("一", next.spoken.single().text)
    }

    @Test
    fun reportsZeroVolume() {
        engine("a", good)
        audio.isVolumeZero = true
        val speaker = speaker()
        assertTrue(speaker.volumeZero.value)
        audio.isVolumeZero = false
        speaker.refreshVolume()
        assertFalse(speaker.volumeZero.value)
    }
}
