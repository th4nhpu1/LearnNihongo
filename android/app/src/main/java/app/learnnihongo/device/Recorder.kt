package app.learnnihongo.device

import kotlinx.coroutines.flow.StateFlow

enum class RecordingProblem {
    NO_PERMISSION,
    SILENT, // UC07 2c
    FAILED,
    INTERRUPTED,
}

sealed interface RecorderState {
    data object Empty : RecorderState
    data object Recording : RecorderState
    data class Recorded(
        val millis: Long,
        val playing: Boolean = false,
        val playbackFailed: Boolean = false,
    ) : RecorderState

    /** Nothing was kept; ask to record again. */
    data class Discarded(val problem: RecordingProblem) : RecorderState
}

/** Temporary recording of the learner (UC07). Never leaves the cache folder. Call from the main thread. */
interface Recorder {
    val state: StateFlow<RecorderState>

    /** Replaces any earlier recording. Stops by itself after 15 seconds. */
    fun start()

    fun stop()

    fun play()

    fun stopPlayback()

    /** A call or the app going to the background: drops an unfinished recording, stops playback. */
    fun interrupt()

    fun discard()

    /** On leaving the screen: deletes the recording. A later [start] works again. */
    fun release()
}
