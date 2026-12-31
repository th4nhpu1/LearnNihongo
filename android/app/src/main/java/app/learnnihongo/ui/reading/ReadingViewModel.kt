package app.learnnihongo.ui.reading

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Question
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.core.lesson.ComprehensionQuestion
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.data.ComprehensionRecord
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Availability
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.components.WordInfo
import app.learnnihongo.ui.components.wordInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SentenceUi(
    val id: String,
    val words: List<RubyWord>,
    val vi: String,
    /** The numbers of the questions this sentence answers; shown after checking. */
    val answers: List<Int> = emptyList(),
)

/** A tapped word, listed with the results so that it can be added to the review cards. */
data class TappedWord(val id: String, val ja: String, val kana: String, val vi: String, val added: Boolean)

/** A word the text glosses because it is not taught. */
data class Gloss(val ja: String, val kana: String?, val vi: String)

data class ReadingUi(
    val title: String,
    val sentences: List<SentenceUi>,
    val glosses: List<Gloss>,
    val questions: List<Question>,
    val attempt: ComprehensionAttempt,
    /** The translation is on screen. */
    val translation: Boolean = false,
    /** The word of the popup, as "sentenceId:index". */
    val selected: String? = null,
    val popup: WordInfo? = null,
    val tapped: List<TappedWord> = emptyList(),
    val alwaysFurigana: Boolean = false,
    /** The sentence to open at. */
    val position: Int = 0,
)

fun comprehensionQuestions(questions: List<Question>) = questions.map { ComprehensionQuestion(it.id, it.answer) }

fun readingUi(
    content: Content,
    lessonId: String,
    record: ComprehensionRecord?,
    selected: String?,
    showTranslation: Boolean,
    inDeck: Set<String>,
    alwaysFurigana: Boolean,
): ReadingUi? {
    val reading = content.lesson(lessonId)?.reading ?: return null
    if (reading.questions.isEmpty()) return null
    val attempt = record?.attempt ?: ComprehensionAttempt(comprehensionQuestions(reading.questions))
    val sentences = reading.sentences.map { sentence ->
        SentenceUi(
            sentence.id,
            sentence.ja.map { rubyWord(it, content) },
            sentence.vi,
            reading.questions.indices.filter { reading.questions[it].evidence == sentence.id }.map { it + 1 },
        )
    }
    val popup = selected?.let { key ->
        val sentence = reading.sentences.firstOrNull { it.id == key.substringBefore(':') }
        sentence?.ja?.getOrNull(key.substringAfter(':').toInt())?.let { wordInfo(it, content) }
    }
    return ReadingUi(
        title = reading.title,
        sentences = sentences,
        glosses = reading.sentences.flatMap { it.ja }.filter { it.vi != null }.distinctBy { it.t }
            .map { Gloss(it.t, it.kana?.takeIf { kana -> kana != it.t }, it.vi!!) },
        questions = reading.questions,
        attempt = attempt,
        translation = showTranslation && attempt.translationVisible,
        selected = selected,
        popup = popup,
        tapped = attempt.tappedWords.mapNotNull { content.vocabById[it] }
            .map { TappedWord(it.id, it.ja, it.kana, it.vi, it.id in inDeck) },
        alwaysFurigana = alwaysFurigana,
        position = record?.position ?: 0,
    )
}

class ReadingViewModel(
    private val contentRepository: ContentRepository,
    private val study: StudyRepository,
    private val availability: Availability,
    settings: SettingsStore,
    private val saved: SavedStateHandle,
    private val lessonId: String,
    private val sfx: SoundEffects = SoundEffects.Silent,
) : ViewModel() {
    private val content = MutableStateFlow<Result<Content>?>(null)

    private val questions: List<ComprehensionQuestion>
        get() = comprehensionQuestions(content.value?.getOrNull()?.lesson(lessonId)?.reading?.questions.orEmpty())

    private val record = MutableStateFlow<Pair<Boolean, ComprehensionRecord?>>(false to null)

    val state: StateFlow<UiState<ReadingUi?>> =
        combine(
            combine(content, record, ::Pair),
            saved.getStateFlow<String?>(SELECTED, null),
            saved.getStateFlow(TRANSLATION, false),
            study.reviewState,
            settings.settings,
        ) { (loaded, record), selected, translation, review, prefs ->
            when {
                loaded == null || !record.first -> UiState.Loading
                loaded.isFailure -> UiState.Failed(loaded.exceptionOrNull()?.message.orEmpty())
                else -> UiState.Ready(
                    readingUi(
                        loaded.getOrThrow(), lessonId, record.second, selected, translation,
                        review.cards.keys.map { it.itemId }.toSet(), prefs.alwaysShowFurigana,
                    ),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init {
        viewModelScope.launch {
            val loaded = contentRepository.content()
            content.value = loaded
            val asked = questions
            if (asked.isEmpty()) {
                record.value = true to null
                return@launch
            }
            study.setLastOpened(LastOpened(lessonId, LessonPart.READING, 0))
            study.comprehension(lessonId, LessonPart.READING, asked).collect {
                record.value = true to it
            }
        }
    }

    private fun change(change: (ComprehensionAttempt) -> ComprehensionAttempt) {
        val asked = questions
        if (asked.isEmpty()) return
        viewModelScope.launch {
            val lesson = content.value?.getOrNull()?.lesson(lessonId) ?: return@launch
            val shape = LessonShape.of(lesson.kanji.isNotEmpty(), availability.unavailable.first())
            study.updateComprehension(lessonId, LessonPart.READING, asked, shape, change)
        }
    }

    fun choose(questionId: String, option: Int) = change { it.choose(questionId, option) }

    fun check() {
        saved[TRANSLATION] = false
        saved[SELECTED] = null
        record.value.second?.attempt?.takeIf { it.canCheck }?.let { attempt ->
            sfx.play(if (attempt.questions.all { attempt.isCorrect(it.id) }) Sfx.CORRECT else Sfx.WRONG)
        }
        change { it.check() }
    }

    fun toggleTranslation() {
        val show = !(saved.get<Boolean>(TRANSLATION) ?: false)
        saved[TRANSLATION] = show
        // Asked before checking: noted with the attempt (UC16 2c).
        if (show) change { it.showTranslation() }
    }

    /** One popup at a time; tapping the same word again closes it. */
    fun tap(sentenceId: String, index: Int) {
        val key = "$sentenceId:$index"
        if (saved.get<String>(SELECTED) == key) {
            close()
            return
        }
        saved[SELECTED] = key
        val token = content.value?.getOrNull()?.lesson(lessonId)?.reading?.sentences
            ?.firstOrNull { it.id == sentenceId }?.ja?.getOrNull(index)
        token?.vocab?.let { word -> change { it.tapWord(word) } }
    }

    fun close() {
        saved[SELECTED] = null
    }

    fun add(wordId: String) {
        viewModelScope.launch { study.addToReview(wordId, ItemKind.WORD) }
    }

    fun restart() {
        saved[TRANSLATION] = false
        saved[SELECTED] = null
        viewModelScope.launch { study.restartComprehension(lessonId, LessonPart.READING) }
    }

    /** The first sentence in view. */
    fun position(sentence: Int) {
        viewModelScope.launch {
            study.saveReadingPosition(lessonId, sentence)
            study.setLastOpened(LastOpened(lessonId, LessonPart.READING, sentence))
        }
    }

    private companion object {
        const val SELECTED = "selected"
        const val TRANSLATION = "translation"
    }
}
