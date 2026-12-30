package app.learnnihongo.ui.lessonimport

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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.path.PathScreen
import app.learnnihongo.ui.path.pathState
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.theme.Palette
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** [scroll] moves the screen by that many pixels; [index] scrolls a lazy list to that item. */
private class Shot(
    val name: String,
    val dialog: Boolean = false,
    val scroll: Float = 0f,
    val index: Int? = null,
    val content: @Composable () -> Unit,
)

private const val END = 100_000f

/** Draws "Nạp bài mới", the path with added lessons and five tabs to build/screens/import-<size>/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class ImportScreenshotTest {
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

    private val world = ImportWorld()

    @After
    fun close() = world.close()

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x100() = draw("384-100")

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun at360x740x150() = draw("360-150")

    private fun draw(folder: String) {
        val shots = importing() + around()
        // A folder of its own: the study screenshot test empties build/screens/<size>.
        val out = File("build/screens/import-$folder").apply {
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
            shot.index?.let {
                compose.onAllNodes(hasScrollAction())[0].performScrollToIndex(it)
                compose.waitForIdle()
            }
            if (shot.scroll != 0f) {
                compose.onAllNodes(hasScrollAction())[0]
                    .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, shot.scroll) }
                compose.waitForIdle()
            }
            // Drawn by hand: captureToImage waits for a frame that an unchanged window never gets.
            val view = compose.runOnUiThread {
                if (shot.dialog) ShadowDialog.getLatestDialog().window!!.decorView else compose.activity.window.decorView
            }
            compose.runOnUiThread {
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, "${shot.name}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    private fun importing(): List<Shot> {
        val shots = mutableListOf<Shot>()
        fun shot(name: String, ui: ImportUi, scroll: Float = 0f, dialog: Boolean = false) {
            shots += Shot(name, dialog, scroll) { ImportScreen(ui, ImportActions()) }
        }
        val model = world.model()
        fun install(number: Int) {
            model.picked(world.source(number))
            model.ui("preview $number") { it.preview?.number == number }
            model.install()
            model.ui("installed $number") { it.installed == number && it.added.size == number - 1 }
        }
        shot("import-01-empty", model.state.value)
        shot("import-02-empty-end", model.state.value, END)
        model.picked(world.source(2))
        val preview = model.ui("preview") { it.preview != null }
        shot("import-03-preview", preview)
        shot("import-04-preview-end", preview, END)
        model.picked(world.source(2).replace("Genki: ", "Genkii "))
        val errors = model.ui("errors") { it.preview?.errors?.isNotEmpty() == true }
        shot("import-05-errors", errors)
        shot("import-06-errors-end", errors, END)
        model.picked(null)
        shot("import-07-unreadable", model.ui("unreadable") { it.problems.isNotEmpty() }.copy(preview = null))
        model.edit("")
        install(2)
        shot("import-08-installed", model.state.value)
        install(3)
        shot("import-09-list-end", model.state.value, END)
        model.askRemove(model.state.value.added.last())
        shot("import-10-remove", model.state.value, dialog = true)
        model.keep()
        model.picked(world.source(2))
        shot("import-11-replace", model.ui("replace") { it.preview?.replaces == true })
        val broken = model.state.value.let { ui ->
            ui.copy(
                text = "", preview = null, installed = null,
                added = listOf(ui.added[0].copy(problems = listOf("LỖI (dòng 4): Không hiểu dòng này."))),
            )
        }
        shot("import-12-broken-end", broken, END)
        return shots
    }

    /** What else changed: the path with added lessons, and the tab bar with all five tabs. */
    private fun around(): List<Shot> {
        // A title the design has no picture for.
        runBlocking {
            world.store.install(world.source(2).replace("Cái này, cái đó", "Đồ vật của tôi"))
        }
        val path = pathState(world.store.combine(world.bundled).content, emptyMap())
        val five = MainTabs + listOf(TabItem("Hán Việt", AppIcon.HANVIET), TabItem("Cá nhân", AppIcon.USER))
        return listOf(
            Shot("path-01", content = { PathScreen(path, {}, {}) }),
            Shot("path-02-end", scroll = END, content = { PathScreen(path, {}, {}) }),
            Shot("tabs-five", content = {
                Column(Modifier.fillMaxSize().background(Palette.GroundPath), Arrangement.Bottom) {
                    listOf(0, 2, 3).forEach { TabBar(five, it, {}, Modifier.padding(top = 24.dp)) }
                }
            }),
        )
    }
}
