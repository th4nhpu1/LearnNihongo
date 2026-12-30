package app.learnnihongo.device

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Language tags the on-device recogniser reports. */
data class LanguageSupport(val installed: List<String>, val pending: List<String>, val supported: List<String>)

interface SupportListener {
    fun onSupport(support: LanguageSupport)
    fun onError(code: Int)
}

interface DownloadListener {
    fun onProgress(percent: Int)
    fun onDone()
    fun onScheduled()
    fun onError(code: Int)
}

interface SpeechListener {
    fun onReady()
    fun onEnd()
    fun onResults(alternatives: List<String>)
    fun onError(code: Int)
}

/** One on-device recogniser. Methods may throw, and must run on the main thread. */
interface RecognitionSession {
    fun checkSupport(listener: SupportListener)

    /** False when the phone cannot report progress, so nothing will call [listener]. */
    fun download(listener: DownloadListener): Boolean
    fun start(listener: SpeechListener)
    fun stop()
    fun cancel()
    fun destroy()
}

interface RecognitionPlatform {
    fun isAvailable(): Boolean
    fun create(): RecognitionSession
}

/** Only ever createOnDeviceSpeechRecognizer: audio must not leave the phone. */
class AndroidRecognitionPlatform(context: Context) : RecognitionPlatform {
    private val context = context.applicationContext

    override fun isAvailable(): Boolean = SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    override fun create(): RecognitionSession =
        AndroidRecognitionSession(context, SpeechRecognizer.createOnDeviceSpeechRecognizer(context))
}

private class AndroidRecognitionSession(
    private val context: Context,
    private val recognizer: SpeechRecognizer,
) : RecognitionSession {
    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)

    override fun checkSupport(listener: SupportListener) {
        recognizer.checkRecognitionSupport(
            intent(),
            context.mainExecutor,
            object : RecognitionSupportCallback {
                override fun onSupportResult(recognitionSupport: RecognitionSupport) = listener.onSupport(
                    LanguageSupport(
                        recognitionSupport.installedOnDeviceLanguages,
                        recognitionSupport.pendingOnDeviceLanguages,
                        recognitionSupport.supportedOnDeviceLanguages,
                    ),
                )

                override fun onError(error: Int) = listener.onError(error)
            },
        )
    }

    override fun download(listener: DownloadListener): Boolean {
        if (Build.VERSION.SDK_INT < 34) {
            recognizer.triggerModelDownload(intent())
            return false
        }
        recognizer.triggerModelDownload(
            intent(),
            context.mainExecutor,
            object : ModelDownloadListener {
                override fun onProgress(completedPercent: Int) = listener.onProgress(completedPercent)
                override fun onSuccess() = listener.onDone()
                override fun onScheduled() = listener.onScheduled()
                override fun onError(error: Int) = listener.onError(error)
            },
        )
        return true
    }

    override fun start(listener: SpeechListener) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = listener.onReady()
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = listener.onEnd()
            override fun onError(error: Int) = listener.onError(error)
            override fun onResults(results: Bundle?) = listener.onResults(
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty(),
            )
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        recognizer.startListening(intent())
    }

    override fun stop() = recognizer.stopListening()

    override fun cancel() = recognizer.cancel()

    override fun destroy() = recognizer.destroy()
}
