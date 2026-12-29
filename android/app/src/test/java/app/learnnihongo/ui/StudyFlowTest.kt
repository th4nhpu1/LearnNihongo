package app.learnnihongo.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.ui.setup.SetupGate
import app.learnnihongo.ui.theme.LearnNihongoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = "w384dp-h832dp-xhdpi")
class StudyFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val f = StudyFixture()

    @After
    fun close() = f.close()

    private fun await(matcher: SemanticsMatcher) = compose.waitUntil(5_000) {
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }

    private fun await(text: String) = await(hasText(text))

    private fun tap(text: String) {
        await(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun done(part: LessonPart) = runBlocking { f.study.lessons.first()["l01"]?.part(part)?.done == true }

    @Test
    fun `words are marked learned and open their detail`() {
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.VOCABULARY, "l01")) }
        tap("Đánh dấu đã học")
        await("Từ vựng đã học")
        compose.onNodeWithText("Các thẻ này vào lịch ôn từ ngày mai.").assertIsDisplayed()
        assertTrue(done(LessonPart.VOCABULARY))
        compose.onNodeWithContentDescription("Nghe 私").performClick()
        assertEquals(listOf("わたし"), f.speaker.spoken)
        compose.onNodeWithText("tôi", useUnmergedTree = true).performClick()
        await("Đã thêm vào thẻ ôn")
        tap("Tập viết")
        await("write 私")
    }

    @Test
    fun `grammar is walked to the last point and opens the exercise`() {
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.GRAMMAR, "l01")) }
        repeat(4) { i ->
            await("${i + 1}/5")
            tap("Tiếp tục")
        }
        tap("Đã hiểu, làm bài tập")
        await("Điền trợ từ")
        assertTrue(done(LessonPart.GRAMMAR))
    }

    @Test
    fun `an exercise is checked, looked up and returned to`() {
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.EXERCISES, "l01")) }
        await("Điền trợ từ")
        compose.onNodeWithText("Kiểm tra").assertIsNotEnabled()
        compose.onNodeWithText("も").performClick()
        compose.onNodeWithText("Kiểm tra").assertIsEnabled().performClick()
        await("Chưa đúng")
        compose.onNodeWithText("Đáp án đúng").assertExists()
        compose.onNodeWithText("Bạn chọn").assertExists()
        compose.onNodeWithText("Xem ngữ pháp").performScrollTo().performClick()
        await("Quay lại câu hỏi")
        compose.onNodeWithContentDescription("Quay lại câu hỏi").performClick()
        await("Chưa đúng")
        tap("Tiếp tục")
        await("Sắp xếp câu")
    }

    @Test
    fun `a whole set ends with the score`() {
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.EXERCISES, "l01")) }
        val exercises = f.content.lesson("l01")!!.exercises
        exercises.forEachIndexed { number, exercise ->
            await("${number + 1}/${exercises.size}")
            val picked = exercise.answer(right = true)
            when (exercise) {
                is ParticleExercise -> compose.onNodeWithText(exercise.options[picked[0]]).performScrollTo().performClick()
                is OrderExercise -> picked.forEach { tile ->
                    compose.onAllNodes(hasText(exercise.tiles[tile].t, substring = true))
                        .filterToOne(SemanticsMatcher("can be added") { node ->
                            node.config.getOrNull(SemanticsActions.OnClick)?.label == "Thêm vào câu"
                        }).performScrollTo().performClick()
                }
                is ChoiceExercise -> compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
                    .get(picked[0]).performScrollTo().performClick()
            }
            tap("Kiểm tra")
            await("Đúng")
            tap("Tiếp tục")
        }
        await("Phần này đã xong.")
        assertTrue(done(LessonPart.EXERCISES))
    }

    @Test
    fun `setup shows until it is finished`() {
        compose.setContent { LearnNihongoTheme { SetupGate(f.setup) { androidx.compose.material3.Text("app") } } }
        await("Chuẩn bị")
        compose.onNodeWithText("Nghe thử").performClick()
        compose.waitForIdle()
        assertEquals(1, f.speaker.spoken.size)
        tap("Vào bài 1")
        await("app")
        assertTrue(f.setupDone.value)
    }

    @Test
    fun `the last card can be scrolled into view`() {
        compose.setContent { StudyHarness(f, Routes.part(LessonPart.KANJI, "l01")) }
        await("Danh sách từ")
        compose.onNode(hasTestTag("content")).performScrollToNode(hasContentDescription("Nghe 本"))
        compose.onNodeWithContentDescription("Nghe 本").assertIsDisplayed()
    }
}
