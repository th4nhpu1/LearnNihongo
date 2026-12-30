package app.learnnihongo.device

import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DeviceRecognizer(
    private val platform: RecognitionPlatform,
    private val main: MainThread,
) : Recognizer {
    private val statusState = MutableStateFlow(RecognizerStatus.CHECKING)
    private val listeningState = MutableStateFlow<Listening>(Listening.Idle)
    private val downloadState = MutableStateFlow(Download())
    override val status: StateFlow<RecognizerStatus> = statusState
    override val listening: StateFlow<Listening> = listeningState
    override val download: StateFlow<Download> = downloadState

    private var session: RecognitionSession? = null

    /** Callbacks of an earlier check or utterance carry an old number and are dropped. */
    private var checks = 0
    private var downloads = 0
    private var utterance = 0
    private var cancelWatchdog: (() -> Unit)? = null

    private val isListening: Boolean
        get() = listeningState.value.let {
            it == Listening.Starting || it == Listening.Hearing || it == Listening.Processing
        }

    init {
        check()
    }

    override fun check() = main.run {
        if (isListening) return@run
        val run = ++checks
        if (statusState.value != RecognizerStatus.DOWNLOADING) statusState.value = RecognizerStatus.CHECKING
        try {
            if (!platform.isAvailable()) {
                statusState.value = RecognizerStatus.UNSUPPORTED
                return@run
            }
            session().checkSupport(object : SupportListener {
                override fun onSupport(support: LanguageSupport) = main.run {
                    if (run == checks) statusState.value = statusOf(support)
                }

                override fun onError(code: Int) = main.run {
                    if (run == checks) unsupported()
                }
            })
            main.after(CHECK_TIMEOUT) {
                if (run == checks && statusState.value == RecognizerStatus.CHECKING) unsupported()
            }
        } catch (_: Exception) {
            unsupported()
        }
    }

    private fun unsupported() {
        statusState.value = RecognizerStatus.UNSUPPORTED
        discardSession()
    }

    private fun statusOf(support: LanguageSupport): RecognizerStatus {
        fun List<String>.japanese() = any { it == "ja" || it.startsWith("ja-") || it.startsWith("ja_") }
        return when {
            support.installed.japanese() -> RecognizerStatus.READY
            support.pending.japanese() -> RecognizerStatus.DOWNLOADING
            support.supported.japanese() -> RecognizerStatus.PACK_MISSING
            else -> RecognizerStatus.UNSUPPORTED
        }
    }

    override fun downloadModel() = main.run {
        if (statusState.value != RecognizerStatus.PACK_MISSING) return@run
        // A check must not silence the download, so the two are numbered apart.
        checks++
        val run = ++downloads
        statusState.value = RecognizerStatus.DOWNLOADING
        downloadState.value = Download()
        try {
            session().download(object : DownloadListener {
                override fun onProgress(percent: Int) = main.run {
                    if (run == downloads) downloadState.value = Download(percent.coerceIn(0, 100))
                }

                override fun onDone() = main.run {
                    if (run == downloads) {
                        downloadState.value = Download()
                        check()
                    }
                }

                // The system downloads later; check() will find the pack.
                override fun onScheduled() = Unit

                override fun onError(code: Int) = main.run {
                    if (run == downloads) downloadFailed()
                }
            })
        } catch (_: Exception) {
            downloadFailed()
        }
    }

    private fun downloadFailed() {
        statusState.value = RecognizerStatus.PACK_MISSING
        downloadState.value = Download(failed = true)
        discardSession()
    }

    override fun listen() = main.run {
        if (statusState.value != RecognizerStatus.READY || isListening) return@run
        val run = ++utterance
        listeningState.value = Listening.Starting
        try {
            session().start(object : SpeechListener {
                override fun onReady() = main.run {
                    if (current(run)) listeningState.value = Listening.Hearing
                }

                override fun onEnd() = main.run {
                    if (current(run)) listeningState.value = Listening.Processing
                }

                override fun onResults(alternatives: List<String>) = main.run {
                    if (!current(run)) return@run
                    val heard = alternatives.filter { it.isNotBlank() }
                    end(
                        if (heard.isEmpty()) Listening.Failed(RecognitionError.NOTHING_HEARD)
                        else Listening.Result(heard),
                    )
                }

                override fun onError(code: Int) = main.run {
                    if (current(run)) failed(code)
                }
            })
            cancelWatchdog = main.after(LISTEN_TIMEOUT) {
                if (current(run)) {
                    discardSession()
                    end(Listening.Failed(RecognitionError.OTHER))
                }
            }
        } catch (_: SecurityException) {
            discardSession()
            end(Listening.Failed(RecognitionError.NO_PERMISSION))
        } catch (_: Exception) {
            discardSession()
            end(Listening.Failed(RecognitionError.OTHER))
        }
    }

    private fun current(run: Int) = run == utterance && isListening

    private fun failed(code: Int) {
        val error = when (code) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> RecognitionError.NOTHING_HEARD
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
            SpeechRecognizer.ERROR_TOO_MANY_REQUESTS,
            SpeechRecognizer.ERROR_AUDIO,
            -> RecognitionError.BUSY
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> RecognitionError.NO_PERMISSION
            else -> RecognitionError.OTHER
        }
        // A recogniser that has failed is not reused.
        discardSession()
        end(Listening.Failed(error))
        if (code == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
            code == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
        ) {
            check()
        }
    }

    private fun end(state: Listening) {
        cancelWatchdog?.invoke()
        cancelWatchdog = null
        listeningState.value = state
    }

    override fun stopListening() = main.run {
        if (!isListening) return@run
        try {
            session?.stop()
        } catch (_: Exception) {
            discardSession()
            end(Listening.Failed(RecognitionError.OTHER))
        }
    }

    override fun cancel() = main.run { abandon(Listening.Idle) }

    override fun interrupt() = main.run { abandon(Listening.Failed(RecognitionError.INTERRUPTED)) }

    private fun abandon(state: Listening) {
        if (!isListening) {
            if (state == Listening.Idle) listeningState.value = state
            return
        }
        utterance++
        runCatching { session?.cancel() }
        end(state)
    }

    override fun release() = main.run {
        checks++
        downloads++
        utterance++
        runCatching { if (isListening) session?.cancel() }
        discardSession()
        end(Listening.Idle)
        // The listener of a running download is gone with the session.
        if (statusState.value == RecognizerStatus.DOWNLOADING) statusState.value = RecognizerStatus.CHECKING
        downloadState.value = Download()
    }

    private fun session(): RecognitionSession = session ?: platform.create().also { session = it }

    private fun discardSession() {
        runCatching { session?.destroy() }
        session = null
    }

    private companion object {
        const val CHECK_TIMEOUT = 5_000L
        const val LISTEN_TIMEOUT = 30_000L
    }
}
