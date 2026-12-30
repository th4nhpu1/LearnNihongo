package app.learnnihongo.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.ReviewState
import app.learnnihongo.core.srs.Scheduler
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.data.currentLesson
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One card as S10 shows it. */
data class CardUi(
    /** Changes with every card shown, also when the same card comes back. */
    val serial: String,
    val kind: ItemKind,
    /** Vietnamese on the front. */
    val recall: Boolean,
    /** The written word or kanji, each character with its Hán Việt. */
    val chars: List<CharUnit>,
    val meaning: String,
    /** Words: the kana above the word. */
    val reading: String? = null,
    /** Kanji: its readings. */
    val on: List<String> = emptyList(),
    val kun: List<String> = emptyList(),
    val speak: String,
    val detailKind: String,
    val detailId: String,
    /** Days until the next review, by button. */
    val intervals: Map<Grade, Int>,
    val logSize: Int,
    val flipped: Boolean = false,
)

sealed interface ReviewBody {
    data class Asking(val card: CardUi) : ReviewBody

    data class Summary(
        val reviewed: Int,
        val forgotten: Int,
        val stillDue: Int,
        val lessonId: String,
        val nextPart: LessonPart?,
    ) : ReviewBody

    /** [nextDue] is "ngày mai" or a date; null when no card is scheduled. */
    data class NothingDue(val hasCards: Boolean, val nextDue: String?, val nextCount: Int) : ReviewBody
}

data class ReviewUi(
    val body: ReviewBody,
    val done: Int = 0,
    val total: Int = 0,
    val canUndo: Boolean = false,
    val voice: Boolean = true,
)

fun reviewUi(
    content: Content,
    state: ReviewState,
    lessons: Map<String, LessonProgress>,
    calendar: StudyCalendar,
    flippedSerial: String,
    voice: Boolean,
): ReviewUi {
    val scheduler = Scheduler(calendar)
    val session = state.session
    val card = scheduler.currentCard(state)
    if (session == null) {
        val overview = scheduler.overview(state)
        val today = calendar.today()
        val next = overview.nextDue?.let {
            if (it == today.plusDays(1)) "ngày mai" else it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }
        return ReviewUi(ReviewBody.NothingDue(overview.totalCards > 0, next, overview.nextDueCount))
    }
    val total = (session.log.map { it.entry.key } + session.queue.map { it.key }).distinct().size
    val done = total - session.queue.size
    if (card == null) {
        val summary = scheduler.summary(state)
        val current = currentLesson(content.lessons, lessons)
        return ReviewUi(
            ReviewBody.Summary(summary.reviewed, summary.forgotten, summary.stillDue, current.lesson.id, current.next),
            done, total, scheduler.canUndo(state), voice,
        )
    }
    val serial = serialOf(state)
    val intervals = scheduler.preview(state)
    val id = card.key.itemId
    val vocab = content.vocabById[id]
    val kanji = content.kanjiById[id]
    val ui = if (card.kind == ItemKind.KANJI && kanji != null) {
        CardUi(
            serial = serial,
            kind = card.kind,
            recall = false,
            chars = listOf(CharUnit(kanji.char, kanji.hv.joinToString(", ").ifEmpty { null })),
            meaning = kanji.vi,
            on = kanji.on,
            kun = kanji.kun,
            speak = kanji.kun.firstOrNull() ?: kanji.on.firstOrNull() ?: kanji.char,
            detailKind = "kanji",
            detailId = id,
            intervals = intervals,
            logSize = session.log.size,
            flipped = serial == flippedSerial,
        )
    } else {
        // The repository leaves out cards of items the content lost; the id stands in if one slips through.
        val written = vocab?.ja ?: id
        CardUi(
            serial = serial,
            kind = card.kind,
            recall = card.key.direction == Direction.RECALL,
            chars = rubyWord(Token(written, vocab = vocab?.id), content).chars,
            meaning = vocab?.vi.orEmpty(),
            reading = vocab?.kana?.takeIf { it != written },
            speak = vocab?.kana ?: written,
            detailKind = "word",
            detailId = id,
            intervals = intervals,
            logSize = session.log.size,
            flipped = serial == flippedSerial,
        )
    }
    return ReviewUi(ReviewBody.Asking(ui), done, total, scheduler.canUndo(state), voice)
}

private fun serialOf(state: ReviewState): String {
    val session = state.session ?: return ""
    val key = session.queue.firstOrNull()?.key ?: return ""
    return "${key.itemId}|${key.direction}|${session.log.size}"
}

class ReviewViewModel(
    content: ContentRepository,
    private val study: StudyRepository,
    private val speaker: Speaker,
    calendar: StudyCalendar,
    private val saved: SavedStateHandle,
) : ViewModel() {
    /** False until the session to show exists, so that the last one does not flash by. */
    private val ready = MutableStateFlow(false)
    private var busy = false

    val state: StateFlow<UiState<ReviewUi>> =
        combine(
            flow { emit(content.content()) },
            combine(study.reviewState, study.lessons, ::Pair),
            saved.getStateFlow(FLIPPED, ""),
            speaker.voice,
            ready,
        ) { loaded, (review, lessons), flipped, voice, isReady ->
            loaded.fold(
                onSuccess = {
                    if (!isReady) UiState.Loading
                    else UiState.Ready(reviewUi(it, review, lessons, calendar, flipped, voice == VoiceState.READY))
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init {
        viewModelScope.launch {
            // After process death the summary must stay, not turn into a new session.
            if (saved.get<Boolean>(STARTED) != true) {
                study.resumeOrStartReview()
                saved[STARTED] = true
            }
            ready.value = true
        }
    }

    fun flip() {
        val card = card() ?: return
        saved[FLIPPED] = card.serial
    }

    /** [logSize] is that of the card on screen: a second tap on the same card does nothing. */
    fun grade(grade: Grade, logSize: Int) = once {
        study.grade(grade, logSize)
    }

    fun undo() = once {
        // The card that comes back was answered already, so it shows its back.
        saved[FLIPPED] = serialOf(study.undoGrade())
    }

    fun another() = once {
        study.startReview()
    }

    fun play() {
        card()?.let { speaker.speak(it.speak, speaker.preferredSpeed) }
    }

    fun stopAudio() = speaker.stop()

    override fun onCleared() = speaker.stop()

    private fun card(): CardUi? = ((state.value as? UiState.Ready)?.data?.body as? ReviewBody.Asking)?.card

    private fun once(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        speaker.stop()
        viewModelScope.launch {
            try {
                block()
            } finally {
                busy = false
            }
        }
    }

    private companion object {
        const val FLIPPED = "flipped"
        const val STARTED = "started"
    }
}
