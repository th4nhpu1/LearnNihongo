package app.learnnihongo.ui.study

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
import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.device.Download
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeRecorder
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Listening
import app.learnnihongo.device.Playback
import app.learnnihongo.device.RecognitionError
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.listening.ListeningActions
import app.learnnihongo.ui.listening.ListeningScreen
import app.learnnihongo.ui.listening.ListeningViewModel
import app.learnnihongo.ui.reading.ReadingActions
import app.learnnihongo.ui.reading.ReadingScreen
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.review.Ask
import app.learnnihongo.ui.review.CardUi
import app.learnnihongo.ui.review.ReviewActions
import app.learnnihongo.ui.review.ReviewBody
import app.learnnihongo.ui.review.ReviewScreen
import app.learnnihongo.ui.review.ReviewUi
import app.learnnihongo.ui.review.ReviewViewModel
import app.learnnihongo.ui.speak.MicUse
import app.learnnihongo.ui.speak.SpeakActions
import app.learnnihongo.ui.speak.SpeakScreen
import app.learnnihongo.ui.speak.SpeakUi
import app.learnnihongo.ui.speak.SpeakViewModel
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.write.WriteActions
import app.learnnihongo.ui.write.WriteScreen
import app.learnnihongo.ui.write.WriteUi
import app.learnnihongo.ui.write.WriteViewModel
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

private class Shot(val name: String, val dialog: Boolean = false, val bottom: Boolean = false, val content: @Composable () -> Unit)

/**
 * Draws every state of S07, S08, S10, S13 and S14 to build/screens/<size>/, with states made by the
 * real view models from the real content.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class StudyScreenshotTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()

    // The font scale has to be set before the activity starts.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(
        TestRule { base, description ->
            object : org.junit.runners.model.Statement() {
                override fun evaluate() {
                    val name = description.methodName
                    RuntimeEnvironment.setFontScale(if (name.endsWith("150")) 1.5f else if (name.endsWith("130")) 1.3f else 1f)
                    base.evaluate()
                }
            }
        },
    ).around(compose)

    private val world = StudyWorld()


    @After
    fun close() = world.close()

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x100() = draw("384-100")

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x130() = draw("384-130")

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun at360x740x150() = draw("360-150")

    private fun draw(folder: String) {
        val shots = review() + write() + speak() + reading() + listening()
        val out = File("build/screens/$folder").apply {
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
            if (shot.bottom) {
                compose.onAllNodes(hasScrollAction())[0].performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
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

    private fun <T> kotlinx.coroutines.flow.StateFlow<UiState<T>>.ready(predicate: (T) -> Boolean = { true }) =
        await("shot state", predicate)

    private fun review(): List<Shot> {
        val speaker = FakeSpeaker()
        fun model() = ReviewViewModel(world.content, world.study, speaker, world.calendar, SavedStateHandle())
            .also { world.observe(it.state) }
        fun shot(name: String, ui: ReviewUi, bottom: Boolean = false) =
            Shot(name, bottom = bottom) { ReviewScreen(ui, ReviewActions()) }
        val shots = mutableListOf<Shot>()
        shots += shot("review-01-empty", model().state.ready())
        world.read {
            world.study.addToReview("v-daigakusei", ItemKind.WORD)
            world.study.addToReview("k-学", ItemKind.KANJI)
        }
        shots += shot("review-02-nothing-due", model().state.ready { (it.body as? ReviewBody.NothingDue)?.hasCards == true })
        world.clock.local = world.clock.local.plusDays(1)
        val model = model()
        fun ReviewViewModel.asked(logSize: Int) =
            state.ready { it.card?.let { c -> c.answer == null && c.logSize == logSize } == true }
        fun ReviewViewModel.answered() = state.ready { it.card?.answer?.saved == true }
        fun both(name: String, ui: ReviewUi) {
            shots += shot(name, ui)
            shots += shot("$name-bottom", ui, bottom = true)
        }
        // The kanji first: cards due on one day come in the order of their ids.
        shots += shot("review-03-kanji", model.asked(0))
        val all = strokes("学")
        model.draw(all[0])
        model.draw(all[1])
        repeat(5) { model.draw(all[2].reversed()) }
        shots += shot("review-04-kanji-can-skip", model.state.ready { (it.card?.ask as? Ask.Write)?.ui?.practice?.canSkip == true })
        model.tell(model.asked(0).card!!.serial, false)
        both("review-05-kanji-forgotten", model.answered())
        model.next()
        val word = model.asked(1)
        shots += shot("review-06-word", word)
        model.choose(word.card!!.serial, (word.card!!.ask as Ask.Choose).choices.first { it.id != "v-daigakusei" }.id)
        both("review-07-word-wrong", model.answered())
        model.next()
        model.asked(2)
        all.forEach(model::draw)
        both("review-08-kanji-written", model.answered())
        model.next()
        model.choose(model.asked(3).card!!.serial, "v-daigakusei")
        both("review-09-word-right", model.answered())
        model.next()
        val summary = model.state.ready { it.body is ReviewBody.Summary }
        shots += shot("review-10-summary", summary)
        // The same summary as after a full session of 50 with more waiting (the view model test reaches it).
        shots += shot("review-10-summary-more", summary.copy(body = (summary.body as ReviewBody.Summary).copy(stillDue = 12)))
        // The word goes up the ladder until its recall card starts.
        world.read {
            repeat(2) {
                world.clock.local = world.clock.local.plusDays(10)
                world.study.startReview()
                world.study.grade(Grade.DUOC)
                world.study.grade(Grade.DUOC)
            }
        }
        world.clock.local = world.clock.local.plusDays(1)
        val recall = model()
        val question = recall.state.ready { (it.card?.ask as? Ask.Choose)?.recall == true }
        shots += shot("review-11-recall", question)
        recall.choose(question.card!!.serial, question.card!!.detailId)
        both("review-12-recall-right", recall.answered())
        val told = question.card!!.copy(word = "学", kind = ItemKind.KANJI, meaning = "học", ask = Ask.Tell)
        shots += shot("review-13-no-strokes", question.copy(body = ReviewBody.Asking(told)))
        return shots
    }

    private val ReviewUi.card: CardUi? get() = (body as? ReviewBody.Asking)?.card

    private fun strokes(char: String): List<List<Point>> = bundled.strokes.getValue(char).map { KanjiVgPath.parse(it).points }

    private fun write(): List<Shot> {
        fun model(char: String?) =
            WriteViewModel(world.content, world.study, FakeAvailability(), SavedStateHandle(), "l01", char).also { world.observe(it.state) }
        fun WriteViewModel.ui(predicate: (WriteUi) -> Boolean = { true }) = state.ready { it != null && predicate(it) }!!
        fun shot(name: String, ui: WriteUi?, bottom: Boolean = false) =
            Shot(name, bottom = bottom) { WriteScreen(ui, WriteActions()) }
        val shots = mutableListOf<Shot>()
        val model = model("学")
        val all = strokes("学")
        shots += shot("write-01-trace", model.ui())
        model.draw(all[0])
        model.draw(all[1])
        shots += shot("write-02-two-strokes", model.ui { it.practice.doneStrokes == 2 })
        model.draw(all[2].reversed())
        shots += shot("write-03-rejected", model.ui { it.rejected != null })
        repeat(4) { model.draw(all[2].reversed()) }
        val skip = model.ui { it.practice.canSkip }
        shots += shot("write-04-can-skip", skip)
        shots += shot("write-05-can-skip-bottom", skip, bottom = true)
        model.restart()
        model.mode(WritingMode.MEMORY)
        shots += shot("write-06-memory", model.ui { it.practice.doneStrokes == 0 && it.practice.mode == WritingMode.MEMORY })
        model.hint()
        shots += shot("write-07-hint", model.ui { it.practice.isHintShown })
        all.forEach(model::draw)
        val done = model.ui { it.practice.isComplete }
        shots += shot("write-08-finished", done)
        shots += shot("write-09-finished-bottom", done, bottom = true)
        shots += shot("write-10-nothing", null)
        shots += shot("write-11-practice", model(null).ui())
        return shots
    }

    private fun speak(): List<Shot> {
        val speaker = FakeSpeaker()
        val recognizer = FakeRecognizer()
        val recorder = FakeRecorder()
        var granted = true
        fun model() = SpeakViewModel(
            world.content, world.study, speaker, recognizer, recorder, FakeAvailability(), world.settings,
            SavedStateHandle(mapOf("index" to 0)), "l01",
        ) { granted }.also { world.observe(it.state) }
        fun shot(name: String, ui: SpeakUi, dialog: Boolean = false, bottom: Boolean = false) =
            Shot(name, dialog, bottom) { SpeakScreen(ui, SpeakActions()) }
        val shots = mutableListOf<Shot>()
        val model = model()
        fun ui(predicate: (SpeakUi) -> Boolean = { true }) = model.state.ready(predicate)
        fun both(name: String, state: SpeakUi) {
            shots += shot(name, state)
            shots += shot("$name-bottom", state, bottom = true)
        }
        both("speak-01-ready", ui())
        model.use(MicUse.LISTEN)
        shots += shot("speak-02-hearing", ui { it.listening == Listening.Hearing })
        recognizer.listening.value = Listening.Result(listOf("はじめまして"))
        both("speak-03-all-matched", ui { it.match != null })
        model.next()
        ui { it.index == 1 }
        repeat(3) {
            model.use(MicUse.LISTEN)
            recognizer.listening.value = Listening.Result(listOf("はじめまして 私は"))
            until { world.read { world.study.speaking("l01").now() }["p2"]?.practice?.mismatches == it + 1 }
        }
        both("speak-04-missed", ui { it.suggestRecording && it.match != null })
        model.use(MicUse.RECORD)
        shots += shot("speak-05-recording", ui { it.recorder == app.learnnihongo.device.RecorderState.Recording })
        model.stopRecording()
        model.assess(SelfAssessment.NEEDS_PRACTICE)
        both("speak-06-recorded", ui { it.assessment != null })
        model.next()
        model.use(MicUse.LISTEN)
        recognizer.listening.value = Listening.Failed(RecognitionError.NOTHING_HEARD)
        shots += shot("speak-07-nothing-heard", ui { it.listening is Listening.Failed })
        recognizer.listening.value = Listening.Idle
        recognizer.status.value = RecognizerStatus.PACK_MISSING
        both("speak-08-no-pack", ui { it.status == RecognizerStatus.PACK_MISSING })
        recognizer.status.value = RecognizerStatus.DOWNLOADING
        recognizer.download.value = Download(percent = 40)
        shots += shot("speak-09-downloading", ui { it.download.percent == 40 })
        recognizer.status.value = RecognizerStatus.UNSUPPORTED
        speaker.voice.value = VoiceState.NO_VOICE
        both("speak-10-unsupported-no-voice", ui { it.status == RecognizerStatus.UNSUPPORTED && it.voice == VoiceState.NO_VOICE })
        speaker.voice.value = VoiceState.READY
        recognizer.status.value = RecognizerStatus.READY
        granted = false
        model.resumed()
        model.use(MicUse.LISTEN)
        shots += shot("speak-11-asking", ui { it.asking }, dialog = true)
        model.allow()
        model.permissionResult(false)
        shots += shot("speak-12-refused", ui { it.micRefused && !it.asking })
        repeat(5) { model.next() }
        both("speak-13-summary", ui { it.summary != null })
        return shots
    }

    private fun reading(): List<Shot> {
        val model = ReadingViewModel(world.content, world.study, FakeAvailability(), world.settings, SavedStateHandle(), "l01")
            .also { world.observe(it.state) }
        val shots = mutableListOf<Shot>()
        fun add(name: String, predicate: (app.learnnihongo.ui.reading.ReadingUi) -> Boolean = { true }, bottom: Boolean = false) {
            val ui = model.state.ready { it != null && predicate(it) }
            shots += Shot(name, bottom = bottom) { ReadingScreen(ui, ReadingActions()) }
        }
        add("reading-01-start")
        add("reading-02-questions", bottom = true)
        model.tap("s3", 0)
        add("reading-03-popup", { it.popup != null })
        model.close()
        model.toggleTranslation()
        add("reading-04-translation", { it.translation && it.popup == null })
        model.toggleTranslation()
        model.choose("q1", 0)
        model.choose("q2", 0)
        model.choose("q3", 2)
        add("reading-05-answered", { it.attempt.canCheck && !it.translation }, bottom = true)
        model.tap("s2", 0)
        model.close()
        model.check()
        add("reading-06-results", { it.attempt.checked })
        add("reading-07-results-bottom", { it.attempt.checked }, bottom = true)
        return shots
    }

    private fun listening(): List<Shot> {
        val speaker = FakeSpeaker()
        val model = ListeningViewModel(world.content, world.study, speaker, FakeAvailability(), world.settings, SavedStateHandle(), "l01")
            .also { world.observe(it.state) }
        val shots = mutableListOf<Shot>()
        fun add(name: String, predicate: (app.learnnihongo.ui.listening.ListeningUi) -> Boolean = { true }, bottom: Boolean = false) {
            val ui = model.state.ready { it != null && predicate(it) }
            shots += Shot(name, bottom = bottom) { ListeningScreen(ui, ListeningActions()) }
        }
        add("listening-01-ready")
        add("listening-02-questions", bottom = true)
        model.toggle()
        speaker.playback.value = Playback(playing = true, line = 3)
        add("listening-03-playing", { it.playing && it.line == 3 })
        speaker.interrupt()
        add("listening-04-interrupted", { it.interrupted })
        speaker.volumeZero.value = true
        add("listening-05-volume-zero", { it.volumeZero })
        speaker.volumeZero.value = false
        speaker.voice.value = VoiceState.NO_VOICE
        add("listening-06-no-voice", { it.voice == VoiceState.NO_VOICE })
        speaker.voice.value = VoiceState.READY
        model.choose("q1", 0)
        model.choose("q2", 0)
        model.choose("q3", 1)
        add("listening-07-answered", { it.attempt.canCheck && it.voice == VoiceState.READY }, bottom = true)
        model.check()
        add("listening-08-results", { it.attempt.checked })
        add("listening-09-transcript-bottom", { it.attempt.checked }, bottom = true)
        model.tap("l2", 0)
        add("listening-10-popup", { it.popup != null }, bottom = true)
        return shots
    }
}
