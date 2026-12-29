package app.learnnihongo.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import app.learnnihongo.core.lesson.LessonPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update

/** What cannot be done on this phone right now, for LessonShape.of(unavailable = ...). */
interface Availability {
    val unavailable: Flow<Set<LessonPart>>

    /** Call on return to the app: the microphone permission may have changed in the system settings. */
    fun refresh()
}

/**
 * Nghe is impossible without a Japanese voice. While the voice is still being looked for, or has
 * merely failed once, it is not excused, because completing a lesson cannot be taken back.
 * Nói is impossible only after the microphone was refused: recording works without recognition.
 */
fun unavailableParts(voice: VoiceState, microphoneGranted: Boolean, microphoneRefused: Boolean): Set<LessonPart> =
    buildSet {
        if (voice == VoiceState.NO_VOICE || voice == VoiceState.FAILED) add(LessonPart.LISTENING)
        if (!microphoneGranted && microphoneRefused) add(LessonPart.SPEAKING)
    }

class DeviceAvailability(
    voice: Flow<VoiceState>,
    /** Saved by the screen that asked for the permission and was refused. */
    microphoneRefused: Flow<Boolean>,
    private val microphoneGranted: () -> Boolean,
) : Availability {
    private val refreshes = MutableStateFlow(0)

    override val unavailable: Flow<Set<LessonPart>> =
        combine(voice, microphoneRefused, refreshes) { state, refused, _ ->
            unavailableParts(state, runCatching(microphoneGranted).getOrDefault(false), refused)
        }.distinctUntilChanged()

    override fun refresh() = refreshes.update { it + 1 }

    companion object {
        fun microphoneGranted(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
}
