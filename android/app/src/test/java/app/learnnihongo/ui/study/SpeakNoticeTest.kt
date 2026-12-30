package app.learnnihongo.ui.study

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.RecorderState
import app.learnnihongo.device.RecordingProblem
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.speak.SpeakActions
import app.learnnihongo.ui.speak.SpeakScreen
import app.learnnihongo.ui.speak.SpeakUi
import app.learnnihongo.ui.theme.LearnNihongoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h640dp-xhdpi")
class SpeakNoticeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Without a voice and without the pack the screen is at its longest. */
    @Test
    fun `why a take was thrown away comes into view`() {
        var ui by mutableStateOf(
            SpeakUi(
                index = 0,
                total = 5,
                voice = VoiceState.NO_VOICE,
                status = RecognizerStatus.PACK_MISSING,
            ),
        )
        compose.setContent { LearnNihongoTheme(reducedMotion = true) { SpeakScreen(ui, SpeakActions()) } }
        compose.waitForIdle()
        ui = ui.copy(recorder = RecorderState.Discarded(RecordingProblem.SILENT))
        compose.waitForIdle()
        compose.onNodeWithText("Không thu được tiếng. Ghi lại.").assertIsDisplayed()
    }
}
