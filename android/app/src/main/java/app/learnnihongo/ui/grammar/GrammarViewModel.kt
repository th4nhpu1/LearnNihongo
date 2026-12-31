package app.learnnihongo.ui.grammar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.GrammarPoint
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.Sentence
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.data.LastOpened
import app.learnnihongo.device.Sfx
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.ScreenAudio
import app.learnnihongo.ui.StudyDeps
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Example(val words: List<RubyWord>, val meaning: String, val speech: String)

fun example(content: Content, sentence: Sentence) =
    Example(sentence.ja.map { rubyWord(it, content) }, sentence.vi, sentence.ja.spokenText())

data class GrammarState(
    val points: List<GrammarPoint>,
    val index: Int,
    val examples: List<Example>,
    /** Opened from a question of S09: nothing is marked, and leaving goes back to it. */
    val lookup: Boolean,
    val alwaysFurigana: Boolean,
    val audio: AudioUi,
) {
    val point: GrammarPoint get() = points[index]
    val last: Boolean get() = index == points.lastIndex
}

class GrammarViewModel(
    private val deps: StudyDeps,
    private val lessonId: String,
    private val lookupId: String?,
    private val handle: SavedStateHandle,
) : ViewModel() {
    private val audio = ScreenAudio(deps.speaker)
    private var content: Content? = null

    /** -1 until the starting point is known. */
    private val index = MutableStateFlow(handle[INDEX] ?: -1)

    private val understood = Channel<Unit>(Channel.CONFLATED)

    /** Fires once the part is saved, so that S09 opens after it. */
    val toExercises = understood.receiveAsFlow()

    init {
        viewModelScope.launch {
            val lesson = deps.content.content().getOrNull()?.lesson(lessonId) ?: return@launch
            if (index.value < 0) {
                val start = if (lookupId != null) {
                    lesson.grammar.indexOfFirst { it.id == lookupId }
                } else {
                    val done = deps.study.lessons.first()[lessonId]?.part(LessonPart.GRAMMAR)?.done == true
                    deps.study.lastOpened.first()
                        ?.takeIf { !done && it.lessonId == lessonId && it.part == LessonPart.GRAMMAR }
                        ?.position ?: 0
                }
                go(start.coerceIn(0, lesson.grammar.lastIndex))
            } else {
                save(index.value)
            }
        }
    }

    val state: StateFlow<UiState<GrammarState>> =
        combine(flow { emit(deps.content.content()) }, index, deps.settings, audio.ui) { result, index, settings, sound ->
            val content = result.getOrNull()
            val points = content?.lesson(lessonId)?.grammar.orEmpty()
            this.content = content
            when {
                content == null || points.isEmpty() -> UiState.Failed(result.exceptionOrNull()?.message ?: lessonId)
                index < 0 -> UiState.Loading
                else -> UiState.Ready(
                    GrammarState(
                        points = points,
                        index = index,
                        examples = points[index].examples.map { example(content, it) },
                        lookup = lookupId != null,
                        alwaysFurigana = settings.alwaysShowFurigana,
                        audio = sound,
                    ),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private suspend fun save(position: Int) {
        if (lookupId == null) deps.study.setLastOpened(LastOpened(lessonId, LessonPart.GRAMMAR, position))
    }

    private suspend fun go(to: Int) {
        handle[INDEX] = to
        index.value = to
        save(to)
    }

    fun move(by: Int) {
        val points = content?.lesson(lessonId)?.grammar ?: return
        val to = (index.value + by).coerceIn(0, points.lastIndex)
        if (to == index.value) return
        audio.stop()
        deps.sfx.play(Sfx.NEXT)
        viewModelScope.launch { go(to) }
    }

    fun play(example: Int) {
        val sentence = content?.lesson(lessonId)?.grammar?.getOrNull(index.value)?.examples?.getOrNull(example) ?: return
        audio.toggle("${index.value}-$example", sentence.ja.spokenText())
    }

    fun stopAudio() = audio.stop()

    /** "Đã hiểu, làm bài tập" on the last point. */
    fun understood() {
        val content = content ?: return
        deps.sfx.play(Sfx.NEXT)
        viewModelScope.launch {
            val shape = deps.shape(content, lessonId)
            deps.study.updateLesson(lessonId) { it.markGrammarUnderstood(shape) }
            understood.send(Unit)
        }
    }

    private companion object {
        const val INDEX = "index"
    }
}
