package app.learnnihongo.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.isPunctuation
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.lesson.AnswerCheck
import app.learnnihongo.core.lesson.ExerciseQuestion
import app.learnnihongo.core.lesson.ExerciseSession
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.Score
import app.learnnihongo.data.LastOpened
import app.learnnihongo.ui.StudyDeps
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The learner's answer to the shown question. [picked] holds one index for particle and choice,
 * and the tiles in the order placed for an ordering question.
 */
data class Answer(val picked: List<Int> = emptyList(), val checked: Boolean = false)

fun Exercise.canCheck(picked: List<Int>): Boolean = when (this) {
    is OrderExercise -> picked.size == tiles.size
    else -> picked.size == 1
}

fun Exercise.isCorrect(picked: List<Int>): Boolean = canCheck(picked) && when (this) {
    is ParticleExercise -> AnswerCheck.particle(options.getOrNull(picked[0]).orEmpty(), answers)
    is ChoiceExercise -> AnswerCheck.choice(picked[0], answers)
    is OrderExercise -> AnswerCheck.order(tiles.map { it.t }, picked, answers)
}

sealed interface ExerciseState {
    /** 5a: a saved set can be taken up or begun again. */
    data class Resume(val answered: Int, val total: Int) : ExerciseState

    data class Question(
        val exercise: Exercise,
        /** 1-based place in the set. */
        val number: Int,
        val total: Int,
        /** Asked once more because it was wrong. */
        val again: Boolean,
        /** The sentence with its blank, or the tiles; empty for a choice. */
        val words: List<RubyWord>,
        /** The options of a choice question. */
        val sentences: List<List<RubyWord>>,
        /** The first accepted order as text, shown after a wrong ordering. */
        val solution: String,
        val answer: Answer,
        val alwaysFurigana: Boolean,
    ) : ExerciseState {
        val canCheck: Boolean get() = !answer.checked && exercise.canCheck(answer.picked)
        val correct: Boolean get() = exercise.isCorrect(answer.picked)
    }

    data class Result(val score: Score, val revisit: List<Pair<String, String>>, val partDone: Boolean) : ExerciseState
}

private fun questions(content: Content, lessonId: String) =
    content.lesson(lessonId)?.exercises.orEmpty().map { ExerciseQuestion(it.id, it.grammar) }

class ExerciseViewModel(
    private val deps: StudyDeps,
    private val lessonId: String,
    private val handle: SavedStateHandle,
) : ViewModel() {
    // The shown question is kept here, apart from the saved session, which moves on as soon as an
    // answer is checked while the feedback is still on screen.
    private val shown = handle.getStateFlow<String?>(SHOWN, null)
    private val again = handle.getStateFlow(AGAIN, false)
    private val picked = handle.getStateFlow(PICKED, intArrayOf())
    private val checked = handle.getStateFlow(CHECKED, false)

    private var content: Content? = null

    /** The answer being written; "Tiếp tục" waits for it so that the next question is the saved one. */
    private var saving: Job? = null

    init {
        viewModelScope.launch {
            val content = deps.content.content().getOrNull() ?: return@launch
            val questions = questions(content, lessonId)
            if (questions.isEmpty()) return@launch
            deps.study.setLastOpened(LastOpened(lessonId, LessonPart.EXERCISES))
            // Restored after process death: carry on exactly where the screen was.
            if (handle.get<Boolean>(STARTED) == true) return@launch
            val saved = deps.study.exercise(lessonId).first()
            val partly = saved != null && !saved.isFinished && saved.questions == questions && saved.firstAnswers.isNotEmpty()
            if (!partly) begin(deps.study.resumeOrStartExercise(lessonId, questions))
        }
    }

    private data class Ui(val shown: String?, val again: Boolean, val picked: IntArray, val checked: Boolean)

    private val ui = combine(shown, again, picked, checked, ::Ui)

    val state: StateFlow<UiState<ExerciseState>> =
        combine(
            flow { emit(deps.content.content()) },
            deps.study.exercise(lessonId),
            deps.study.lessons,
            deps.settings,
            ui,
        ) { result, session, saved, settings, ui ->
            val content = result.getOrNull()
            this.content = content
            val lesson = content?.lesson(lessonId)
            if (content == null || lesson == null || lesson.exercises.isEmpty()) {
                return@combine UiState.Failed(result.exceptionOrNull()?.message ?: lessonId)
            }
            if (session == null) return@combine UiState.Loading
            val exercise = lesson.exercises.firstOrNull { it.id == ui.shown }
            val started = handle.get<Boolean>(STARTED) == true
            val score = session.score
            when {
                exercise != null -> UiState.Ready(
                    question(content, lesson.exercises, exercise, ui, settings.alwaysShowFurigana),
                )
                started && score != null -> UiState.Ready(
                    ExerciseState.Result(
                        score,
                        session.grammarToRevisit.mapNotNull { id ->
                            lesson.grammar.firstOrNull { it.id == id }?.let { it.id to it.title }
                        },
                        saved[lessonId]?.part(LessonPart.EXERCISES)?.done == true,
                    ),
                )
                !started && !session.isFinished && session.firstAnswers.isNotEmpty() ->
                    UiState.Ready(ExerciseState.Resume(session.firstAnswers.size, session.questions.size))
                else -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun question(content: Content, all: List<Exercise>, exercise: Exercise, ui: Ui, furigana: Boolean) =
        ExerciseState.Question(
            exercise = exercise,
            number = all.indexOfFirst { it.id == exercise.id } + 1,
            total = all.size,
            again = ui.again,
            words = when (exercise) {
                is ParticleExercise -> exercise.ja.map { rubyWord(it, content) }
                is OrderExercise -> exercise.tiles.map { rubyWord(it, content) }
                is ChoiceExercise -> emptyList()
            },
            sentences = (exercise as? ChoiceExercise)?.options?.map { o -> o.map { rubyWord(it, content) } }.orEmpty(),
            solution = (exercise as? OrderExercise)?.let { order ->
                order.answers.first().map { order.tiles[it] }.let { tiles ->
                    tiles.spokenText() + if (tiles.lastOrNull()?.isPunctuation() == true) "" else "。"
                }
            }.orEmpty(),
            answer = Answer(ui.picked.toList(), ui.checked),
            alwaysFurigana = furigana,
        )

    private fun show(session: ExerciseSession) {
        handle[PICKED] = intArrayOf()
        handle[CHECKED] = false
        handle[AGAIN] = session.isRetry
        handle[SHOWN] = session.current?.id
    }

    private fun begin(session: ExerciseSession) {
        handle[STARTED] = true
        show(session)
    }

    fun resume() {
        val content = content ?: return
        viewModelScope.launch { begin(deps.study.resumeOrStartExercise(lessonId, questions(content, lessonId))) }
    }

    /** "Làm lại": a new set. A completion already earned stays. */
    fun restart() {
        val content = content ?: return
        viewModelScope.launch { begin(deps.study.restartExercise(lessonId, questions(content, lessonId))) }
    }

    private fun current(): Exercise? = content?.lesson(lessonId)?.exercises?.firstOrNull { it.id == shown.value }

    /** Particle and choice: one option. */
    fun pick(option: Int) {
        if (!checked.value) handle[PICKED] = intArrayOf(option)
    }

    /** Ordering: places a tile, or takes a placed one back. */
    fun toggleTile(tile: Int) {
        if (checked.value) return
        val now = picked.value
        handle[PICKED] = if (tile in now) now.filter { it != tile }.toIntArray() else now + tile
    }

    fun check() {
        val exercise = current() ?: return
        val content = content ?: return
        val answer = picked.value.toList()
        if (checked.value || !exercise.canCheck(answer)) return
        handle[CHECKED] = true
        val retry = again.value
        saving = viewModelScope.launch {
            deps.study.answerExercise(
                lessonId, exercise.id, retry, exercise.isCorrect(answer), deps.shape(content, lessonId),
            )
        }
    }

    fun next() {
        if (!checked.value) return
        viewModelScope.launch {
            saving?.join()
            deps.study.exercise(lessonId).first()?.let(::show)
        }
    }

    private companion object {
        const val STARTED = "started"
        const val SHOWN = "shown"
        const val AGAIN = "again"
        const val PICKED = "picked"
        const val CHECKED = "checked"
    }
}
