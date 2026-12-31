package app.learnnihongo.ui.study

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeRecorder
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Listening
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.listening.ListeningActions
import app.learnnihongo.ui.listening.ListeningScreen
import app.learnnihongo.ui.listening.ListeningViewModel
import app.learnnihongo.ui.reading.ReadingActions
import app.learnnihongo.ui.reading.ReadingScreen
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.review.ReviewActions
import app.learnnihongo.ui.review.ReviewScreen
import app.learnnihongo.ui.review.ReviewViewModel
import app.learnnihongo.ui.speak.SpeakActions
import app.learnnihongo.ui.speak.SpeakScreen
import app.learnnihongo.ui.speak.SpeakViewModel
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.write.WriteActions
import app.learnnihongo.ui.write.WriteScreen
import app.learnnihongo.ui.write.WriteViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The main flows through the screens, wired to the real view models. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h832dp-xxhdpi")
class StudyFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val world = StudyWorld()
    private val speaker = FakeSpeaker()

    @After
    fun close() = world.close()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        LearnNihongoTheme(reducedMotion = true) { content() }
    }

    private fun waitForText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun click(text: String) {
        waitForText(text)
        val clickable = androidx.compose.ui.test.hasClickAction()
        val exact = compose.onAllNodes(hasText(text) and clickable)
        val node = if (exact.fetchSemanticsNodes().isNotEmpty()) exact[0] else compose.onNode(hasText(text, substring = true) and clickable)
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun showReview(id: String, kind: ItemKind) {
        world.read { world.study.addToReview(id, kind) }
        world.clock.local = world.clock.local.plusDays(1)
        val model = ReviewViewModel(world.content, world.study, speaker, world.calendar, SavedStateHandle())
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.VOCAB.tint) { ui ->
                ReviewScreen(
                    ui,
                    ReviewActions(
                        onChoose = model::choose, onTell = model::tell, onTouch = model::touch, onStroke = model::draw,
                        onOrderShown = model::orderShown, onNext = model::next, onUndo = model::undo,
                    ),
                )
            }
        }
    }

    @Test
    fun `a word is chosen, its result shown and the answer undone`() {
        showReview("v-gakusei", ItemKind.WORD)
        waitForText("Từ này nghĩa là gì?")
        click(bundled.vocabById.getValue("v-gakusei").vi)
        waitForText("Bạn chọn")
        waitForText("Ôn lại sau 3 ngày.")
        click("Tiếp tục")
        waitForText("Xong phiên ôn")
        click("Hoàn tác")
        waitForText("Từ này nghĩa là gì?")
        assertEquals(0, world.read { world.study.reviewState.now() }.session!!.log.size)
    }

    @Test
    fun `a kanji card is written from memory`() {
        showReview("k-人", ItemKind.KANJI)
        waitForText("Viết nét 1.")
        check(compose.onAllNodesWithText("Xem thứ tự nét").fetchSemanticsNodes().isEmpty())
        bundled.strokes.getValue("人").forEach { drawStroke(KanjiVgPath.parse(it).points) }
        waitForText("Viết đúng từ trí nhớ.")
        click("Tiếp tục")
        waitForText("Xong phiên ôn")
    }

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
    fun `a wrong stroke is explained and a correct one is accepted`() {
        val model = WriteViewModel(world.content, world.study, FakeAvailability(), SavedStateHandle(), "l01", "人")
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.WRITING.tint) { ui ->
                WriteScreen(ui, WriteActions(onTouch = model::touch, onStroke = model::draw, onOrderShown = model::orderShown))
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("writing-box")).fetchSemanticsNodes().isNotEmpty() }
        val strokes = bundled.strokes.getValue("人").map { KanjiVgPath.parse(it).points }
        drawStroke(strokes[0].reversed())
        waitForText("Nét 1 sai hướng nét")
        drawStroke(strokes[0])
        waitForText("Nét 2/2")
        drawStroke(strokes[1])
        waitForText("Viết xong chữ 人")
    }

    @Test
    fun `reading is answered, checked and shows where the answers are`() {
        val model = ReadingViewModel(world.content, world.study, FakeAvailability(), world.settings, SavedStateHandle(), "l01")
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.READING.tint) { ui ->
                ReadingScreen(ui, ReadingActions(onChoose = model::choose, onCheck = model::check, onTap = model::tap, onCloseWord = model::close))
            }
        }
        waitForText("Kiểm tra")
        compose.onNodeWithText("Kiểm tra").assert(isNotEnabled())
        bundled.lesson("l01")!!.reading!!.questions.forEach { click(it.options[it.answer]) }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("Kiểm tra").assert(isEnabled()) }.isSuccess }
        click("Kiểm tra")
        waitForText("Đúng 3/3 câu")
        waitForText("Câu trả lời nằm ở đây")
    }

    @Test
    fun `the transcript appears only after checking`() {
        val model = ListeningViewModel(world.content, world.study, speaker, FakeAvailability(), world.settings, SavedStateHandle(), "l01")
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.LISTENING.tint) { ui ->
                ListeningScreen(ui, ListeningActions(onToggle = model::toggle, onChoose = model::choose, onCheck = model::check))
            }
        }
        waitForText("Lời thoại hiện sau khi kiểm tra.")
        compose.onNodeWithContentDescription("Nghe").performClick()
        waitForText("đang nói")
        compose.onNodeWithContentDescription("Dừng").performClick()
        waitForText("Dừng ở câu 1/8")
        bundled.lesson("l01")!!.listening!!.questions.forEach { click(it.options[it.answer]) }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("Kiểm tra").assert(isEnabled()) }.isSuccess }
        click("Kiểm tra")
        waitForText("Lời thoại")
        waitForText("Tiếp tục")
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Nghe lại câu 1", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `speaking shows the recognised words and moves on`() {
        val recognizer = FakeRecognizer()
        val model = SpeakViewModel(
            world.content, world.study, speaker, recognizer, FakeRecorder(), FakeAvailability(), world.settings,
            SavedStateHandle(), "l01",
        ) { true }
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.SPEAKING.tint) { ui ->
                SpeakScreen(ui, SpeakActions(onMic = model::use, onNext = model::next))
            }
        }
        waitForText("Nghe rồi nói theo")
        compose.onNodeWithContentDescription("Bấm để nói").performScrollTo().performClick()
        waitForText("Đang nghe")
        recognizer.listening.value = Listening.Result(listOf("はじめまして"))
        waitForText("Nhận ra")
        click("Tiếp tục")
        waitForText("2/5")
    }

    @Test
    fun `a speaking summary with nothing tried does not say that nothing needs practice`() {
        val model = SpeakViewModel(
            world.content, world.study, speaker, FakeRecognizer(), FakeRecorder(), FakeAvailability(), world.settings,
            SavedStateHandle(), "l01",
        ) { true }
        show {
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Skill.SPEAKING.tint) { ui -> SpeakScreen(ui, SpeakActions(onNext = model::next)) }
        }
        repeat(5) {
            waitForText("${it + 1}/5")
            click("Tiếp tục")
        }
        waitForText("Đã thử 0/5 câu")
        check(compose.onAllNodesWithText("Không có câu nào cần luyện lại.").fetchSemanticsNodes().isEmpty())
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assert(matcher: androidx.compose.ui.test.SemanticsMatcher) =
    apply { check(matcher.matches(fetchSemanticsNode())) { "node does not match ${matcher.description}" } }
