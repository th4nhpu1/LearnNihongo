package app.learnnihongo.ui.kana

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.kana.AllKana
import app.learnnihongo.core.kana.Kana
import app.learnnihongo.core.kana.KanaDirection
import app.learnnihongo.core.kana.KanaGroup
import app.learnnihongo.core.kana.KanaQuestion
import app.learnnihongo.core.kana.KanaQuiz
import app.learnnihongo.core.kana.KanaScript
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.ScreenAudio
import kotlin.random.Random
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface KanaState {
    data class Setup(
        val script: KanaScript,
        val groups: Set<KanaGroup>,
        val direction: KanaDirection,
    ) : KanaState

    data class Question(
        val script: KanaScript,
        val question: KanaQuestion,
        val number: Int,
        val total: Int,
        val picked: Int?,
        val checked: Boolean,
        val audio: AudioUi,
    ) : KanaState

    data class Result(
        val script: KanaScript,
        val correct: Int,
        val total: Int,
        val missed: List<Kana>,
        val audio: AudioUi,
    ) : KanaState
}

/** The key of a kana's speaker button. */
fun speakerKey(kana: Kana) = kana.hiragana

/**
 * The kana refresher (UC11). It only reads and speaks: no lesson part and no review card changes.
 * Everything is kept in [saved], and the quiz is rebuilt from its seed after the process dies.
 */
class KanaViewModel(
    speaker: Speaker,
    private val saved: SavedStateHandle,
    private val sfx: SoundEffects = SoundEffects.Silent,
    private val newSeed: () -> Long = { Random.nextLong() },
) : ViewModel() {
    private val audio = ScreenAudio(speaker)
    private var quiz: Pair<List<Any?>, List<KanaQuestion>>? = null

    private val version = saved.getStateFlow(VERSION, 0)

    val state: StateFlow<KanaState> =
        combine(version, audio.ui) { _, sound -> state(sound) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), state(AudioUi()))

    private val script get() = KanaScript.valueOf(saved[SCRIPT] ?: KanaScript.HIRAGANA.name)
    private val direction get() = KanaDirection.valueOf(saved[DIRECTION] ?: KanaDirection.BOTH.name)
    private val groups: Set<KanaGroup>
        get() = saved.get<Array<String>>(GROUPS)?.map { KanaGroup.valueOf(it) }?.toSet() ?: setOf(KanaGroup.BASIC)

    /** Null while the learner is still choosing. */
    private fun questions(): List<KanaQuestion>? {
        val seed = saved.get<Long>(SEED) ?: return null
        val again = saved.get<Array<String>>(AGAIN)?.toList()
        val key = listOf(seed, again, groups, direction)
        quiz?.takeIf { it.first == key }?.let { return it.second }
        val built = if (again == null) {
            KanaQuiz.build(groups, direction, seed)
        } else {
            KanaQuiz.of(AllKana.filter { it.hiragana in again }, direction, seed)
        }
        quiz = key to built
        return built
    }

    private val answers: IntArray get() = saved[ANSWERS] ?: IntArray(0)

    private fun state(sound: AudioUi): KanaState {
        val questions = questions() ?: return KanaState.Setup(script, groups, direction)
        val answers = answers
        val index = saved.get<Int>(INDEX) ?: 0
        if (index >= questions.size) {
            val missed = questions.filterIndexed { i, q -> answers.getOrNull(i) != q.answer }.map { it.kana }
            return KanaState.Result(script, questions.size - missed.size, questions.size, missed, sound)
        }
        val checked = answers.size > index
        return KanaState.Question(
            script,
            questions[index],
            index + 1,
            questions.size,
            if (checked) answers[index] else saved[PICKED],
            checked,
            sound,
        )
    }

    private fun changed() {
        saved[VERSION] = version.value + 1
    }

    fun script(script: KanaScript) {
        saved[SCRIPT] = script.name
        changed()
    }

    fun toggle(group: KanaGroup) {
        val chosen = if (group in groups) groups - group else groups + group
        saved[GROUPS] = chosen.map { it.name }.toTypedArray()
        changed()
    }

    fun direction(direction: KanaDirection) {
        saved[DIRECTION] = direction.name
        changed()
    }

    fun start() {
        if (groups.isNotEmpty()) begin(again = null)
    }

    /** The same groups, new questions. */
    fun restart() = begin(again = null)

    fun retryMissed() {
        val result = state(AudioUi()) as? KanaState.Result ?: return
        if (result.missed.isNotEmpty()) begin(result.missed.map { it.hiragana }.toTypedArray())
    }

    private fun begin(again: Array<String>?) {
        audio.stop()
        saved[AGAIN] = again
        saved[SEED] = newSeed()
        saved[INDEX] = 0
        saved[ANSWERS] = IntArray(0)
        saved[PICKED] = null
        changed()
    }

    /** Back to the choice of groups. */
    fun choose() {
        audio.stop()
        saved[SEED] = null
        changed()
    }

    fun pick(option: Int) {
        val question = state(AudioUi()) as? KanaState.Question ?: return
        if (question.checked || option !in question.question.options.indices) return
        saved[PICKED] = option
        changed()
    }

    fun check() {
        val question = state(AudioUi()) as? KanaState.Question ?: return
        val picked = question.picked ?: return
        if (question.checked) return
        saved[ANSWERS] = answers + picked
        sfx.play(if (picked == question.question.answer) Sfx.CORRECT else Sfx.WRONG)
        changed()
    }

    fun next() {
        val question = state(AudioUi()) as? KanaState.Question ?: return
        if (!question.checked) return
        audio.stop()
        sfx.play(if (question.number == question.total) Sfx.FINISH else Sfx.NEXT)
        saved[INDEX] = question.number
        saved[PICKED] = null
        changed()
    }

    /** Katakana is sent to the voice: a lone は or へ may be read as the particle. */
    fun play(kana: Kana) = audio.toggle(speakerKey(kana), kana.katakana)

    fun stopAudio() = audio.stop()

    private companion object {
        const val VERSION = "version"
        const val SCRIPT = "script"
        const val GROUPS = "groups"
        const val DIRECTION = "direction"
        const val SEED = "seed"
        const val AGAIN = "again"
        const val INDEX = "index"
        const val PICKED = "picked"
        const val ANSWERS = "answers"
    }
}
