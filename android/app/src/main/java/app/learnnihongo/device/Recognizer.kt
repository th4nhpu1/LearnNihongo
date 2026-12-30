package app.learnnihongo.device

import kotlinx.coroutines.flow.StateFlow

/** Whether on-device Japanese recognition can be used. The online recogniser is never used. */
enum class RecognizerStatus { CHECKING, UNSUPPORTED, PACK_MISSING, DOWNLOADING, READY }

/** The cases of UC06. */
enum class RecognitionError {
    NOTHING_HEARD, // 4a
    BUSY, // 4b, including a microphone in use
    NO_PERMISSION, // 3b
    INTERRUPTED, // 4c
    OTHER, // 4b
}

sealed interface Listening {
    data object Idle : Listening
    data object Starting : Listening

    /** Ready for speech. */
    data object Hearing : Listening

    /** Speech ended; waiting for the text. */
    data object Processing : Listening

    /** Best first, never empty. Pass to core's SpeechComparison. */
    data class Result(val alternatives: List<String>) : Listening

    data class Failed(val error: RecognitionError) : Listening
}

data class Download(
    val percent: Int? = null,
    val failed: Boolean = false,
)

/** Call from the main thread. */
interface Recognizer {
    val status: StateFlow<RecognizerStatus>
    val listening: StateFlow<Listening>
    val download: StateFlow<Download>

    /** Asks the phone again what it supports. Call on entering the screen and on returning to the app. */
    fun check()

    /** Only when [status] is PACK_MISSING. */
    fun downloadModel()

    /** Ignored unless [status] is READY. Ask for the microphone permission first. */
    fun listen()

    /** The learner finished speaking; the result still arrives. */
    fun stopListening()

    /** Gives up without a result. */
    fun cancel()

    /** A call or the app going to the background (UC06 4c): stops, nothing is scored. */
    fun interrupt()

    /** On leaving the screen. Call [check] on coming back. */
    fun release()
}
