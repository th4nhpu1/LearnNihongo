package app.learnnihongo.ui.words

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.hasKanji
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.overview
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.ScreenAudio
import app.learnnihongo.ui.StudyDeps
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One card of the grid. [reading] is the kana of a word written with kanji. */
data class WordCard(
    val id: String,
    val text: String,
    val chars: List<CharUnit>,
    val meaning: String,
    val speech: String,
    val reading: String? = null,
    val on: List<String> = emptyList(),
    val kun: List<String> = emptyList(),
    val wide: Boolean = false,
) {
    val hasReading: Boolean get() = reading != null || on.isNotEmpty() || kun.isNotEmpty()
}

fun vocabCards(content: Content, lessonId: String): List<WordCard> =
    content.lesson(lessonId)?.vocab.orEmpty().mapNotNull { content.vocabById[it] }.map { word ->
        WordCard(
            id = word.id,
            text = word.ja,
            chars = word.ja.map { c ->
                CharUnit(c.toString(), if (c.isKanji()) word.kanji.firstOrNull { it.char == c.toString() }?.hv else null)
            },
            meaning = word.vi,
            speech = word.kana,
            reading = word.kana.takeIf { word.ja.hasKanji() },
            wide = word.ja.length > 2,
        )
    }

fun kanjiCards(content: Content, lessonId: String): List<WordCard> =
    content.lesson(lessonId)?.kanji.orEmpty().mapNotNull { content.kanjiById[it] }.map { kanji ->
        WordCard(
            id = kanji.id,
            text = kanji.char,
            chars = listOf(CharUnit(kanji.char, kanji.hv.firstOrNull())),
            meaning = kanji.vi,
            speech = kanji.kun.firstOrNull() ?: kanji.on.firstOrNull() ?: kanji.char,
            on = kanji.on,
            kun = kanji.kun,
        )
    }

data class WordsState(
    val lessonId: String,
    val lessonLine: String,
    val kanjiTab: Boolean,
    val vocab: List<WordCard>,
    val kanji: List<WordCard>,
    val vocabDone: Boolean,
    val kanjiDone: Boolean,
    /** The open tab was marked just now, so the note about tomorrow still says something new. */
    val justMarked: Boolean,
    val done: Int,
    val total: Int,
    val allReadings: Boolean,
    val revealed: Set<String>,
    /** The list item to start at, per tab. */
    val startAt: Int,
    val audio: AudioUi,
) {
    val cards: List<WordCard> get() = if (kanjiTab) kanji else vocab
    val learned: Boolean get() = if (kanjiTab) kanjiDone else vocabDone
    fun readingShown(card: WordCard) = card.hasReading && (allReadings || card.id in revealed)
}

class WordsViewModel(
    private val deps: StudyDeps,
    private val lessonId: String,
    openKanji: Boolean,
    private val handle: SavedStateHandle,
) : ViewModel() {
    private val audio = ScreenAudio(deps.speaker)
    private val kanjiTab = handle.getStateFlow(TAB, openKanji)
    /** Null until the learner uses the switch here: then the setting decides. */
    private val allReadings = handle.getStateFlow<Boolean?>(ALL_READINGS, null)
    private val revealed = handle.getStateFlow(REVEALED, arrayListOf<String>())
    private val justMarked = handle.getStateFlow(MARKED, arrayListOf<String>())

    /** Null until the saved place has been read. */
    private val startAt = MutableStateFlow<Int?>(null)
    private var content: Content? = null

    init {
        viewModelScope.launch {
            val opened = deps.study.lastOpened.first()
            val start = opened?.takeIf { it.lessonId == lessonId && it.part == part() }?.position ?: 0
            startAt.value = start
            deps.study.setLastOpened(LastOpened(lessonId, part(), start))
        }
    }

    private fun part(kanji: Boolean = kanjiTab.value) = if (kanji) LessonPart.KANJI else LessonPart.VOCABULARY

    private data class Ui(val kanji: Boolean, val all: Boolean, val revealed: List<String>, val marked: List<String>, val start: Int?)

    private val readings = combine(allReadings, deps.settings) { chosen, settings -> chosen ?: settings.alwaysShowFurigana }

    private val ui = combine(kanjiTab, readings, revealed, justMarked, startAt) { k, a, r, m, s -> Ui(k, a, r, m, s) }

    val state: StateFlow<UiState<WordsState>> =
        combine(
            kotlinx.coroutines.flow.flow { emit(deps.content.content()) },
            deps.study.lessons,
            deps.availability.unavailable,
            ui,
            audio.ui,
        ) { result, saved, unavailable, ui, sound ->
            val content = result.getOrNull()
            val lesson = content?.lesson(lessonId)
            this.content = content
            when {
                lesson == null -> UiState.Failed(result.exceptionOrNull()?.message ?: lessonId)
                ui.start == null -> UiState.Loading
                else -> {
                    val overview = overview(lesson, saved, unavailable)
                    val kanji = kanjiCards(content, lessonId)
                    // A lesson without kanji has only the vocabulary.
                    val kanjiTab = ui.kanji && kanji.isNotEmpty()
                    val progress = saved[lessonId] ?: LessonProgress()
                    UiState.Ready(
                        WordsState(
                            lessonId = lessonId,
                            lessonLine = "Bài ${lesson.number}: ${lesson.title}",
                            kanjiTab = kanjiTab,
                            vocab = vocabCards(content, lessonId),
                            kanji = kanji,
                            vocabDone = progress.part(LessonPart.VOCABULARY).done,
                            kanjiDone = progress.part(LessonPart.KANJI).done,
                            justMarked = part(kanjiTab).name in ui.marked,
                            done = overview.done,
                            total = overview.total,
                            allReadings = ui.all,
                            revealed = ui.revealed.toSet(),
                            startAt = ui.start,
                            audio = sound,
                        ),
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun selectTab(kanji: Boolean) {
        if (kanji == kanjiTab.value) return
        audio.stop()
        handle[TAB] = kanji
        startAt.value = 0
        viewModelScope.launch { deps.study.setLastOpened(LastOpened(lessonId, part(kanji), 0)) }
    }

    fun setAllReadings(show: Boolean) {
        handle[ALL_READINGS] = show
        if (!show) handle[REVEALED] = arrayListOf<String>()
    }

    fun toggleReading(id: String) {
        handle[REVEALED] = ArrayList(if (id in revealed.value) revealed.value - id else revealed.value + id)
    }

    fun scrolledTo(position: Int) {
        if (startAt.value == null || position == startAt.value) return
        startAt.value = position
        viewModelScope.launch { deps.study.setLastOpened(LastOpened(lessonId, part(), position)) }
    }

    fun play(card: WordCard) = audio.toggle(card.id, card.speech)

    fun stopAudio() = audio.stop()

    /** "Đánh dấu đã học": the open tab only, and its items join the review. */
    fun markLearned() {
        val content = content ?: return
        val part = part()
        val lesson = content.lesson(lessonId) ?: return
        viewModelScope.launch {
            val ids = if (part == LessonPart.KANJI) lesson.kanji else lesson.vocab
            deps.study.markLearned(lessonId, part, deps.shape(content, lessonId), ids)
            handle[MARKED] = ArrayList(justMarked.value + part.name)
        }
    }

    private companion object {
        const val TAB = "kanjiTab"
        const val ALL_READINGS = "allReadings"
        const val REVEALED = "revealed"
        const val MARKED = "marked"
    }
}
