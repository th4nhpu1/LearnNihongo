package app.learnnihongo.ui.kana

import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.kana.KanaDirection
import app.learnnihongo.core.kana.KanaGroup
import app.learnnihongo.core.kana.KanaQuiz
import app.learnnihongo.core.kana.KanaScript
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.ui.study.until
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class KanaViewModelTest {
    private val speaker = FakeSpeaker()
    private val collectors = CoroutineScope(Dispatchers.Main)
    private var seed = 0L

    @After
    fun close() = collectors.cancel()

    private fun model(saved: SavedStateHandle = SavedStateHandle()) =
        KanaViewModel(speaker, saved) { ++seed }.also { model -> collectors.launch { model.state.collect {} } }

    private inline fun <reified T : KanaState> KanaViewModel.on(crossinline predicate: (T) -> Boolean = { true }): T {
        until("${T::class.simpleName}, last was ${state.value}") { (state.value as? T)?.let(predicate) == true }
        return state.value as T
    }

    /** Answers the question shown, rightly or not, and moves on. */
    private fun KanaViewModel.answer(number: Int, right: Boolean) {
        val question = on<KanaState.Question> { it.number == number }
        val answer = question.question.answer
        pick(if (right) answer else (answer + 1) % 4)
        check()
        on<KanaState.Question> { it.checked }
        next()
    }

    @Test
    fun `no group, no quiz`() {
        val model = model()
        model.toggle(KanaGroup.BASIC)
        model.on<KanaState.Setup> { it.groups.isEmpty() }
        model.start()
        model.on<KanaState.Setup>()
    }

    @Test
    fun `a quiz ends with the missed kana, which can be asked again`() {
        val model = model()
        model.script(KanaScript.KATAKANA)
        model.direction(KanaDirection.TO_ROMAJI)
        model.start()
        val first = model.on<KanaState.Question>()
        assertEquals(KanaQuiz.LENGTH, first.total)
        for (number in 1..first.total) model.answer(number, right = number > 2)
        val result = model.on<KanaState.Result>()
        assertEquals(KanaQuiz.LENGTH - 2, result.correct)
        assertEquals(2, result.missed.size)
        model.retryMissed()
        val again = model.on<KanaState.Question>()
        assertEquals(2, again.total)
        model.answer(1, right = true)
        model.answer(2, right = true)
        assertEquals(emptyList<Any>(), model.on<KanaState.Result>().missed)
        model.choose()
        assertEquals(KanaScript.KATAKANA, model.on<KanaState.Setup>().script)
    }

    @Test
    fun `the quiz survives the process and an answer is given once`() {
        val saved = SavedStateHandle()
        val model = model(saved)
        model.start()
        val question = model.on<KanaState.Question>()
        model.pick(question.question.answer)
        model.check()
        model.pick((question.question.answer + 1) % 4)
        val checked = model.on<KanaState.Question> { it.checked }
        val restored = model(saved).on<KanaState.Question>()
        assertEquals(checked.question, restored.question)
        assertEquals(checked.question.answer, restored.picked)
        model.restart()
        assertNotEquals(checked.question, model.on<KanaState.Question> { !it.checked }.question)
    }

    @Test
    fun `the voice is given katakana`() {
        val model = model()
        model.start()
        val kana = model.on<KanaState.Question>().question.kana
        model.play(kana)
        assertEquals(listOf(kana.katakana), speaker.spoken)
    }
}
