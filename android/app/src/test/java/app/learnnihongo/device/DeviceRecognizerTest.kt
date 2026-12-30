package app.learnnihongo.device

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class TestSession : RecognitionSession {
    var support: SupportListener? = null
    var downloads: DownloadListener? = null
    var speech: SpeechListener? = null
    var cancelled = false
    var destroyed = false
    var startError: Exception? = null

    override fun checkSupport(listener: SupportListener) {
        support = listener
    }

    override fun download(listener: DownloadListener): Boolean {
        downloads = listener
        return true
    }

    override fun start(listener: SpeechListener) {
        startError?.let { throw it }
        speech = listener
    }

    override fun stop() = Unit

    override fun cancel() {
        cancelled = true
    }

    override fun destroy() {
        destroyed = true
    }
}

private class TestPlatform : RecognitionPlatform {
    var available = true
    val sessions = mutableListOf<TestSession>()
    val session get() = sessions.last()

    override fun isAvailable() = available
    override fun create() = TestSession().also { sessions += it }
}

class DeviceRecognizerTest {
    private val main = TestMain()
    private val platform = TestPlatform()

    private fun support(installed: String? = null, pending: String? = null, supported: String? = null) =
        LanguageSupport(listOfNotNull(installed), listOfNotNull(pending), listOfNotNull(supported))

    private fun ready() = DeviceRecognizer(platform, main).also {
        platform.session.support!!.onSupport(support(installed = "ja-JP"))
    }

    @Test
    fun statusFollowsWhatThePhoneSupports() {
        val recognizer = DeviceRecognizer(platform, main)
        assertEquals(RecognizerStatus.CHECKING, recognizer.status.value)
        listOf(
            support(installed = "ja-JP") to RecognizerStatus.READY,
            support(installed = "en-US", pending = "ja-JP") to RecognizerStatus.DOWNLOADING,
            support(supported = "ja-JP") to RecognizerStatus.PACK_MISSING,
            support(supported = "en-US") to RecognizerStatus.UNSUPPORTED,
        ).forEach { (answer, status) ->
            recognizer.check()
            platform.session.support!!.onSupport(answer)
            assertEquals(status, recognizer.status.value)
        }
    }

    @Test
    fun noOnDeviceRecognizerOrNoAnswerIsUnsupported() {
        platform.available = false
        assertEquals(RecognizerStatus.UNSUPPORTED, DeviceRecognizer(platform, main).status.value)
        assertTrue(platform.sessions.isEmpty())

        platform.available = true
        val recognizer = DeviceRecognizer(platform, main)
        main.advance(5_000)
        assertEquals(RecognizerStatus.UNSUPPORTED, recognizer.status.value)
    }

    @Test
    fun downloadsTheMissingPack() {
        val recognizer = DeviceRecognizer(platform, main)
        platform.session.support!!.onSupport(support(supported = "ja-JP"))

        recognizer.downloadModel()
        val download = platform.session.downloads!!
        download.onProgress(40)
        assertEquals(Download(40), recognizer.download.value)
        download.onError(SpeechRecognizer.ERROR_NETWORK)
        assertEquals(RecognizerStatus.PACK_MISSING, recognizer.status.value)
        assertTrue(recognizer.download.value.failed)

        recognizer.check()
        platform.session.support!!.onSupport(support(supported = "ja-JP"))
        recognizer.downloadModel()
        recognizer.check() // progress must still arrive after a check
        platform.session.support!!.onSupport(support(pending = "ja-JP"))
        platform.session.downloads!!.onDone()
        platform.session.support!!.onSupport(support(installed = "ja-JP"))
        assertEquals(RecognizerStatus.READY, recognizer.status.value)
    }

    @Test
    fun anUtteranceGoesThroughItsStatesAndKeepsTheAlternatives() {
        val recognizer = ready()

        recognizer.listen()
        val speech = platform.session.speech!!
        assertEquals(Listening.Starting, recognizer.listening.value)
        speech.onReady()
        assertEquals(Listening.Hearing, recognizer.listening.value)
        speech.onEnd()
        assertEquals(Listening.Processing, recognizer.listening.value)
        speech.onResults(listOf("学生です", " ", "がくせいです"))

        assertEquals(Listening.Result(listOf("学生です", "がくせいです")), recognizer.listening.value)
    }

    @Test
    fun errorsAreMappedToTheUseCase() {
        val recognizer = ready()
        fun after(block: (SpeechListener) -> Unit): Listening {
            recognizer.listen()
            block(platform.session.speech!!)
            return recognizer.listening.value
        }
        fun error(code: Int) = (after { it.onError(code) } as Listening.Failed).error

        assertEquals(RecognitionError.NOTHING_HEARD, error(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals(RecognitionError.NOTHING_HEARD, error(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(RecognitionError.BUSY, error(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
        assertEquals(RecognitionError.BUSY, error(SpeechRecognizer.ERROR_AUDIO))
        assertEquals(RecognitionError.NO_PERMISSION, error(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(RecognitionError.OTHER, error(SpeechRecognizer.ERROR_CLIENT))
        assertEquals(Listening.Failed(RecognitionError.NOTHING_HEARD), after { it.onResults(emptyList()) })
        assertEquals(RecognizerStatus.READY, recognizer.status.value)
    }

    @Test
    fun aThrowingOrSilentRecognizerFails() {
        val recognizer = ready()
        platform.session.startError = SecurityException()
        recognizer.listen()
        assertEquals(Listening.Failed(RecognitionError.NO_PERMISSION), recognizer.listening.value)
        assertTrue(platform.session.destroyed)

        recognizer.listen()
        main.advance(30_000)
        assertEquals(Listening.Failed(RecognitionError.OTHER), recognizer.listening.value)
    }

    @Test
    fun interruptingScoresNothingAndLateResultsAreDropped() {
        val recognizer = ready()
        recognizer.listen()
        val speech = platform.session.speech!!

        recognizer.interrupt()
        speech.onResults(listOf("はい"))

        assertEquals(Listening.Failed(RecognitionError.INTERRUPTED), recognizer.listening.value)
        assertTrue(platform.session.cancelled)
        recognizer.cancel()
        assertEquals(Listening.Idle, recognizer.listening.value)
    }

    @Test
    fun leavingReleasesTheRecognizerAndItCanBeUsedAgain() {
        val recognizer = ready()
        recognizer.listen()
        val session = platform.session

        recognizer.release()
        session.speech!!.onError(SpeechRecognizer.ERROR_CLIENT)

        assertTrue(session.cancelled && session.destroyed)
        assertEquals(Listening.Idle, recognizer.listening.value)
        recognizer.listen()
        assertTrue(platform.session !== session)
        assertEquals(Listening.Starting, recognizer.listening.value)
    }
}
