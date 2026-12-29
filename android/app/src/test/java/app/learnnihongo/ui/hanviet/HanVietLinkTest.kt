package app.learnnihongo.ui.hanviet

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import app.learnnihongo.core.hanviet.HanVietIndex
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.ui.study.bundled
import app.learnnihongo.ui.theme.LearnNihongoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** S11 opened from a link on S06. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h832dp-xhdpi")
class HanVietLinkTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the way back stays in sight when the link opens a pattern further down`() {
        val patterns = HanVietIndex(bundled, emptyList()).patterns
        compose.setContent {
            LearnNihongoTheme(reducedMotion = true) {
                HanVietScreen(
                    HanVietUi(patterns = patterns, open = SoundPattern.NG_NH),
                    HanVietActions(),
                    onBack = {},
                    showFirst = SoundPattern.NG_NH,
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Quay lại").assertIsDisplayed()
    }
}
