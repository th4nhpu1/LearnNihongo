package app.learnnihongo.ui

import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.LastOpened
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.detail.DetailViewModel
import app.learnnihongo.ui.detail.detail
import app.learnnihongo.ui.exercise.ExerciseState
import app.learnnihongo.ui.exercise.ExerciseViewModel
import app.learnnihongo.ui.grammar.GrammarViewModel
import app.learnnihongo.ui.today.todayState
import app.learnnihongo.ui.words.WordsState
import app.learnnihongo.ui.words.WordsViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The right answer of an exercise, or a wrong one, as the screen would pick it. */
fun Exercise.answer(right: Boolean): List<Int> = when (this) {
    is ParticleExercise -> listOf(options.indexOfFirst { (it in answers) == right })
    is ChoiceExercise -> listOf(options.indices.first { (it in answers) == right })
    is OrderExercise -> if (right) answers.first() else answers.first().reversed()
}

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class StudyViewModelsTest {
    private val f = StudyFixture()
    private val lesson = f.content.lesson("l01")!!

    @After
    fun close() = f.close()

    private fun saved() = runBlocking { f.study.lessons.first()["l01"] ?: LessonProgress() }
    private fun cards() = runBlocking { f.study.reviewState.first().cards.keys.map { it.itemId }.toSet() }
    private fun opened() = runBlocking { f.study.lastOpened.first() }

    // S15

    private fun words(kanji: Boolean, handle: SavedStateHandle = SavedStateHandle()) =
        WordsViewModel(f.deps, "l01", kanji, handle)

    @Test
    fun `marking learns the open tab only and queues its items`() {
        val model = words(kanji = true)
        val before: WordsState = awaitReady(model.state)
        assertFalse(before.learned)
        assertEquals(8, before.cards.size)
        model.markLearned()
        val after = awaitReady(model.state) { it.kanjiDone && it.justMarked }
        assertFalse(after.vocabDone)
        assertEquals(lesson.kanji.toSet(), cards())
        assertFalse(saved().part(LessonPart.VOCABULARY).done)
    }

    @Test
    fun `a part learned before is shown as learned without the note`() {
        words(kanji = false).let { awaitReady(it.state); it.markLearned(); awaitReady(it.state) { s -> s.vocabDone } }
        val again = awaitReady(words(kanji = false).state)
        assertTrue(again.learned)
        assertFalse(again.justMarked)
    }

    @Test
    fun `tab, readings and place survive process death`() {
        val handle = SavedStateHandle()
        val model = words(kanji = true, handle)
        awaitReady(model.state)
        model.selectTab(false)
        model.toggleReading("v-sensei")
        awaitReady(model.state) { !it.kanjiTab && "v-sensei" in it.revealed }
        model.scrolledTo(4)
        awaitUntil("place saved") { opened() == LastOpened("l01", LessonPart.VOCABULARY, 4) }
        val restored = awaitReady(words(kanji = true, handle).state)
        assertFalse(restored.kanjiTab)
        assertTrue(restored.readingShown(restored.vocab.first { it.id == "v-sensei" }))
        assertEquals(4, restored.startAt)
    }

    @Test
    fun `without a voice the buttons are off and nothing is spoken`() {
        f.speaker.voice.value = VoiceState.NO_VOICE
        val model = words(kanji = false)
        val state = awaitReady(model.state)
        assertTrue(state.audio.unavailable)
        model.play(state.cards.first())
        assertEquals(emptyList<String>(), f.speaker.spoken)
    }

    // S05

    @Test
    fun `grammar keeps the point, and understanding it marks the part`() {
        val model = GrammarViewModel(f.deps, "l01", null, SavedStateHandle())
        assertEquals(0, awaitReady(model.state).index)
        model.move(1)
        awaitReady(model.state) { it.index == 1 }
        model.move(1)
        awaitReady(model.state) { it.index == 2 }
        awaitUntil("place saved") { opened() == LastOpened("l01", LessonPart.GRAMMAR, 2) }
        val again = GrammarViewModel(f.deps, "l01", null, SavedStateHandle())
        assertEquals(2, awaitReady(again.state).index)
        again.move(5)
        assertTrue(awaitReady(again.state) { it.index == 4 }.last)
        again.understood()
        awaitUntil("part done") { saved().part(LessonPart.GRAMMAR).done }
    }

    @Test
    fun `looking up a rule neither moves the saved place nor marks anything`() {
        runBlocking { f.study.setLastOpened(LastOpened("l01", LessonPart.EXERCISES)) }
        val model = GrammarViewModel(f.deps, "l01", "g-mo", SavedStateHandle())
        val state = awaitReady(model.state)
        assertEquals("g-mo", state.point.id)
        assertTrue(state.lookup)
        assertEquals(LastOpened("l01", LessonPart.EXERCISES), opened())
    }

    // S06

    @Test
    fun `detail adds to review once`() {
        val model = DetailViewModel(f.deps, "v-sensei")
        assertFalse(awaitReady(model.state).added)
        model.add()
        assertTrue(awaitReady(model.state) { it.added }.added)
        assertEquals(setOf("v-sensei"), cards())
    }

    @Test
    fun `detail follows the special cases of UC04`() {
        val sensei = detail(f.content, "v-sensei")!!
        assertEquals("tiên sinh", sensei.hanViet)
        assertTrue(sensei.falseFriend != null)
        assertNull(detail(f.content, "v-nihonjin")!!.hanViet)
        assertTrue(detail(f.content, "v-nihonjin")!!.hanVietByCharacterOnly)
        assertTrue(detail(f.content, "v-hai")!!.kanji.isEmpty())
        assertNull(detail(f.content, "v-hai")!!.reading)
        val saki = detail(f.content, "k-先")!!
        assertEquals(listOf("tiên", "tiến"), saki.kanji.single().hanViet)
        assertTrue(saki.kanji.single().writable)
        assertNull(detail(f.content, "v-none"))
    }

    // S09

    private fun exercise(handle: SavedStateHandle = SavedStateHandle()) = ExerciseViewModel(f.deps, "l01", handle)

    private fun ExerciseViewModel.question(number: Int? = null, again: Boolean = false) =
        awaitReady(state) { it is ExerciseState.Question && (number == null || it.number == number) && it.again == again }
            as ExerciseState.Question

    private fun ExerciseViewModel.give(question: ExerciseState.Question, right: Boolean) {
        val picked = question.exercise.answer(right)
        if (question.exercise is OrderExercise) picked.forEach(::toggleTile) else pick(picked.single())
        awaitReady(state) { it is ExerciseState.Question && it.canCheck }
        check()
        val checked = awaitReady(state) { it is ExerciseState.Question && it.answer.checked } as ExerciseState.Question
        assertEquals(right, checked.correct)
    }

    @Test
    fun `wrong questions come once more and the score counts first answers`() {
        val model = exercise()
        lesson.exercises.indices.forEach { i ->
            val question = model.question(i + 1)
            assertFalse(question.canCheck)
            model.give(question, right = i != 0)
            model.next()
        }
        val retry = model.question(1, again = true)
        model.give(retry, right = true)
        model.next()
        val result = awaitReady(model.state) { it is ExerciseState.Result } as ExerciseState.Result
        assertEquals(11, result.score.correct)
        assertEquals(12, result.score.total)
        assertEquals(listOf("g-wa-desu"), result.revisit.map { it.first })
        assertTrue(result.partDone)
    }

    @Test
    fun `below the pass mark the part stays open and can be retried`() {
        val model = exercise()
        repeat(2) { round ->
            lesson.exercises.indices.forEach { i ->
                model.give(model.question(i + 1, again = round == 1), right = false)
                model.next()
            }
        }
        val result = awaitReady(model.state) { it is ExerciseState.Result } as ExerciseState.Result
        assertFalse(result.score.passed)
        assertFalse(result.partDone)
        model.restart()
        assertEquals(1, model.question(1).number)
    }

    @Test
    fun `an answered question stays on screen after process death`() {
        val handle = SavedStateHandle()
        val model = exercise(handle)
        model.give(model.question(1), right = true)
        awaitUntil("answer saved") { runBlocking { f.study.exercise("l01").first() }!!.firstAnswers.size == 1 }
        val restored = exercise(handle).question(1)
        assertTrue(restored.answer.checked)
    }

    @Test
    fun `a set left unfinished offers to carry on`() {
        val model = exercise()
        model.give(model.question(1), right = true)
        awaitUntil("answer saved") { runBlocking { f.study.exercise("l01").first() }!!.firstAnswers.size == 1 }
        val next = exercise()
        val resume = awaitReady(next.state) { it is ExerciseState.Resume } as ExerciseState.Resume
        assertEquals(1, resume.answered)
        next.resume()
        assertEquals(2, next.question(2).number)
    }

    // Where "Học tiếp" goes

    private val noReview = ReviewOverview(0, 0, 0, null, 0, false)
    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun `continue returns to the unfinished part that was left`() {
        val left = LastOpened("l01", LessonPart.KANJI, 3)
        val state = todayState(f.content, emptyMap(), noReview, today, lastOpened = left)
        assertEquals(LessonPart.KANJI, state.resume)
        assertEquals(LessonPart.KANJI, state.next)
        val done = mapOf("l01" to LessonProgress().markLearned(LessonPart.KANJI, LessonShape.of(true)))
        val after = todayState(f.content, done, noReview, today, lastOpened = left)
        assertNull(after.resume)
        assertEquals(LessonPart.VOCABULARY, after.next)
    }

    @Test
    fun `an unavailable part is neither next nor resumed`() {
        val state = todayState(
            f.content, emptyMap(), noReview, today,
            unavailable = setOf(LessonPart.LISTENING), lastOpened = LastOpened("l01", LessonPart.LISTENING),
        )
        assertNull(state.resume)
        assertEquals(LessonPart.VOCABULARY, state.next)
    }
}
