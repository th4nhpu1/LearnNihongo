package app.learnnihongo.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import app.learnnihongo.core.content.WordKanji
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.WordPanel
import app.learnnihongo.ui.components.wordInfo
import app.learnnihongo.ui.detail.DetailActions
import app.learnnihongo.ui.detail.DetailScreen
import app.learnnihongo.ui.detail.DetailState
import app.learnnihongo.ui.detail.wordDetail
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.theme.Palette
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the popup of a conjugated word and S06 of a verb and a な-adjective to build/screens/word-form-<size>/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h832dp-xhdpi")
class WordFormScreenshotTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()

    // The font scale has to be set before the activity starts.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(
        TestRule { base, description ->
            object : org.junit.runners.model.Statement() {
                override fun evaluate() {
                    RuntimeEnvironment.setFontScale(if (description.methodName.endsWith("130")) 1.3f else 1f)
                    base.evaluate()
                }
            }
        },
    ).around(compose)

    private val go = Vocab(
        "v-行く-いく", "行く", "いく", "đi",
        kanji = listOf(WordKanji("行", "い", "hành")), wordClass = WordClass.GODAN,
    )
    private val quiet = Vocab(
        "v-静か-しずか", "静か", "しずか", "yên tĩnh",
        kanji = listOf(WordKanji("静", "しず", "tĩnh")), wordClass = WordClass.NA_ADJECTIVE,
    )
    private val content = Content(emptyList(), listOf(go, quiet), emptyList(), emptyMap())

    @Test
    fun font100() = draw("100")

    @Test
    fun font130() = draw("130")

    private fun draw(size: String) {
        val went = Token("行きました", vocab = go.id, role = "Dạng ました", kana = "いきました")
        val sentence = listOf(Token("日本", kana = "にほん"), Token("へ"), went, Token("。"))
        val shots = listOf<Pair<String, @Composable () -> Unit>>(
            "popup-ikimashita" to {
                Column(
                    Modifier.fillMaxSize().background(Palette.White).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    JapaneseSentence(sentence.map { rubyWord(it, content) })
                    WordPanel(wordInfo(went, content)!!, onClose = {}, onDetail = { _, _ -> })
                }
            },
            "s06-verb" to { DetailScreen(DetailState(wordDetail(content, go)), DetailActions()) },
            "s06-na-adjective" to { DetailScreen(DetailState(wordDetail(content, quiet)), DetailActions()) },
        )
        val out = File("build/screens/word-form-$size").apply {
            deleteRecursively()
            mkdirs()
        }
        var current by mutableStateOf(shots.first())
        compose.setContent { LearnNihongoTheme(reducedMotion = true) { key(current.first) { current.second() } } }
        for (shot in shots) {
            current = shot
            compose.waitForIdle()
            compose.runOnUiThread {
                val view = compose.activity.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, "${shot.first}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
