package app.learnnihongo.core.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCastTest {
    private val woman = VoiceOption("ja-jp-x-htm-local")
    private val woman2 = VoiceOption("ja-jp-x-jab-local")
    private val man = VoiceOption("ja-jp-x-jac-local")
    private val unknown = VoiceOption("ja-local")

    @Test
    fun examSpeakersFollowTheFormat() {
        assertEquals(listOf(VoiceKind.NARRATOR, VoiceKind.WOMAN, VoiceKind.MAN), (0..2).map { VoiceCast.forExam(it).kind })
    }

    @Test
    fun linhMaiAndTanakaKeepTheirOwnVoiceInEveryDialogue() {
        val linh = LineVoice(VoiceKind.WOMAN, 0)
        val mai = LineVoice(VoiceKind.WOMAN, 1)
        val tanaka = LineVoice(VoiceKind.MAN, 0)
        assertEquals(listOf(linh, tanaka), VoiceCast.forDialogue(listOf("Linh", "Tanaka")))
        assertEquals(listOf(mai, linh), VoiceCast.forDialogue(listOf("マイ", "リン")))
        assertEquals(listOf(mai, tanaka), VoiceCast.forDialogue(listOf("Mai", "田中")))
        // Staff never sound like Tanaka.
        assertEquals(listOf(linh, LineVoice(VoiceKind.MAN, 1)), VoiceCast.forDialogue(listOf("Linh", "Nhân viên")))
        // Someone the app does not know takes the kind used less, with a voice no one else has.
        assertEquals(listOf(linh, tanaka), VoiceCast.forDialogue(listOf("Linh", "Hùng")))
        assertEquals(listOf(linh, mai, tanaka, LineVoice(VoiceKind.MAN, 1)), VoiceCast.forDialogue(listOf("Linh", "Mai", "Tanaka", "Hùng")))
    }

    @Test
    fun voiceKindsComeFromFeaturesOrKnownNames() {
        assertEquals(VoiceKind.WOMAN, VoiceCast.kindOf(woman))
        assertEquals(VoiceKind.MAN, VoiceCast.kindOf(man))
        assertEquals(VoiceKind.MAN, VoiceCast.kindOf(VoiceOption("ja-JP-SMTm00")))
        assertEquals(VoiceKind.WOMAN, VoiceCast.kindOf(VoiceOption("x", setOf("female"))))
        assertNull(VoiceCast.kindOf(unknown))
    }

    @Test
    fun picksAnInstalledVoiceOfTheKindOrFallsBackOnPitch() {
        val all = listOf(woman, woman2, man)
        assertEquals(VoicePick("ja-jp-x-htm-local", 1.0f), VoiceCast.pick(all, "ja-jp-x-htm-local", LineVoice(VoiceKind.NARRATOR)))
        assertEquals(VoicePick("ja-jp-x-jac-local", 1.0f), VoiceCast.pick(all, "ja-jp-x-htm-local", LineVoice(VoiceKind.MAN)))
        assertEquals(VoicePick("ja-jp-x-jab-local", 1.0f), VoiceCast.pick(all, "ja-jp-x-htm-local", LineVoice(VoiceKind.WOMAN, 1)))
        val one = VoiceCast.pick(listOf(unknown), "ja-local", LineVoice(VoiceKind.MAN))
        assertEquals("ja-local", one.name)
        assertTrue(one.pitch < 1.0f)
        val second = VoiceCast.pick(listOf(woman, man), "ja-jp-x-htm-local", LineVoice(VoiceKind.WOMAN, 1))
        assertEquals("ja-jp-x-htm-local", second.name)
        assertTrue(second.pitch > 1.0f)
    }
}
