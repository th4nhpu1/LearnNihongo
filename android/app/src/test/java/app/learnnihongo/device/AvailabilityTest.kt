package app.learnnihongo.device

import app.learnnihongo.core.lesson.LessonPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AvailabilityTest {
    @Test
    fun onlyAMissingVoiceAndARefusedMicrophoneExcuseAPart() = runBlocking {
        val voice = MutableStateFlow(VoiceState.CHECKING)
        val refused = MutableStateFlow(false)
        var granted = false
        val availability = DeviceAvailability(voice, refused) { granted }
        suspend fun now() = availability.unavailable.first()

        assertEquals(emptySet<LessonPart>(), now())
        voice.value = VoiceState.NO_VOICE
        refused.value = true
        assertEquals(setOf(LessonPart.LISTENING, LessonPart.SPEAKING), now())
        granted = true // turned on in the system settings
        availability.refresh()
        voice.value = VoiceState.READY
        assertEquals(emptySet<LessonPart>(), now())
    }
}
