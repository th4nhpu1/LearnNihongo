package app.learnnihongo.ui

import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeRecorder
import app.learnnihongo.device.FakeSoundEffects
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Playback
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.exercise.ExerciseState
import app.learnnihongo.ui.exercise.ExerciseViewModel
import app.learnnihongo.ui.exercise.correctSentence
import app.learnnihongo.ui.grammar.GrammarViewModel
import app.learnnihongo.ui.kana.KanaState
import app.learnnihongo.ui.kana.KanaViewModel
import app.learnnihongo.ui.listening.ListeningViewModel
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.speak.SpeakViewModel
import app.learnnihongo.ui.study.StudyWorld
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.study.until
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val FIRST_SENTENCE = "私は学生です。"

/** The sounds and the spoken sentence of S09, and the sounds of S05. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class SoundTest {
    private val f = StudyFixture()
    private val exercises = f.content.lesson("l01")!!.exercises

    @After
    fun close() = f.close()

    private fun exercise(handle: SavedStateHandle = SavedStateHandle()) = ExerciseViewModel(f.deps, "l01", handle)

    private fun ExerciseViewModel.question(ready: (ExerciseState.Question) -> Boolean = { true }) =
        awaitReady(state) { it is ExerciseState.Question && ready(it) } as ExerciseState.Question

    /** Answers question [number] and checks it. */
    private fun ExerciseViewModel.give(number: Int, right: Boolean) {
        val question = question { it.number == number && !it.answer.checked }
        val picked = question.exercise.answer(right)
        if (question.exercise is OrderExercise) picked.forEach(::toggleTile) else pick(picked.single())
        question { it.canCheck }
        check()
        question { it.answer.checked }
    }

    private fun pass(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    @Test
    fun `the right sentence is whole for every kind of exercise`() {
        val particle = exercises.first { it is ParticleExercise }
        assertEquals(FIRST_SENTENCE, particle.correctSentence(particle.answer(true)))
        assertEquals(FIRST_SENTENCE, particle.correctSentence(particle.answer(false)))
        val order = exercises.first { it is OrderExercise }
        assertEquals("私はベトナム人です。", order.correctSentence(order.answer(true)))
        assertEquals("私はベトナム人です。", order.correctSentence(order.answer(false)))
        val choice = exercises.first { it is ChoiceExercise }
        assertEquals("私は日本人じゃありません。", choice.correctSentence(choice.answer(true)))
        assertEquals("私は日本人じゃありません。", choice.correctSentence(choice.answer(false)))
    }

    @Test
    fun `another accepted answer is said as the learner gave it`() {
        val particle = ParticleExercise(
            "x", "g", "", listOf(Token("学校"), Token("に", blank = true), Token("行きます"), Token("。")),
            listOf("を", "に", "へ"), listOf("に", "へ"), "",
        )
        assertEquals("学校へ行きます。", particle.correctSentence(listOf(2)))
        assertEquals("学校に行きます。", particle.correctSentence(listOf(0)))
        val order = OrderExercise(
            "x", "g", "", listOf(Token("明日"), Token("私は"), Token("行きます")),
            listOf(listOf(1, 0, 2), listOf(0, 1, 2)), "",
        )
        assertEquals("明日私は行きます。", order.correctSentence(listOf(0, 1, 2)))
        assertEquals("私は明日行きます。", order.correctSentence(listOf(2, 1, 0)))
    }

    @Test
    fun `a right answer chimes, then says the sentence, which can be stopped and heard again`() {
        val model = exercise()
        model.give(1, right = true)
        assertEquals(listOf(Sfx.CORRECT), f.sfx.played)
        assertEquals(emptyList<String>(), f.speaker.spoken)
        pass(ExerciseViewModel.CHIME_MILLIS)
        assertEquals(listOf(FIRST_SENTENCE), f.speaker.spoken)
        model.question { it.audio.state(ExerciseViewModel.SENTENCE) == AudioState.PLAYING }
        model.play()
        model.question { it.audio.state(ExerciseViewModel.SENTENCE) == AudioState.IDLE }
        model.play()
        assertEquals(listOf(FIRST_SENTENCE, FIRST_SENTENCE), f.speaker.spoken)
        // It ends by itself.
        f.speaker.playback.value = Playback()
        model.play()
        assertEquals(3, f.speaker.spoken.size)
    }

    @Test
    fun `a tap before the sentence begins says it once`() {
        val model = exercise()
        model.give(1, right = true)
        model.play()
        pass(2_000)
        assertEquals(listOf(FIRST_SENTENCE), f.speaker.spoken)
        assertTrue(f.speaker.playback.value.playing)
    }

    @Test
    fun `a wrong answer says nothing until asked`() {
        val model = exercise()
        model.give(1, right = false)
        pass(2_000)
        assertEquals(listOf(Sfx.WRONG), f.sfx.played)
        assertEquals(emptyList<String>(), f.speaker.spoken)
        model.play()
        assertEquals(listOf(FIRST_SENTENCE), f.speaker.spoken)
    }

    @Test
    fun `moving on or leaving drops the sentence still to come and stops the one playing`() {
        val model = exercise()
        model.give(1, right = true)
        model.next()
        model.give(2, right = true)
        model.stopAudio()
        pass(2_000)
        assertEquals(emptyList<String>(), f.speaker.spoken)
        model.play()
        assertTrue(f.speaker.playback.value.playing)
        model.next()
        assertEquals(false, f.speaker.playback.value.playing)
    }

    @Test
    fun `nothing is said by itself after process death`() {
        val handle = SavedStateHandle()
        val first = exercise(handle)
        first.give(1, right = true)
        first.stopAudio()
        val restored = exercise(handle)
        restored.question { it.answer.checked }
        pass(2_000)
        assertEquals(emptyList<String>(), f.speaker.spoken)
        assertEquals(listOf(Sfx.CORRECT), f.sfx.played)
        restored.play()
        assertEquals(listOf(FIRST_SENTENCE), f.speaker.spoken)
    }

    @Test
    fun `without a voice there is only the chime`() {
        f.speaker.voice.value = VoiceState.NO_VOICE
        val model = exercise()
        model.give(1, right = true)
        pass(2_000)
        assertEquals(listOf(Sfx.CORRECT), f.sfx.played)
        assertEquals(emptyList<String>(), f.speaker.spoken)
        assertEquals(AudioState.UNAVAILABLE, model.question().audio.state(ExerciseViewModel.SENTENCE))
    }

    @Test
    fun `each next has its sound and the last one the finish`() {
        val model = exercise()
        exercises.indices.forEach { i ->
            model.give(i + 1, right = true)
            model.next()
        }
        awaitReady(model.state) { it is ExerciseState.Result }
        val expected = exercises.indices.flatMap { i ->
            listOf(Sfx.CORRECT, if (i == exercises.lastIndex) Sfx.FINISH else Sfx.NEXT)
        }
        assertEquals(expected, f.sfx.played)
    }

    @Test
    fun `grammar sounds when the point changes and when it is understood`() {
        val model = GrammarViewModel(f.deps, "l01", null, SavedStateHandle())
        awaitReady(model.state)
        model.move(-1)
        assertEquals(emptyList<Sfx>(), f.sfx.played)
        model.move(1)
        awaitReady(model.state) { it.index == 1 }
        model.move(-1)
        awaitReady(model.state) { it.index == 0 }
        model.understood()
        assertEquals(List(3) { Sfx.NEXT }, f.sfx.played)
    }
}

/** The sounds of S08, S13, S14 and the kana quiz. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class PracticeSoundTest {
    private val world = StudyWorld()
    private val speaker = FakeSpeaker()
    private val sfx = FakeSoundEffects()

    @After
    fun close() = world.close()

    /** Chooses every answer; with [right] false the first one is wrong. */
    private fun ComprehensionAttempt.chooseAll(right: Boolean, choose: (String, Int) -> Unit) =
        questions.forEachIndexed { i, question ->
            choose(question.id, if (right || i > 0) question.answer else if (question.answer == 0) 1 else 0)
        }

    @Test
    fun `reading is right only when every answer is`() {
        val model = ReadingViewModel(
            world.content, world.study, FakeAvailability(), world.settings, SavedStateHandle(), "l01", sfx,
        )
        world.observe(model.state)
        val attempt = model.state.await()!!.attempt
        model.check()
        assertEquals(emptyList<Sfx>(), sfx.played)
        attempt.chooseAll(right = false, model::choose)
        model.state.await { it!!.attempt.canCheck }
        model.check()
        assertEquals(listOf(Sfx.WRONG), sfx.played)
        model.state.await { it!!.attempt.checked }
        model.restart()
        model.state.await { !it!!.attempt.checked }
        attempt.chooseAll(right = true, model::choose)
        model.state.await { it!!.attempt.canCheck }
        model.check()
        assertEquals(listOf(Sfx.WRONG, Sfx.CORRECT), sfx.played)
    }

    @Test
    fun `listening is right only when every answer is`() {
        val model = ListeningViewModel(
            world.content, world.study, speaker, FakeAvailability(), world.settings, SavedStateHandle(), "l01", sfx,
        )
        world.observe(model.state)
        val attempt = model.state.await()!!.attempt
        attempt.chooseAll(right = false, model::choose)
        model.state.await { it!!.attempt.canCheck }
        model.check()
        assertEquals(listOf(Sfx.WRONG), sfx.played)
        model.state.await { it!!.attempt.checked }
        model.restart()
        model.state.await { !it!!.attempt.checked }
        attempt.chooseAll(right = true, model::choose)
        model.state.await { it!!.attempt.canCheck }
        model.check()
        assertEquals(listOf(Sfx.WRONG, Sfx.CORRECT), sfx.played)
    }

    @Test
    fun `speaking sounds at each phrase and at the summary`() {
        val model = SpeakViewModel(
            world.content, world.study, speaker, FakeRecognizer(), FakeRecorder(), FakeAvailability(),
            world.settings, SavedStateHandle(), "l01", sfx,
        ) { true }
        world.observe(model.state)
        val total = model.state.await { it.total > 0 }.total
        repeat(total) { model.next() }
        model.state.await { it.summary != null }
        assertEquals(List(total - 1) { Sfx.NEXT } + Sfx.FINISH, sfx.played)
    }

    @Test
    fun `the kana quiz sounds at every answer and finishes at the result`() {
        val model = KanaViewModel(speaker, SavedStateHandle(), sfx) { 1L }
        world.observe(model.state)
        model.start()
        until("a question") { model.state.value is KanaState.Question }
        val total = (model.state.value as KanaState.Question).total
        val expected = mutableListOf<Sfx>()
        for (number in 1..total) {
            until("question $number") { (model.state.value as? KanaState.Question)?.number == number }
            val answer = (model.state.value as KanaState.Question).question.answer
            val right = number != 1
            model.pick(if (right) answer else (answer + 1) % 4)
            model.check()
            model.check()
            model.next()
            expected += if (right) Sfx.CORRECT else Sfx.WRONG
            expected += if (number == total) Sfx.FINISH else Sfx.NEXT
        }
        until("the result") { model.state.value is KanaState.Result }
        assertEquals(expected, sfx.played)
    }
}
