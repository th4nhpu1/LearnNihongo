package app.learnnihongo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.LastOpened
import app.learnnihongo.device.FakeSoundEffects
import app.learnnihongo.device.Sfx
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.write.WriteActions
import app.learnnihongo.ui.write.WriteScreen
import app.learnnihongo.ui.write.WriteUi
import app.learnnihongo.ui.write.WriteViewModel
import app.learnnihongo.ui.write.lessonCharacters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Tracing on the kanji's page, writing from memory in the practice, and what each one counts for. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, qualifiers = "w360dp-h740dp-xhdpi")
class WritingFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val f = StudyFixture()
    private val sfx = FakeSoundEffects()

    @After
    fun close() = f.close()

    private val characters = lessonCharacters(f.content, "l01")

    private fun strokes(char: String): List<List<Point>> =
        f.content.strokes.getValue(char).map { KanjiVgPath.parse(it).points }

    private fun model(char: String? = null, traceOnly: Boolean = false, handle: SavedStateHandle = SavedStateHandle()) =
        WriteViewModel(f.repository, f.study, f.availability, handle, "l01", char, sfx, traceOnly)

    private fun WriteViewModel.ui(ready: (WriteUi) -> Boolean = { true }): WriteUi =
        awaitReady(state) { it != null && ready(it) }!!

    private fun results(char: String) = runBlocking { f.study.writingResults(char).first() }

    private fun written() = runBlocking { f.study.writtenCharacters.first() }

    private fun writingDone() = runBlocking { f.study.lessons.first()["l01"]?.part(LessonPart.WRITING)?.done == true }

    // The view model

    @Test
    fun `the practice is from memory and cannot be switched to tracing`() {
        // Also after an update, when the app saved the other mode earlier.
        val model = model(handle = SavedStateHandle(mapOf("memory" to false)))
        assertEquals(WritingMode.MEMORY, model.ui().practice.mode)
        model.mode(WritingMode.TRACE)
        assertEquals(WritingMode.MEMORY, model.ui().practice.mode)
        model.restart()
        assertEquals(WritingMode.MEMORY, model.ui().practice.mode)
    }

    @Test
    fun `a single character is traced first and can be switched`() {
        val model = model("人")
        assertEquals(WritingMode.TRACE, model.ui().practice.mode)
        model.mode(WritingMode.MEMORY)
        assertEquals(WritingMode.MEMORY, model.ui().practice.mode)
    }

    @Test
    fun `tracing every kanji is saved but is not the practice`() {
        characters.forEach { char ->
            val model = model(char, traceOnly = true)
            model.ui()
            strokes(char).forEach(model::draw)
            awaitUntil("$char saved") { results(char).isNotEmpty() }
            assertEquals(WritingMode.TRACE, results(char).single().mode)
        }
        assertEquals(emptySet<String>(), written())
        assertFalse(writingDone())
        // The practice still starts at the first kanji.
        assertEquals(0, model().ui().index)
    }

    @Test
    fun `the practice resumes at the first kanji not yet written from memory`() {
        val model = model()
        model.ui()
        strokes(characters[0]).forEach(model::draw)
        awaitUntil("saved") { written() == setOf(characters[0]) }
        assertEquals(1, model().ui().index)
    }

    @Test
    fun `the box on the kanji page leaves the continue pointer alone`() {
        val before = LastOpened("l01", LessonPart.GRAMMAR, 2)
        runBlocking { f.study.setLastOpened(before) }
        val model = model("人", traceOnly = true)
        model.ui()
        strokes("人").forEach(model::draw)
        awaitUntil("saved") { results("人").isNotEmpty() }
        assertEquals(before, runBlocking { f.study.lastOpened.first() })
    }

    @Test
    fun `each step has its sound and the last kanji ends the practice`() {
        val model = model()
        characters.forEachIndexed { index, char ->
            model.ui { it.char == char }
            sfx.played.clear()
            model.draw(strokes(char)[0].reversed())
            assertEquals(char, listOf(Sfx.WRONG), sfx.played.toList())
            model.touch()
            assertNull(model.ui().rejected)
            sfx.played.clear()
            strokes(char).forEach(model::draw)
            val last = index == characters.lastIndex
            assertEquals(char, listOf(if (last) Sfx.FINISH else Sfx.CORRECT), sfx.played.toList())
            sfx.played.clear()
            model.next()
            assertEquals(char, if (last) emptyList<Sfx>() else listOf(Sfx.NEXT), sfx.played.toList())
        }
        awaitUntil("part done") { writingDone() }
    }

    @Test
    fun `a single character ends with the sound for correct`() {
        val model = model("人")
        model.ui()
        strokes("人").forEach(model::draw)
        assertEquals(listOf(Sfx.CORRECT), sfx.played.toList())
    }

    // The screens

    private fun await(matcher: SemanticsMatcher) = compose.waitUntil(10_000) {
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }

    private fun await(text: String) = await(hasText(text, substring = true))

    private fun drawStroke(points: List<Point>) {
        compose.onNodeWithTag("writing-box").performTouchInput {
            val scale = width / 109f
            val pixels = points.map { Offset((it.x * scale).toFloat(), (it.y * scale).toFloat()) }
            down(pixels.first())
            pixels.drop(1).forEach { moveTo(it) }
            up()
        }
        compose.waitForIdle()
    }

    @Test
    fun `a kanji page has the box and a drawn stroke does not scroll it`() {
        compose.setContent { StudyHarness(f, Routes.word("l01", "k-人")) }
        await(hasTestTag("writing-box"))
        compose.onAllNodesWithText("Tập viết").assertCountEquals(0)
        compose.onNodeWithText("Nghe").assertExists()
        compose.onNodeWithTag("writing-box").performScrollTo()
        compose.waitForIdle()
        fun top() = compose.onNodeWithTag("writing-box").fetchSemanticsNode().positionInRoot.y
        val before = top()
        val strokes = strokes("人")
        drawStroke(strokes[0])
        await("Nét 1 đúng. Viết nét 2.")
        drawStroke(strokes[1])
        await("Đã tô xong chữ này.")
        assertEquals(before, top(), 0.5f)
        awaitUntil("saved") { results("人").isNotEmpty() }
        assertEquals(WritingMode.TRACE, results("人").single().mode)
    }

    @Test
    fun `a word page keeps the button and has no box`() {
        compose.setContent { StudyHarness(f, Routes.word("l01", "v-watashi")) }
        await("Tập viết")
        compose.onAllNodes(hasTestTag("writing-box")).assertCountEquals(0)
    }

    private fun show(ui: WriteUi) = compose.setContent {
        LearnNihongoTheme(reducedMotion = true) { WriteScreen(ui, WriteActions()) }
    }

    @Test
    fun `the practice offers a hint but neither the pattern nor the stroke order`() {
        show(model().ui())
        compose.onNodeWithText("Gợi ý").assertExists()
        compose.onNodeWithText("Viết lại chữ").assertExists()
        compose.onAllNodesWithText("Xem thứ tự nét").assertCountEquals(0)
        compose.onAllNodesWithText("Tô theo mẫu").assertCountEquals(0)
    }

    @Test
    fun `a single character keeps the switch and the stroke order`() {
        show(model("人").ui())
        compose.onNodeWithText("Tô theo mẫu").assertExists()
        compose.onNodeWithText("Xem thứ tự nét").assertExists()
    }

    @Test
    fun `the kanji tab says that a kanji can be traced`() {
        assertTrue(characters.isNotEmpty())
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.KANJI, "l01")) }
        await("Chạm vào chữ để hiện cách đọc, chạm vào nghĩa để xem chi tiết và tô chữ.")
    }
}
