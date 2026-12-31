package app.learnnihongo.device

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import app.learnnihongo.R

/** The short sounds that answer a tap. The exam room plays none of them. */
enum class Sfx { CORRECT, WRONG, NEXT, FINISH }

interface SoundEffects {
    /** The switch on Cá nhân. While false, [play] does nothing. */
    var enabled: Boolean

    fun play(sfx: Sfx)

    /** For screens and tests that have no sound. */
    object Silent : SoundEffects {
        override var enabled: Boolean = false

        override fun play(sfx: Sfx) = Unit
    }
}

/**
 * The files in res/raw, made by tools/make_sounds.py, on the media volume. It takes no audio focus, so
 * music from another app keeps playing.
 */
class AndroidSoundEffects(context: Context) : SoundEffects {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    // Loading takes a moment, so it happens when the app starts and not on the first answer.
    private val ids: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(context, resource(it), 1) }

    override var enabled: Boolean = true

    override fun play(sfx: Sfx) {
        // A sound that has not loaded yet is left out; there is nothing to tell the learner.
        if (enabled) pool.play(ids.getValue(sfx), 1f, 1f, 1, 0, 1f)
    }

    private fun resource(sfx: Sfx) = when (sfx) {
        Sfx.CORRECT -> R.raw.sfx_correct
        Sfx.WRONG -> R.raw.sfx_wrong
        Sfx.NEXT -> R.raw.sfx_next
        Sfx.FINISH -> R.raw.sfx_finish
    }
}
