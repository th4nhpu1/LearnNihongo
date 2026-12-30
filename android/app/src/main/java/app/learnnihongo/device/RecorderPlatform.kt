package app.learnnihongo.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File

/** One recording being made. Methods may throw. */
interface Capture {
    /** Loudest sample since the last call, 0 to 32767. */
    fun amplitude(): Int
    fun stop()
    fun release()
}

interface Player {
    fun stop()
}

interface RecorderPlatform {
    fun hasPermission(): Boolean

    /** [onError] may be called later, on any thread. */
    fun record(file: File, onError: () -> Unit): Capture
    fun play(file: File, onDone: () -> Unit, onError: () -> Unit): Player
    fun now(): Long
}

class AndroidRecorderPlatform(context: Context) : RecorderPlatform {
    private val context = context.applicationContext

    override fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun now(): Long = android.os.SystemClock.elapsedRealtime()

    override fun record(file: File, onError: () -> Unit): Capture {
        val recorder = MediaRecorder(context)
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(44_100)
            recorder.setAudioEncodingBitRate(96_000)
            recorder.setOutputFile(file)
            recorder.setOnErrorListener { _, _, _ -> onError() }
            recorder.prepare()
            recorder.start()
        } catch (e: Exception) {
            recorder.release()
            throw e
        }
        return object : Capture {
            override fun amplitude() = recorder.maxAmplitude
            override fun stop() = recorder.stop()
            override fun release() = recorder.release()
        }
    }

    override fun play(file: File, onDone: () -> Unit, onError: () -> Unit): Player {
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(AndroidAudioSession.SPEECH)
            player.setDataSource(file.path)
            player.setOnCompletionListener { onDone() }
            player.setOnErrorListener { _, _, _ ->
                onError()
                true
            }
            player.prepare()
            player.start()
        } catch (e: Exception) {
            player.release()
            throw e
        }
        return object : Player {
            override fun stop() = player.release()
        }
    }
}
