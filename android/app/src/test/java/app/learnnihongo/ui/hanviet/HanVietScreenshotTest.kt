package app.learnnihongo.ui.hanviet

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.hanviet.HanVietIndex
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.hanviet.parseJouyou
import app.learnnihongo.core.kana.AllKana
import app.learnnihongo.core.kana.KanaDirection
import app.learnnihongo.core.kana.KanaGroup
import app.learnnihongo.core.kana.KanaQuestion
import app.learnnihongo.core.kana.KanaScript
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.kana.KanaActions
import app.learnnihongo.ui.kana.KanaScreen
import app.learnnihongo.ui.kana.KanaState
import app.learnnihongo.ui.study.bundled
import app.learnnihongo.ui.theme.LearnNihongoTheme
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

/** [scroll] moves the screen by that many pixels. */
private class Shot(val name: String, val scroll: Float = 0f, val content: @Composable () -> Unit)

private const val END = 100_000f

/** Draws every state of S11 and the kana refresher to build/screens/hanviet-<size>/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class HanVietScreenshotTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()

    // The font scale has to be set before the activity starts.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(
        TestRule { base, description ->
            object : org.junit.runners.model.Statement() {
                override fun evaluate() {
                    RuntimeEnvironment.setFontScale(if (description.methodName.endsWith("150")) 1.5f else 1f)
                    base.evaluate()
                }
            }
        },
    ).around(compose)

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x100() = draw("384-100")

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun at360x740x150() = draw("360-150")

    private fun draw(folder: String) {
        val shots = hanViet() + kana()
        val out = File("build/screens/hanviet-$folder").apply {
            deleteRecursively()
            mkdirs()
        }
        var current by mutableStateOf<Shot?>(null)
        compose.setContent {
            LearnNihongoTheme(reducedMotion = true) {
                current?.let { shot -> key(shot.name) { shot.content() } }
            }
        }
        for (shot in shots) {
            current = shot
            compose.waitForIdle()
            if (shot.scroll != 0f) {
                // A lazy list only knows how far it goes as it gets there.
                repeat(if (shot.scroll == END) 6 else 1) {
                    compose.onAllNodes(hasScrollAction())[0]
                        .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, shot.scroll) }
                    compose.waitForIdle()
                }
            }
            // Drawn by hand: captureToImage waits for a frame that an unchanged window never gets.
            compose.runOnUiThread {
                val view = compose.activity.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, "${shot.name}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    private fun hanViet(): List<Shot> {
        val assets = ApplicationProvider.getApplicationContext<android.content.Context>().assets
        val jouyou = assets.open("kanjidata/jouyou.tsv").bufferedReader().useLines { parseJouyou(it) }
        val index = HanVietIndex(bundled, jouyou)
        val base = HanVietUi(index.patterns, index.families, index.falseFriends)
        val tabs: @Composable () -> Unit = {
            TabBar(
                listOf(
                    TabItem("Hôm nay", AppIcon.TODAY), TabItem("Lộ trình", AppIcon.PATH), TabItem("Phòng thi", AppIcon.EXAM),
                    TabItem("Hán Việt", AppIcon.HANVIET), TabItem("Cá nhân", AppIcon.USER),
                ),
                3, {}, shadow = false,
            )
        }
        val shots = mutableListOf<Shot>()
        fun shot(name: String, ui: HanVietUi, scroll: Float = 0f, asTab: Boolean = true) {
            shots += Shot(name, scroll) {
                HanVietScreen(
                    ui,
                    HanVietActions(),
                    onBack = if (asTab) null else ({}),
                    bottomBar = if (asTab) tabs else null,
                )
            }
        }
        fun search(name: String, query: String, scroll: Float = 0f) =
            shot(name, base.copy(query = query, result = index.search(query)), scroll)

        SoundPattern.entries.forEachIndexed { i, pattern ->
            val ui = base.copy(open = pattern)
            shot("hv-0${i + 1}-${pattern.name.lowercase()}", ui)
            shot("hv-0${i + 1}-${pattern.name.lowercase()}-scrolled", ui, 700f)
        }
        shot("hv-05-closed", base.copy(open = null))
        val guessing = base.copy(open = SoundPattern.C_CH, guessing = true)
        shot("hv-06-guess", guessing)
        shot("hv-07-guess-one-up", guessing.copy(seen = setOf(index.patterns[1].examples.first().char)))
        shot("hv-08-guess-end", guessing, END)
        shot("hv-09-families", base.copy(tab = HanVietTab.FAMILIES))
        shot("hv-10-families-end", base.copy(tab = HanVietTab.FAMILIES), END)
        shot("hv-11-false-friends", base.copy(tab = HanVietTab.FALSE_FRIENDS))
        shot("hv-12-false-friends-end", base.copy(tab = HanVietTab.FALSE_FRIENDS), END)
        search("hv-13-search-hanviet", "hoc")
        search("hv-14-search-hanviet-end", "hoc", END)
        search("hv-15-search-not-taught", "thạch")
        search("hv-16-search-many", "こう")
        search("hv-17-search-many-end", "こう", END)
        search("hv-18-search-kanji", "先生")
        search("hv-19-search-meaning", "giáo viên")
        search("hv-20-search-nothing", "zzz")
        shot("hv-21-from-a-screen", base, asTab = false)
        shot("hv-22-no-families", base.copy(tab = HanVietTab.FAMILIES, families = emptyList()), asTab = false)
        shot("hv-23-no-false-friends", base.copy(tab = HanVietTab.FALSE_FRIENDS, falseFriends = emptyList()))
        return shots
    }

    private fun kana(): List<Shot> {
        fun of(hiragana: String) = AllKana.first { it.hiragana == hiragana }
        fun question(asked: String, others: String, toRomaji: Boolean) =
            KanaQuestion(of(asked), toRomaji, (others.split(' ') + asked).map(::of))
        val toRomaji = question("し", "さ す ち", true)
        val toKana = question("じ", "ざ ず ぜ", false)
        val combined = question("きゃ", "きゅ しゃ にょ", false)
        val ready = AudioUi()
        val silent = AudioUi(VoiceState.NO_VOICE)
        val shots = mutableListOf<Shot>()
        fun shot(name: String, state: KanaState, scroll: Float = 0f) {
            shots += Shot(name, scroll) { KanaScreen(state, KanaActions()) }
        }
        val setup = KanaState.Setup(KanaScript.HIRAGANA, setOf(KanaGroup.BASIC), KanaDirection.BOTH)
        shot("kana-01-setup", setup)
        shot("kana-02-setup-end", setup, END)
        shot("kana-03-setup-none", setup.copy(script = KanaScript.KATAKANA, groups = emptySet()))
        fun asked(q: KanaQuestion, picked: Int? = null, checked: Boolean = false, audio: AudioUi = ready, script: KanaScript = KanaScript.HIRAGANA) =
            KanaState.Question(script, q, 3, 20, picked, checked, audio)
        shot("kana-04-question", asked(toRomaji))
        shot("kana-05-picked", asked(toRomaji, 1))
        shot("kana-06-right", asked(toRomaji, 3, true))
        shot("kana-07-right-end", asked(toRomaji, 3, true), END)
        shot("kana-08-to-kana", asked(toKana))
        shot("kana-09-wrong-twin", asked(toKana, 0, true))
        shot("kana-10-wrong-twin-end", asked(toKana, 0, true), END)
        shot("kana-11-combined-katakana", asked(combined, script = KanaScript.KATAKANA))
        shot("kana-12-no-voice-end", asked(toRomaji, 0, true, silent), END)
        val missed = listOf("し", "ぢ", "きゃ", "つ", "ぬ", "りょ").map(::of)
        val result = KanaState.Result(KanaScript.HIRAGANA, 14, 20, missed, ready)
        shot("kana-13-result", result)
        shot("kana-14-result-end", result, END)
        shot("kana-15-result-all-right", KanaState.Result(KanaScript.HIRAGANA, 20, 20, emptyList(), ready))
        shot("kana-16-result-no-voice", result.copy(audio = silent))
        return shots
    }
}
