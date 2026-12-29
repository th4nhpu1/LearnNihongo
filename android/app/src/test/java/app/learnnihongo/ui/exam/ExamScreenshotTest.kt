package app.learnnihongo.ui.exam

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
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import app.learnnihongo.core.exam.ExamLevel
import app.learnnihongo.core.exam.QuestionType
import app.learnnihongo.core.exam.ReviewFilter
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.device.Playback
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.theme.LearnNihongoTheme
import java.io.File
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

/** Draws every state of S16, S17 and S18 to build/screens/exam-<size>/, made by the real view models. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class ExamScreenshotTest {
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

    private val world = ExamWorld()

    @After
    fun close() = world.close()

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x100() = draw("384-100")

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun at360x740x150() = draw("360-150")

    private fun draw(folder: String) {
        val shots = room() + session() + result()
        // A folder of its own: the study screenshot test empties build/screens/<size>.
        val out = File("build/screens/exam-$folder").apply {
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

    private fun room(): List<Shot> {
        val shots = mutableListOf<Shot>()
        fun shot(name: String, ui: RoomUi, scroll: Float = 0f, dialog: Boolean = false) {
            shots += Shot(name, dialog, scroll) { ExamRoomScreen(ui, RoomActions()) }
        }
        val model = world.room()
        fun ui(predicate: (RoomUi) -> Boolean = { true }) = model.state.await("room") { it.selected != null && predicate(it) }
        shot("exam-room-01", ui())
        shot("exam-room-02-end", ui(), END)
        model.level(ExamLevel.N4)
        shot("exam-room-03-n4", ui { it.level == ExamLevel.N4 })
        shot("exam-room-04-n4-end", ui { it.level == ExamLevel.N4 }, END)
        model.level(ExamLevel.N5)
        model.timed(false)
        shot("exam-room-05-untimed-end", ui { !it.timed && it.level == ExamLevel.N5 }, END)
        model.timed(true)
        world.speaker.voice.value = VoiceState.NO_VOICE
        shot("exam-room-06-no-voice", ui { it.voice == VoiceState.NO_VOICE && it.timed })
        shot("exam-room-07-no-voice-end", ui { it.voice == VoiceState.NO_VOICE }, END)
        model.start("n5-1", null)
        shot("exam-room-08-no-voice-dialog", ui { it.dialog != null }, dialog = true)
        model.dismiss()
        world.speaker.voice.value = VoiceState.READY
        world.finished(listOf(14, 12, 7), single = null)
        world.finished(listOf(12, 0, 0), single = SectionKind.VOCAB)
        world.finished(listOf(14, 12, 0), voice = false)
        val history = ui { it.history.size == 3 && it.dialog == null && it.voice == VoiceState.READY }
        shot("exam-room-09-history", history)
        shot("exam-room-10-history-end", history, END)
        world.read { world.store.start(world.n5, null, timed = true, voice = true, begin = true) }
        world.millis += 5 * 60_000
        world.read { world.store.update { s, now -> s.submit(now) } }
        shot("exam-room-11-resume", ui { it.resume != null })
        model.start("n5-1", null)
        shot("exam-room-12-replace", ui { it.dialog != null }, dialog = true)
        model.dismiss()
        world.read { world.store.abandon() }
        return shots
    }

    private fun session(): List<Shot> {
        val shots = mutableListOf<Shot>()
        fun shot(name: String, ui: SessionUi, scroll: Float = 0f, dialog: Boolean = false) {
            shots += Shot(name, dialog, scroll) { ExamSessionScreen(ui, SessionActions()) }
        }
        fun start(exam: String, single: SectionKind?) = world.read {
            world.store.abandon()
            world.store.start(world.catalog.exam(exam)!!, single, timed = true, voice = true, begin = true)
        }
        start("n5-1", null)
        var model = world.sessionModel()
        fun question(predicate: (QuestionUi) -> Boolean = { true }) =
            model.ui("shot") { it.question?.let(predicate) == true && it.dialog == null }
        shot("exam-q-01-first", question())
        model.choose(1)
        model.flag()
        question { it.chosen == 1 && it.flagged }
        model.show(2)
        question { it.number == 2 }
        model.choose(0)
        model.show(3)
        val third = question { it.number == 3 && it.answered == 2 }
        shot("exam-q-02-picked", third)
        shot("exam-q-03-overview", third, END)
        model.ask(SessionDialog.SUBMIT)
        shot("exam-q-04-submit", model.ui("submit") { it.dialog == SessionDialog.SUBMIT }, dialog = true)
        model.ask(SessionDialog.LEAVE)
        shot("exam-q-05-leave", model.ui("leave") { it.dialog == SessionDialog.LEAVE }, dialog = true)
        model.dismiss()
        model.submit()
        shot("exam-q-06-break", model.ui("break") { it.pause != null })
        model.ask(SessionDialog.ABANDON)
        shot("exam-q-07-abandon", model.ui("abandon") { it.dialog == SessionDialog.ABANDON }, dialog = true)
        model.dismiss()
        model.begin()
        question { it.section == SectionKind.GRAMMAR }

        // One question of each kind that looks different.
        fun byType(exam: String, kind: SectionKind, type: QuestionType, name: String, end: Boolean = false) {
            val item = world.read { world.catalog.exam(exam)!! }.questions(kind).first { it.type == type }
            model.show(item.number)
            val ui = question { it.number == item.number && it.type == type && it.section == kind }
            shot(name, ui)
            if (end) shot("$name-scrolled", ui, 500f)
        }
        start("n4-1", SectionKind.VOCAB)
        model = world.sessionModel()
        byType("n4-1", SectionKind.VOCAB, QuestionType.USAGE, "exam-q-08-usage", end = true)
        start("n4-1", SectionKind.GRAMMAR)
        model = world.sessionModel()
        byType("n4-1", SectionKind.GRAMMAR, QuestionType.COMPOSITION, "exam-q-09-composition")
        byType("n4-1", SectionKind.GRAMMAR, QuestionType.TEXT_GRAMMAR, "exam-q-10-text-grammar", end = true)
        byType("n4-1", SectionKind.GRAMMAR, QuestionType.READING_MID, "exam-q-11-reading-mid", end = true)
        byType("n4-1", SectionKind.GRAMMAR, QuestionType.INFO_SEARCH, "exam-q-12-info-search", end = true)
        model.show(29)
        shot("exam-q-13-last", question { it.number == 29 && it.total == 29 })

        start("n5-1", SectionKind.LISTENING)
        model = world.sessionModel()
        shot("exam-q-14-listen", question())
        model.play()
        shot("exam-q-15-playing", question { it.audio!!.phase == AudioPhase.PLAYING })
        world.speaker.interrupt()
        shot("exam-q-16-again", question { it.audio!!.phase == AudioPhase.AGAIN })
        model.play()
        question { it.audio!!.phase == AudioPhase.PLAYING }
        world.speaker.playback.value = Playback()
        shot("exam-q-17-heard", question { it.audio!!.phase == AudioPhase.HEARD })
        byType("n5-1", SectionKind.LISTENING, QuestionType.UTTERANCE, "exam-q-18-utterance")
        byType("n5-1", SectionKind.LISTENING, QuestionType.RESPONSE, "exam-q-19-response")
        world.speaker.volumeZero.value = true
        shot("exam-q-20-volume-zero", question { it.audio!!.volumeZero })
        world.speaker.volumeZero.value = false
        world.speaker.voice.value = VoiceState.FAILED
        val lost = question { it.voiceLost }
        shot("exam-q-21-voice-lost", lost)
        shot("exam-q-22-voice-lost-end", lost, 400f)
        world.speaker.voice.value = VoiceState.READY
        question { !it.voiceLost }
        world.millis += 31 * 60_000
        model.tick()
        shot("exam-q-23-time-up", model.ui("time up") { it.dialog == SessionDialog.TIME_UP && it.over }, dialog = true)

        world.speaker.volumeZero.value = true
        world.read {
            world.store.abandon()
            world.store.start(world.n5, SectionKind.LISTENING, timed = true, voice = true, begin = false)
        }
        model = world.sessionModel()
        shot("exam-q-24-break-volume", model.ui("volume") { it.pause?.volumeZero == true })
        world.speaker.volumeZero.value = false
        world.speaker.voice.value = VoiceState.NO_VOICE
        val noVoice = model.ui("voice") { it.pause?.voiceLost == true && it.pause?.volumeZero == false }
        shot("exam-q-25-break-voice", noVoice)
        shot("exam-q-26-break-voice-end", noVoice, END)
        world.speaker.voice.value = VoiceState.READY
        world.read { world.store.abandon() }
        return shots
    }

    private fun result(): List<Shot> {
        val shots = mutableListOf<Shot>()
        fun shot(name: String, ui: ResultUi, expanded: Set<String> = emptySet(), index: Int? = null, scroll: Float = 0f) {
            shots += Shot(name, scroll = scroll, index = index) { ExamResultScreen(ui, ResultActions(), expanded) }
        }
        fun model(id: Long) = world.result(id)
        fun ExamResultViewModel.ui(predicate: (ResultUi) -> Boolean = { true }) =
            state.await("result") { it.items.isNotEmpty() && predicate(it) }

        val passed = model(world.finished(listOf(18, 17, 18))).ui()
        shot("exam-result-01-passed", passed)
        shot("exam-result-02-passed-scrolled", passed, scroll = 420f)
        val failing = model(world.finished(listOf(15, 9, 6)))
        val failed = failing.ui()
        shot("exam-result-03-failed", failed)
        shot("exam-result-04-failed-scrolled", failed, scroll = 420f)
        shot("exam-result-05-failed-counts", failed, scroll = 800f)
        shot("exam-result-06-list", failed, index = 1)
        failing.filter(ReviewFilter.WRONG)
        val wrong = failing.ui { it.filter == ReviewFilter.WRONG }
        val first = wrong.items.first()
        shot("exam-result-07-wrong-open", wrong, setOf(first.id), index = 2)
        shot("exam-result-08-wrong-open-end", wrong, setOf(first.id), index = 2, scroll = 450f)
        val listening = wrong.items.first { it.section == SectionKind.LISTENING }
        val spot = 2 + wrong.items.indexOf(listening)
        shot("exam-result-09-transcript", wrong, setOf(listening.id), index = spot)
        shot("exam-result-10-transcript-end", wrong, setOf(listening.id), index = spot, scroll = 450f)
        val incomplete = model(world.finished(listOf(14, 12, 0), voice = false)).ui()
        shot("exam-result-11-incomplete", incomplete)
        shot("exam-result-12-incomplete-scrolled", incomplete, scroll = 420f)
        val single = model(world.finished(listOf(12, 0, 0), single = SectionKind.VOCAB)).ui()
        shot("exam-result-13-single", single)
        return shots
    }
}
