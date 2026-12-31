package app.learnnihongo.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.path.PathScreen
import app.learnnihongo.ui.path.pathState
import app.learnnihongo.ui.setup.SetupScreen
import app.learnnihongo.ui.setup.SetupState
import app.learnnihongo.ui.theme.LearnNihongoTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every state of the new screens into build/screens, at the three sizes checked by eye. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest(private val variant: String, private val width: Int, private val height: Int, private val font: Float) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = listOf(
            arrayOf("384x832-1.0", 384, 832, 1.0f),
            arrayOf("384x832-1.3", 384, 832, 1.3f),
            arrayOf("360x740-1.5", 360, 740, 1.5f),
        )
    }

    @get:Rule(order = 0)
    val size = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers("w${width}dp-h${height}dp-xhdpi")
            RuntimeEnvironment.setFontScale(font)
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val opened = mutableListOf<StudyFixture>()

    @After
    fun close() = opened.forEach { it.close() }

    private fun fixture(voice: VoiceState = VoiceState.READY) = StudyFixture(voice).also(opened::add)

    private var content: (@Composable () -> Unit)? by androidx.compose.runtime.mutableStateOf(null)
    private var generation by androidx.compose.runtime.mutableIntStateOf(0)
    private var started = false

    private fun show(screen: @Composable () -> Unit) {
        content = screen
        generation++
        if (!started) {
            started = true
            compose.setContent { androidx.compose.runtime.key(generation) { Fresh { content?.invoke() } } }
        }
        compose.waitForIdle()
    }

    private fun harness(route: String, f: StudyFixture = fixture()) = show { StudyHarness(f, route) }

    private fun await(text: String) = compose.waitUntil(5_000) {
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(text: String) {
        await(text)
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        // Drawn in software: captureToImage waits for a frame that Robolectric never delivers.
        val view = compose.activity.window.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(android.graphics.Canvas(image)) }
        val dir = File("build/screens/$variant").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun bottom(name: String) {
        repeat(6) {
            // Along the edge: a touch in the writing box draws and does not scroll.
            compose.onNode(hasTestTag("content")).performTouchInput { swipe(Offset(8f, height - 1f), Offset(8f, 0f)) }
            compose.waitForIdle()
        }
        shot(name)
    }

    private val kanji = Routes.part(LessonPart.KANJI, "l01")
    private val vocab = Routes.part(LessonPart.VOCABULARY, "l01")
    private val grammar = Routes.part(LessonPart.GRAMMAR, "l01")
    private val exercise = Routes.part(LessonPart.EXERCISES, "l01")

    @Test
    fun words() {
        harness(kanji)
        await("Danh sách từ")
        shot("s15-1-kanji")
        compose.onNodeWithText("Hiện cách đọc").performClick()
        shot("s15-2-kanji-readings")
        tap("Đánh dấu đã học")
        await("Kanji đã học")
        shot("s15-3-kanji-learned")
        harness(vocab)
        await("Danh sách từ")
        shot("s15-4-vocab")
        compose.onNodeWithText("Hiện cách đọc").performClick()
        shot("s15-5-vocab-readings")
        bottom("s15-6-vocab-end")
        harness(vocab, fixture(VoiceState.NO_VOICE))
        await("Danh sách từ")
        shot("s15-7-no-voice")
    }

    @Test
    fun grammar() {
        harness(grammar)
        await("1/5")
        shot("s05-1-first")
        bottom("s05-2-first-end")
        tap("Tiếp tục")
        await("2/5")
        tap("Tiếp tục")
        await("3/5")
        shot("s05-3-third")
        tap("Tiếp tục")
        tap("Tiếp tục")
        await("5/5")
        shot("s05-4-last")
        harness(Routes.grammarPoint("l01", "g-mo"), fixture(VoiceState.NO_VOICE))
        await("4/5")
        shot("s05-5-lookup-no-voice")
    }

    @Test
    fun detail() {
        harness(Routes.word("l01", "v-sensei"))
        await("giáo viên")
        shot("s06-1-false-friend")
        bottom("s06-2-false-friend-end")
        harness(Routes.word("l01", "v-gakusei"))
        tap("Thêm vào thẻ ôn")
        await("Đã thêm vào thẻ ôn")
        shot("s06-3-added")
        harness(Routes.word("l01", "v-betonamujin"))
        await("người Việt Nam")
        shot("s06-4-mixed")
        harness(Routes.word("l01", "v-douzoyoroshiku"))
        await("giúp đỡ")
        shot("s06-5-kana")
        harness(Routes.word("l01", "v-daigakusei"), fixture(VoiceState.NO_VOICE))
        await("sinh viên đại học")
        shot("s06-6-long-no-voice")
        bottom("s06-7-long-end")
        harness(Routes.word("l01", "k-先"))
        await("trước")
        shot("s06-8-kanji")
        bottom("s06-9-kanji-end")
    }

    /** A saved set with the first [answered] questions done, then carried on. */
    private fun exerciseAt(answered: Int, wrong: Set<Int> = emptySet()) {
        val f = fixture()
        val all = f.content.lesson("l01")!!.exercises
        val questions = all.map { ExerciseQuestion(it.id, it.grammar) }
        runBlocking {
            f.study.resumeOrStartExercise("l01", questions)
            all.take(answered).forEachIndexed { i, q ->
                f.study.answerExercise("l01", q.id, false, i !in wrong, LessonShape.of(true))
            }
        }
        harness(exercise, f)
        if (answered > 0) {
            tap("Làm tiếp")
            await("Kiểm tra")
        }
    }

    @Test
    fun exerciseParticle() {
        exerciseAt(0)
        await("Điền trợ từ")
        shot("s09-1-particle")
        compose.onNodeWithText("も").performScrollTo().performClick()
        shot("s09-2-particle-selected")
        tap("Kiểm tra")
        await("Chưa đúng")
        shot("s09-3-particle-wrong")
        exerciseAt(0)
        await("Điền trợ từ")
        compose.onNodeWithText("は").performScrollTo().performClick()
        tap("Kiểm tra")
        await("Đúng")
        shot("s09-4-particle-correct")
    }

    private fun place(tiles: List<String>) = tiles.forEach { text ->
        compose.onAllNodes(hasText(text, substring = true) and androidx.compose.ui.test.hasClickAction())[0]
            .performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun exerciseOrder() {
        exerciseAt(1)
        await("Sắp xếp câu")
        shot("s09-5-order")
        val order = fixture().content.lesson("l01")!!.exercises[1] as OrderExercise
        val wrong = order.answers.first().reversed().map { order.tiles[it].t }
        place(wrong.take(2))
        shot("s09-6-order-partial")
        exerciseAt(1)
        await("Sắp xếp câu")
        // Tapped in the bank order, which is not an accepted one.
        order.tiles.indices.forEach { i ->
            compose.onAllNodes(
                hasText(order.tiles[i].t, substring = true) and androidx.compose.ui.test.SemanticsMatcher("can be added") {
                    it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label == "Thêm vào câu"
                },
            )[0].performScrollTo().performClick()
            compose.waitForIdle()
        }
        tap("Kiểm tra")
        await("Chưa đúng")
        shot("s09-7-order-wrong")
    }

    @Test
    fun exerciseChoice() {
        val options = androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Selected)
        exerciseAt(4)
        await("Chọn câu đúng")
        shot("s09-8-choice")
        compose.onAllNodes(options)[0].performScrollTo().performClick()
        shot("s09-9-choice-selected")
        tap("Kiểm tra")
        await("Chưa đúng")
        shot("s09-10-choice-wrong")
        bottom("s09-11-choice-wrong-end")
    }

    @Test
    fun exerciseEnds() {
        val f = fixture()
        val all = f.content.lesson("l01")!!.exercises
        runBlocking {
            f.study.resumeOrStartExercise("l01", all.map { ExerciseQuestion(it.id, it.grammar) })
            all.take(3).forEach { f.study.answerExercise("l01", it.id, false, true, LessonShape.of(true)) }
        }
        harness(exercise, f)
        await("Đang làm dở")
        shot("s09-12-resume")
        listOf("s09-13-result-passed" to 1, "s09-14-result-failed" to 7).forEach { (name, misses) ->
            // All but the last answer saved; the screen gives the last one.
            val wrong = (0 until misses).toSet()
            val g = fixture()
            runBlocking {
                g.study.resumeOrStartExercise("l01", all.map { ExerciseQuestion(it.id, it.grammar) })
                all.forEachIndexed { i, q -> g.study.answerExercise("l01", q.id, false, i !in wrong, LessonShape.of(true)) }
                all.filterIndexed { i, _ -> i in wrong }.dropLast(1)
                    .forEach { g.study.answerExercise("l01", it.id, true, true, LessonShape.of(true)) }
            }
            val last = all[misses - 1]
            harness(exercise, g)
            tap("Làm tiếp")
            await("Kiểm tra")
            last.answer(right = true).forEach { index ->
                when (last) {
                    is OrderExercise -> place(listOf(last.tiles[index].t))
                    is app.learnnihongo.core.content.ParticleExercise ->
                        compose.onNodeWithText(last.options[index]).performScrollTo().performClick()
                    is app.learnnihongo.core.content.ChoiceExercise -> compose.onAllNodes(
                        androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Selected),
                    )[index].performScrollTo().performClick()
                }
            }
            tap("Kiểm tra")
            tap("Tiếp tục")
            await("Kết quả")
            shot(name)
        }
    }

    @Test
    fun setup() {
        fun setup(name: String, state: SetupState) {
            show { LearnNihongoTheme(reducedMotion = true) { SetupScreen(state, app.learnnihongo.ui.setup.SetupActions()) } }
            shot(name)
        }
        setup("s01-1-ready", SetupState(VoiceState.READY, pack = RecognizerStatus.READY))
        setup("s01-2-missing", SetupState(VoiceState.NO_VOICE, pack = RecognizerStatus.PACK_MISSING))
        bottom("s01-3-missing-end")
        setup("s01-4-checking", SetupState(VoiceState.CHECKING, pack = RecognizerStatus.DOWNLOADING,
            download = app.learnnihongo.device.Download(40)))
        setup("s01-5-failed", SetupState(VoiceState.FAILED, pack = RecognizerStatus.UNSUPPORTED, first = false))
        bottom("s01-6-failed-end")
    }

    @Test
    fun sourcesAndPath() {
        harness(Routes.SOURCES)
        await("Nguồn dữ liệu")
        shot("x-1-sources")
        bottom("x-2-sources-end")
        val f = fixture()
        show { LearnNihongoTheme(reducedMotion = true) { PathScreen(pathState(f.content, emptyMap()), {}, {}) } }
        repeat(4) {
            compose.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.1f) }
            compose.waitForIdle()
        }
        shot("x-3-path-end")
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
