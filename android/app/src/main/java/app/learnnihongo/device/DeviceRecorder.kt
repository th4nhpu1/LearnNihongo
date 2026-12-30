package app.learnnihongo.device

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DeviceRecorder(
    cacheDir: File,
    private val platform: RecorderPlatform,
    private val audio: AudioSession,
    private val main: MainThread,
) : Recorder {
    private val folder = File(cacheDir, FOLDER)
    private val file = File(folder, "take.m4a")
    private val recorderState = MutableStateFlow<RecorderState>(RecorderState.Empty)
    override val state: StateFlow<RecorderState> = recorderState

    private var capture: Capture? = null
    private var player: Player? = null
    private var startedAt = 0L
    private var loudest = 0
    private var run = 0
    private var cancelSample: (() -> Unit)? = null
    private var cancelLimit: (() -> Unit)? = null

    override fun start() = main.run {
        stopPlayback()
        abandonCapture()
        file.delete()
        if (!platform.hasPermission()) {
            recorderState.value = RecorderState.Discarded(RecordingProblem.NO_PERMISSION)
            return@run
        }
        val current = ++run
        if (!audio.begin { main.run { if (current == run) interrupt() } }) {
            recorderState.value = RecorderState.Discarded(RecordingProblem.INTERRUPTED)
            return@run
        }
        try {
            folder.mkdirs()
            capture = platform.record(file) { main.run { if (current == run) drop(RecordingProblem.FAILED) } }
        } catch (_: Exception) {
            drop(RecordingProblem.FAILED)
            return@run
        }
        startedAt = platform.now()
        loudest = 0
        recorderState.value = RecorderState.Recording
        sample(current)
        cancelLimit = main.after(MAX_MILLIS) { if (current == run) stop() }
    }

    private fun sample(current: Int) {
        cancelSample = main.after(SAMPLE_MILLIS) {
            if (current != run) return@after
            measure()
            sample(current)
        }
    }

    private fun measure() {
        loudest = maxOf(loudest, runCatching { capture?.amplitude() }.getOrNull() ?: 0)
    }

    override fun stop() = main.run {
        val active = capture ?: return@run
        measure()
        val millis = (platform.now() - startedAt).coerceAtMost(MAX_MILLIS)
        // stop() throws when nothing was captured, for example right after start.
        val stopped = runCatching { active.stop() }.isSuccess
        endCapture()
        recorderState.value = when {
            !stopped || !file.isFile -> discarded(RecordingProblem.FAILED)
            loudest < SILENCE_AMPLITUDE -> discarded(RecordingProblem.SILENT)
            else -> RecorderState.Recorded(millis)
        }
    }

    private fun discarded(problem: RecordingProblem): RecorderState {
        file.delete()
        return RecorderState.Discarded(problem)
    }

    private fun drop(problem: RecordingProblem) {
        abandonCapture()
        recorderState.value = discarded(problem)
    }

    private fun abandonCapture() {
        runCatching { capture?.stop() }
        endCapture()
    }

    private fun endCapture() {
        run++
        cancelSample?.invoke()
        cancelLimit?.invoke()
        cancelSample = null
        cancelLimit = null
        runCatching { capture?.release() }
        capture = null
        audio.end()
    }

    override fun play() = main.run {
        val recorded = recorderState.value as? RecorderState.Recorded ?: return@run
        stopPlayback()
        val current = ++run
        if (!audio.begin { main.run { if (current == run) stopPlayback() } }) return@run
        try {
            player = platform.play(
                file,
                onDone = { main.run { if (current == run) stopPlayback() } },
                onError = { main.run { if (current == run) playbackFailed() } },
            )
            recorderState.value = recorded.copy(playing = true, playbackFailed = false)
        } catch (_: Exception) {
            playbackFailed()
        }
    }

    private fun playbackFailed() {
        stopPlayback()
        val recorded = recorderState.value as? RecorderState.Recorded ?: return
        recorderState.value = recorded.copy(playbackFailed = true)
    }

    override fun stopPlayback() = main.run {
        // Also releases the focus when starting the player failed.
        if (capture != null) return@run
        run++
        runCatching { player?.stop() }
        player = null
        audio.end()
        val recorded = recorderState.value as? RecorderState.Recorded ?: return@run
        recorderState.value = recorded.copy(playing = false)
    }

    override fun interrupt() = main.run {
        if (capture != null) drop(RecordingProblem.INTERRUPTED) else stopPlayback()
    }

    override fun discard() = main.run {
        abandonCapture()
        stopPlayback()
        file.delete()
        recorderState.value = RecorderState.Empty
    }

    override fun release() = discard()

    companion object {
        private const val FOLDER = "recordings"
        const val MAX_MILLIS = 15_000L
        private const val SAMPLE_MILLIS = 100L

        /** Peak of 32767 below which a take counts as silent. Tune on a phone. */
        const val SILENCE_AMPLITUDE = 1_000

        /** Call at app start: a killed process leaves its recording behind. */
        fun deleteLeftovers(cacheDir: File) {
            runCatching { File(cacheDir, FOLDER).deleteRecursively() }
        }
    }
}
