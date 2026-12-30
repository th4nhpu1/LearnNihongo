package app.learnnihongo.device

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice

data class TtsVoice(
    val name: String,
    val language: String,
    val needsNetwork: Boolean,
    val notInstalled: Boolean,
    val quality: Int,
    /** As the engine reports them; some say whether the voice is a woman's or a man's. */
    val features: Set<String> = emptySet(),
)

interface TtsListener {
    fun onDone(utterance: String)
    fun onError(utterance: String)
}

/** One started text-to-speech engine. Methods may throw. */
interface TtsEngine {
    /** Package names of all installed engines. */
    fun engines(): List<String>
    fun defaultEngine(): String?
    fun voices(): List<TtsVoice>
    fun selectVoice(name: String): Boolean
    fun speak(text: String, rate: Float, pitch: Float, utterance: String): Boolean
    fun listen(listener: TtsListener)
    fun stop()
    fun shutdown()
}

fun interface TtsFactory {
    /** Null [name] is the default engine. [onReady] gets null when it cannot start, on any thread. */
    fun create(name: String?, onReady: (TtsEngine?) -> Unit)
}

class AndroidTtsFactory(context: Context, private val main: MainThread) : TtsFactory {
    private val context = context.applicationContext

    override fun create(name: String?, onReady: (TtsEngine?) -> Unit) {
        var tts: TextToSpeech? = null
        try {
            tts = TextToSpeech(
                context,
                { status ->
                    // The callback can run inside the constructor, before the variable is set.
                    main.after(0) {
                        val started = tts
                        if (status == TextToSpeech.SUCCESS && started != null) {
                            onReady(AndroidTtsEngine(started))
                        } else {
                            runCatching { started?.shutdown() }
                            onReady(null)
                        }
                    }
                },
                name,
            )
        } catch (_: Exception) {
            onReady(null)
        }
    }
}

private class AndroidTtsEngine(private val tts: TextToSpeech) : TtsEngine {
    override fun engines() = tts.engines.map { it.name }

    override fun defaultEngine(): String? = tts.defaultEngine

    override fun voices(): List<TtsVoice> = tts.voices.orEmpty().map(::describe)

    private fun describe(voice: Voice) = TtsVoice(
        name = voice.name,
        language = voice.locale.language,
        needsNetwork = voice.isNetworkConnectionRequired,
        notInstalled = voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),
        quality = voice.quality,
        features = voice.features.orEmpty(),
    )

    override fun selectVoice(name: String): Boolean {
        val voice = tts.voices.orEmpty().firstOrNull { it.name == name } ?: return false
        tts.setAudioAttributes(AndroidAudioSession.SPEECH)
        return tts.setVoice(voice) == TextToSpeech.SUCCESS
    }

    override fun speak(text: String, rate: Float, pitch: Float, utterance: String): Boolean {
        tts.setSpeechRate(rate)
        tts.setPitch(pitch)
        return tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utterance) == TextToSpeech.SUCCESS
    }

    override fun listen(listener: TtsListener) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                utteranceId?.let(listener::onDone)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                utteranceId?.let(listener::onError)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                utteranceId?.let(listener::onError)
            }
        })
    }

    override fun stop() {
        tts.stop()
    }

    override fun shutdown() = tts.shutdown()
}
