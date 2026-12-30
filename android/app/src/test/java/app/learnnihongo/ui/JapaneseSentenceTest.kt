package app.learnnihongo.ui

import android.text.Spanned
import android.text.style.LocaleSpan
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.wrapUnits
import app.learnnihongo.ui.preview.sampleSentence
import app.learnnihongo.ui.theme.LearnNihongoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class JapaneseSentenceTest {
    @get:Rule
    val compose = createComposeRule()

    private val spoken = "私は大学生です。田中さんは先生です。"

    @Test
    fun `punctuation stays with the word before it`() {
        val units = wrapUnits(sampleSentence).map { range -> range.joinToString("") { sampleSentence[it].text } }
        assertEquals(listOf("私", "は", "大学生", "です。", "田中", "さん", "は", "先生", "です。"), units)
    }

    @Test
    fun `a screen reader gets the whole sentence marked as Japanese`() {
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            LearnNihongoTheme { JapaneseSentence(sampleSentence) }
        }
        val node = compose.onNodeWithText(spoken).fetchSemanticsNode()
        val text = node.config[SemanticsProperties.Text].single()
        assertEquals("ja", text.spanStyles.single().item.localeList?.first()?.toLanguageTag())

        // What TalkBack receives from Android.
        compose.runOnIdle {
            val provider: AccessibilityNodeProvider = view.accessibilityNodeProvider
                ?: (view as ViewGroup).getChildAt(0).accessibilityNodeProvider
            val info: AccessibilityNodeInfo = provider.createAccessibilityNodeInfo(node.id)!!
            val spanned = info.text as Spanned
            val spans = spanned.getSpans(0, spanned.length, LocaleSpan::class.java)
            assertTrue("no Japanese LocaleSpan", spans.any { it.locale?.language == "ja" })
            assertEquals(spoken, spanned.toString())
        }
    }

    @Test
    fun `the reading can be shown without touching single words`() {
        compose.setContent { LearnNihongoTheme { JapaneseSentence(sampleSentence) } }
        fun label() = compose.onNodeWithText(spoken).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].single()
        assertEquals("Hiện cách đọc", label().label)
        compose.runOnIdle { label().action() }
        compose.waitForIdle()
        assertEquals("Ẩn cách đọc", label().label)
    }
}
