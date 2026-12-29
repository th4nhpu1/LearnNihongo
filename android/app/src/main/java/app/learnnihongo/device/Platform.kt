package app.learnnihongo.device

import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

/** The main thread, so that the state machines can be tested with a hand-driven clock. */
interface MainThread {
    /** Runs [block] at once when already on the main thread. */
    fun run(block: () -> Unit)

    /** Returns a function that cancels the call. */
    fun after(millis: Long, block: () -> Unit): () -> Unit
}

class AndroidMainThread : MainThread {
    private val handler = Handler(Looper.getMainLooper())

    override fun run(block: () -> Unit) {
        if (Looper.myLooper() == handler.looper) block() else handler.post(block)
    }

    override fun after(millis: Long, block: () -> Unit): () -> Unit {
        val task = Runnable(block)
        handler.postDelayed(task, millis)
        return { handler.removeCallbacks(task) }
    }
}

/** Audio focus and "headphones unplugged" for as long as the app plays or records. */
interface AudioSession {
    /** False when the phone does not give the focus, for example during a call. */
    fun begin(onInterrupted: () -> Unit): Boolean

    fun end()

    val isVolumeZero: Boolean
}

class AndroidAudioSession(context: Context) : AudioSession {
    private val context = context.applicationContext
    private val audio = this.context.getSystemService(AudioManager::class.java)
    private var request: AudioFocusRequest? = null
    private var noisy: BroadcastReceiver? = null

    override fun begin(onInterrupted: () -> Unit): Boolean {
        end()
        return try {
            val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(SPEECH)
                // Speech that is merely turned down is still missed, so treat ducking as a loss.
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener { change -> if (change < 0) onInterrupted() }
                .build()
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
            request = focus
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) = onInterrupted()
            }
            context.registerReceiver(
                receiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                Context.RECEIVER_NOT_EXPORTED,
            )
            noisy = receiver
            true
        } catch (_: Exception) {
            end()
            false
        }
    }

    override fun end() {
        runCatching { noisy?.let(context::unregisterReceiver) }
        runCatching { request?.let(audio::abandonAudioFocusRequest) }
        noisy = null
        request = null
    }

    override val isVolumeZero: Boolean
        get() = runCatching {
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 || audio.isStreamMute(AudioManager.STREAM_MUSIC)
        }.getOrDefault(false)

    companion object {
        val SPEECH: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}
