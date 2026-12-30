package app.learnnihongo.device

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private class TestMicrophone : RecorderPlatform {
    var permission = true
    var level = 5_000
    var stopFails = false
    var playFails = false
    var released = 0
    var time = 0L
    var onDone: (() -> Unit)? = null
    var playerStopped = false
    lateinit var file: File

    override fun hasPermission() = permission
    override fun now() = time

    override fun record(file: File, onError: () -> Unit): Capture {
        this.file = file
        file.writeText("audio")
        return object : Capture {
            override fun amplitude() = level
            override fun stop() {
                if (stopFails) error("nothing recorded")
            }

            override fun release() {
                released++
            }
        }
    }

    override fun play(file: File, onDone: () -> Unit, onError: () -> Unit): Player {
        if (playFails) error("broken file")
        this.onDone = onDone
        return object : Player {
            override fun stop() {
                playerStopped = true
            }
        }
    }
}

class DeviceRecorderTest {
    @get:Rule
    val cache = TemporaryFolder()

    private val main = TestMain()
    private val audio = TestAudio()
    private val microphone = TestMicrophone()
    private val recorder by lazy { DeviceRecorder(cache.root, microphone, audio, main) }

    private fun take(millis: Long = 2_000) {
        recorder.start()
        microphone.time += millis
        main.advance(millis)
        recorder.stop()
    }

    @Test
    fun recordsAndPlaysBack() {
        take()
        assertEquals(RecorderState.Recorded(2_000), recorder.state.value)
        assertFalse(audio.active)

        recorder.play()
        assertEquals(RecorderState.Recorded(2_000, playing = true), recorder.state.value)
        microphone.onDone!!()

        assertEquals(RecorderState.Recorded(2_000), recorder.state.value)
        assertTrue(microphone.playerStopped)
        assertFalse(audio.active)
    }

    @Test
    fun stopsByItselfAfterFifteenSeconds() {
        recorder.start()
        assertEquals(RecorderState.Recording, recorder.state.value)
        microphone.time = 15_000
        main.advance(15_000)

        assertEquals(RecorderState.Recorded(15_000), recorder.state.value)
        assertEquals(1, microphone.released)
    }

    @Test
    fun aSilentOrFailedTakeIsDeleted() {
        microphone.level = 200
        take()
        assertEquals(RecorderState.Discarded(RecordingProblem.SILENT), recorder.state.value)
        assertFalse(microphone.file.exists())

        microphone.level = 5_000
        microphone.stopFails = true
        take()
        assertEquals(RecorderState.Discarded(RecordingProblem.FAILED), recorder.state.value)
        assertFalse(microphone.file.exists())
    }

    @Test
    fun withoutPermissionOrFocusNothingIsRecorded() {
        microphone.permission = false
        recorder.start()
        assertEquals(RecorderState.Discarded(RecordingProblem.NO_PERMISSION), recorder.state.value)

        microphone.permission = true
        audio.granted = false
        recorder.start()
        assertEquals(RecorderState.Discarded(RecordingProblem.INTERRUPTED), recorder.state.value)
    }

    @Test
    fun anInterruptionDropsTheTakeButKeepsAFinishedOne() {
        recorder.start()
        audio.interrupt()
        assertEquals(RecorderState.Discarded(RecordingProblem.INTERRUPTED), recorder.state.value)
        assertFalse(microphone.file.exists())

        take()
        recorder.play()
        recorder.interrupt()
        assertEquals(RecorderState.Recorded(2_000), recorder.state.value)
        assertTrue(microphone.file.exists())
    }

    @Test
    fun playbackFailureKeepsTheTake() {
        take()
        microphone.playFails = true
        recorder.play()
        assertEquals(RecorderState.Recorded(2_000, playbackFailed = true), recorder.state.value)
    }

    @Test
    fun leavingDeletesTheRecordingAndSoDoesTheNextStart() {
        take()
        recorder.release()
        assertEquals(RecorderState.Empty, recorder.state.value)
        assertFalse(microphone.file.exists())

        recorder.start() // the process dies while recording
        assertTrue(microphone.file.exists())
        DeviceRecorder.deleteLeftovers(cache.root)
        assertFalse(microphone.file.exists())
    }
}
