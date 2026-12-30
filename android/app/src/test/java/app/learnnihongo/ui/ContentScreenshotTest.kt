package app.learnnihongo.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.hanviet.HanVietIndex
import app.learnnihongo.core.hanviet.parseJouyou
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.ui.exercise.Answer
import app.learnnihongo.ui.exercise.ExerciseActions
import app.learnnihongo.ui.exercise.ExerciseScreen
import app.learnnihongo.ui.exercise.ExerciseState
import app.learnnihongo.ui.hanviet.HanVietActions
import app.learnnihongo.ui.hanviet.HanVietScreen
import app.learnnihongo.ui.hanviet.HanVietTab
import app.learnnihongo.ui.hanviet.HanVietUi
import app.learnnihongo.ui.lesson.LessonScreen
import app.learnnihongo.ui.lesson.lessonState
import app.learnnihongo.ui.path.PathScreen
import app.learnnihongo.ui.path.pathState
import app.learnnihongo.ui.reading.ReadingActions
import app.learnnihongo.ui.reading.ReadingScreen
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.study.StudyWorld
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.theme.LearnNihongoTheme
import java.io.File
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screens filled with the longest of the bundled lessons, drawn into build/screens/real/ to be looked at. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h832dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContentScreenshotTest(private val percent: Int) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun sizes(): List<Array<Any>> = listOf(arrayOf<Any>(100), arrayOf<Any>(130))
    }

    @get:Rule(order = 0)
    val size = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setFontScale(percent / 100f)
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<StudyFixture>()

    @After
    fun close() = opened.forEach { it.close() }

    private fun fixture() = StudyFixture().also(opened::add)

    private var content: (@Composable () -> Unit)? by mutableStateOf(null)
    private var generation by mutableIntStateOf(0)
    private var started = false

    private fun show(screen: @Composable () -> Unit) {
        content = screen
        generation++
        if (!started) {
            started = true
            compose.setContent { key(generation) { Fresh { content?.invoke() } } }
        }
        compose.waitForIdle()
    }

    private fun await(what: () -> Boolean) = compose.waitUntil(10_000, what)

    private fun scroll(pixels: Float) {
        // A lazy list only knows how far it goes as it gets there.
        repeat(if (kotlin.math.abs(pixels) > 50_000f) 6 else 1) {
            compose.onAllNodes(hasScrollAction())[0].performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, pixels) }
            compose.waitForIdle()
        }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        val dir = File("build/screens/real").apply { mkdirs() }
        File(dir, "$name-$percent.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The screen a route opens, once it has drawn more than its empty start. */
    private fun open(route: String, f: StudyFixture = fixture()) {
        show { StudyHarness(f, route) }
        await { compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The top, then one page further each time, then the end. */
    private fun pages(name: String, middle: Int = 0) {
        shot("$name-1")
        repeat(middle) {
            scroll(1200f)
            shot("$name-${it + 2}")
        }
        scroll(100_000f)
        shot("$name-end")
    }

    private fun themed(screen: @Composable () -> Unit) = show { LearnNihongoTheme(reducedMotion = true) { screen() } }

    @Test
    fun path() {
        val f = fixture()
        themed { PathScreen(pathState(f.content, emptyMap()), {}, {}) }
        shot("s03-path-1-top")
        scroll(1700f)
        shot("s03-path-2-middle")
        scroll(100_000f)
        shot("s03-path-3-bottom")
    }

    @Test
    fun lessons() {
        val f = fixture()
        for (id in listOf("l04", "l12")) {
            themed { LessonScreen(lessonState(f.content, id, emptyMap())!!, {}, {}) }
            pages("s04-$id")
        }
    }

    @Test
    fun words() {
        for (id in listOf("l04", "l12")) {
            open(Routes.part(LessonPart.VOCABULARY, id))
            pages("s15-$id-vocab", middle = 1)
            open(Routes.part(LessonPart.KANJI, id))
            pages("s15-$id-kanji", middle = 1)
        }
    }

    @Test
    fun grammar() {
        val f = fixture()
        for (id in listOf("l05", "l09", "l13")) {
            f.content.lesson(id)!!.grammar.forEachIndexed { i, point ->
                open(Routes.grammarPoint(id, point.id))
                pages("s05-$id-${i + 1}${if (point.extension) "-mo-rong" else ""}")
            }
        }
    }

    private fun length(exercise: Exercise): Int = when (exercise) {
        is ParticleExercise -> exercise.ja.spokenText().length * 2 + exercise.vi.length
        is OrderExercise -> exercise.tiles.spokenText().length * 2 + exercise.tiles.size * 3
        is ChoiceExercise -> exercise.options.sumOf { it.spokenText().length }
    }

    @Test
    fun exercises() {
        val content = fixture().content
        val all = content.lessons.flatMap { lesson -> lesson.exercises.map { lesson.id to it } }
        val blanks = all.filter { it.second is ParticleExercise }
        fun longest(exercise: Pair<String, Exercise>) = (exercise.second as ParticleExercise).options.maxOf { it.length }
        listOf(
            "dien" to blanks,
            // The longest options there are, and the shortest that are whole words.
            "dien-dai" to blanks.filter { longest(it) == blanks.maxOf(::longest) },
            "dien-ngan" to blanks.filter { longest(it) == blanks.map(::longest).filter { n -> n > 1 }.minOrNull() },
            "xep" to all.filter { it.second is OrderExercise },
            "chon" to all.filter { it.second is ChoiceExercise },
        ).forEach { (name, some) ->
            val (id, exercise) = some.maxBy { length(it.second) }
            // Unanswered, then a wrong answer checked, which adds the feedback.
            val wrong = when (exercise) {
                is OrderExercise -> exercise.tiles.indices.reversed().toList()
                is ParticleExercise -> listOf(exercise.options.indexOfFirst { it !in exercise.answers })
                is ChoiceExercise -> listOf(exercise.options.indices.first { it !in exercise.answers })
            }
            for ((suffix, answer) in listOf("open" to Answer(), "checked" to Answer(wrong, checked = true))) {
                val state = ExerciseState.Question(
                    exercise, 1, 12, false,
                    words = when (exercise) {
                        is ParticleExercise -> exercise.ja.map { rubyWord(it, content) }
                        is OrderExercise -> exercise.tiles.map { rubyWord(it, content) }
                        is ChoiceExercise -> emptyList()
                    },
                    sentences = (exercise as? ChoiceExercise)?.options?.map { o -> o.map { rubyWord(it, content) } }.orEmpty(),
                    solution = (exercise as? OrderExercise)?.let { o -> o.answers.first().map { o.tiles[it] }.spokenText() }.orEmpty(),
                    answer = answer,
                    alwaysFurigana = true,
                )
                themed { ExerciseScreen(state, ExerciseActions()) }
                pages("s09-$name-$id-$suffix")
                if (answer.checked) {
                    // Checking scrolls to the feedback; the filled blank is at the top.
                    scroll(-100_000f)
                    shot("s09-$name-$id-$suffix-top")
                }
            }
        }
    }

    @Test
    fun reading() {
        val world = StudyWorld()
        val model = ReadingViewModel(world.content, world.study, FakeAvailability(), world.settings, SavedStateHandle(), "l12")
            .also { world.observe(it.state) }
        val ui = model.state.await("reading") { it != null }!!
        themed { ReadingScreen(ui, ReadingActions()) }
        pages("s13-l12", middle = 1)
        world.close()
    }

    @Test
    fun hanViet() {
        val f = fixture()
        val jouyou = File("src/main/assets/kanjidata/jouyou.tsv").bufferedReader().useLines { parseJouyou(it) }
        val index = HanVietIndex(f.content, jouyou)
        val ui = HanVietUi(index.patterns, index.families, index.falseFriends, tab = HanVietTab.FAMILIES)
        themed { HanVietScreen(ui, HanVietActions()) }
        pages("s11-families", middle = 2)
    }
}

/** A new start for each state: nothing remembered from the screen before. */
@Composable
private fun Fresh(content: @Composable () -> Unit) {
    val owner = androidx.compose.runtime.remember {
        object : androidx.lifecycle.ViewModelStoreOwner {
            override val viewModelStore = androidx.lifecycle.ViewModelStore()
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides owner,
        content = content,
    )
}
