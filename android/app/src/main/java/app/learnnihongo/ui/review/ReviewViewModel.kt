package app.learnnihongo.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.CardKey
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.IntervalLadder
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.srs.ReviewSession
import app.learnnihongo.core.srs.ReviewState
import app.learnnihongo.core.srs.Scheduler
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.srs.gradeOf
import app.learnnihongo.core.srs.wordChoices
import app.learnnihongo.core.strokes.CharacterPractice
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.core.strokes.WritingResult
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.data.currentLesson
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.write.WriteUi
import app.learnnihongo.ui.write.drawn
import app.learnnihongo.ui.write.hinted
import app.learnnihongo.ui.write.orderRequested
import app.learnnihongo.ui.write.orderShown
import app.learnnihongo.ui.write.touched
import app.learnnihongo.ui.write.writeUi
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One answer to tap; [id] is the word it belongs to. */
data class Choice(val id: String, val text: String)

/** How a card is asked. */
sealed interface Ask {
    /** A word: the right choice has the id of the card's own word. [recall] asks for the Japanese. */
    data class Choose(val recall: Boolean, val choices: List<Choice>) : Ask

    /** A kanji, written from memory. */
    data class Write(val ui: WriteUi) : Ask

    /** A kanji without stroke data, or a word with nothing to choose from: the learner says it. */
    data object Tell : Ask
}

data class AnswerUi(
    val grade: Grade,
    /** The id of the tapped choice. */
    val picked: String? = null,
    /** Set when the whole character was written. */
    val written: WritingResult? = null,
    /** Days until the next review; null when the card comes back in this session. */
    val days: Int?,
    /** False for the moment until the grade is in the database. */
    val saved: Boolean,
    /** No card is left after this one. */
    val last: Boolean,
) {
    val correct: Boolean get() = grade != Grade.QUEN
}

/** One card as S10 shows it: a question, and with [answer] its result. */
data class CardUi(
    /** Changes with every card shown, also when the same card comes back. */
    val serial: String,
    val key: CardKey,
    /** How many grades the session had when the card was asked. */
    val logSize: Int,
    val kind: ItemKind,
    val word: String,
    val meaning: String,
    /** Words: the kana, when the word is not written in it. */
    val reading: String? = null,
    /** Kanji: its readings. */
    val on: List<String> = emptyList(),
    val kun: List<String> = emptyList(),
    val speak: String,
    val detailKind: String,
    val detailId: String,
    val ask: Ask,
    val answer: AnswerUi? = null,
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

/**
 * The answer still on screen. The saved session has moved on to the next card by then, so this is kept in
 * the saved state until "Tiếp tục".
 */
internal data class Given(
    val logSize: Int,
    val key: CardKey,
    val grade: Grade,
    val picked: String? = null,
    val written: WritingResult? = null,
) {
    val serial: String get() = serialOf(key, logSize)

    fun save(): Array<String> = arrayOf(
        "$logSize", key.itemId, key.direction.name, grade.name, picked.orEmpty(),
        written?.let { "${it.mistakes},${it.hintsUsed},${it.skippedStrokes}" }.orEmpty(),
    )

    companion object {
        fun load(saved: Array<String>): Given {
            val written = saved[5].takeIf { it.isNotEmpty() }?.split(",")?.map { it.toInt() }
            return Given(
                saved[0].toInt(),
                CardKey(saved[1], Direction.valueOf(saved[2])),
                Grade.valueOf(saved[3]),
                saved[4].ifEmpty { null },
                written?.let { (mistakes, hints, skipped) -> WritingResult(WritingMode.MEMORY, mistakes, hints, skipped) },
            )
        }
    }
}

/** The character being written on the card [serial]. A half-written one is not saved (UC05 5a). */
internal data class Writing(
    val serial: String,
    val ui: WriteUi,
    /** Slips made before "Viết lại chữ": starting again does not take them back. */
    val earlier: WritingResult = WritingResult(WritingMode.MEMORY, 0, 0, 0),
) {
    /** All slips up to now, whether or not the character is complete. */
    val slips: WritingResult
        get() = WritingResult(
            WritingMode.MEMORY,
            earlier.mistakes + ui.practice.mistakes,
            earlier.hintsUsed + (ui.practice.hintedStrokes + ui.practice.replayedStrokes).size,
            earlier.skippedStrokes + ui.practice.skippedStrokes.size,
        )
}

private fun serialOf(key: CardKey, logSize: Int) = "${key.itemId}|${key.direction}|$logSize"

/** Whether [given] still belongs to this session: just before its grade is saved, or just after. */
private fun ReviewSession.holds(given: Given): Boolean = when (log.size) {
    given.logSize -> queue.firstOrNull()?.key == given.key
    given.logSize + 1 -> log.last().entry.key == given.key
    else -> false
}

internal fun reviewUi(
    content: Content,
    state: ReviewState,
    lessons: Map<String, LessonProgress>,
    calendar: StudyCalendar,
    given: Given?,
    writing: Writing?,
    voice: Boolean,
): ReviewUi {
    val scheduler = Scheduler(calendar)
    val session = state.session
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
    val shown = given?.takeIf { it.key in state.cards && session.holds(it) }
    val card = if (shown != null) state.cards.getValue(shown.key) else scheduler.currentCard(state)
    if (card == null) {
        val summary = scheduler.summary(state)
        val current = currentLesson(content.lessons, lessons)
        return ReviewUi(
            ReviewBody.Summary(summary.reviewed, summary.forgotten, summary.stillDue, current.lesson.id, current.next),
            done, total, scheduler.canUndo(state), voice,
        )
    }
    val answer = shown?.let {
        val saved = session.log.size > it.logSize
        AnswerUi(
            grade = it.grade,
            picked = it.picked,
            written = it.written,
            days = when {
                it.grade == Grade.QUEN -> null
                saved -> IntervalLadder.DAYS[card.step]
                else -> scheduler.preview(state).getValue(it.grade)
            },
            saved = saved,
            last = saved && session.isFinished,
        )
    }
    val logSize = shown?.logSize ?: session.log.size
    val ui = cardUi(content, card.key, card.kind, logSize, session.day.toEpochDay(), answer, writing)
    return ReviewUi(ReviewBody.Asking(ui), done, total, canUndo = answer != null, voice = voice)
}

private fun cardUi(
    content: Content,
    key: CardKey,
    kind: ItemKind,
    logSize: Int,
    day: Long,
    answer: AnswerUi?,
    writing: Writing?,
): CardUi {
    val id = key.itemId
    val serial = serialOf(key, logSize)
    val kanji = content.kanjiById[id]
    if (kind == ItemKind.KANJI && kanji != null) {
        return CardUi(
            serial = serial,
            key = key,
            logSize = logSize,
            kind = kind,
            word = kanji.char,
            meaning = kanji.vi,
            on = kanji.on,
            kun = kanji.kun,
            speak = kanji.kun.firstOrNull() ?: kanji.on.firstOrNull() ?: kanji.char,
            detailKind = "kanji",
            detailId = id,
            ask = writeAsk(content, kanji.char, answer != null, writing?.takeIf { it.serial == serial }),
            answer = answer,
        )
    }
    // The repository leaves out cards of items the content lost; the id stands in if one slips through.
    val vocab = content.vocabById[id]
    val written = vocab?.ja ?: id
    val recall = key.direction == Direction.RECALL
    // The same showing of the card gives the same choices, also after process death.
    val choices = vocab?.let { wordChoices(content, it, day * 31 + serial.hashCode()) }.orEmpty()
    return CardUi(
        serial = serial,
        key = key,
        logSize = logSize,
        kind = kind,
        word = written,
        meaning = vocab?.vi.orEmpty(),
        reading = vocab?.kana?.takeIf { it != written },
        speak = vocab?.kana ?: written,
        detailKind = "word",
        detailId = id,
        ask = if (choices.size > 1) {
            Ask.Choose(recall, choices.map { Choice(it.id, if (recall) it.ja else it.vi) })
        } else {
            Ask.Tell
        },
        answer = answer,
    )
}

private fun writeAsk(content: Content, char: String, answered: Boolean, writing: Writing?): Ask {
    val paths = content.strokes[char]
    if (paths.isNullOrEmpty()) return Ask.Tell
    if (writing != null && !answered) return Ask.Write(writing.ui)
    val practice = CharacterPractice(paths.map(KanjiVgPath::parse), WritingMode.MEMORY)
    // An answered card shows the whole character, however far the learner got.
    val shown = if (answered) practice.copy(doneStrokes = practice.strokes.size) else practice
    val ui = writeUi(content, char, shown, index = 0, count = 1, single = true)
    return Ask.Write(ui.copy(demo = writing?.ui?.demo ?: 0))
}

private fun UiState<ReviewUi>.card(): CardUi? = ((this as? UiState.Ready)?.data?.body as? ReviewBody.Asking)?.card

class ReviewViewModel(
    content: ContentRepository,
    private val study: StudyRepository,
    private val speaker: Speaker,
    calendar: StudyCalendar,
    private val saved: SavedStateHandle,
    private val sfx: SoundEffects = SoundEffects.Silent,
) : ViewModel() {
    /** False until the session to show exists, so that the last one does not flash by. */
    private val ready = MutableStateFlow(false)
    private val writing = MutableStateFlow<Writing?>(null)
    private var demos = 0

    /** True while "Tiếp tục", "Hoàn tác" or a new session is under way. */
    private var busy = false

    /** The grade being written; what follows waits for it. */
    private var saving: Job? = null

    private class Local(val given: Given?, val writing: Writing?, val voice: Boolean)

    val state: StateFlow<UiState<ReviewUi>> =
        combine(
            flow { emit(content.content()) },
            combine(study.reviewState, study.lessons, ::Pair),
            combine(saved.getStateFlow<Array<String>?>(GIVEN, null), writing, speaker.voice) { given, writing, voice ->
                Local(given?.let { Given.load(it) }, writing, voice == VoiceState.READY)
            },
            ready,
        ) { loaded, (review, lessons), local, isReady ->
            loaded.fold(
                onSuccess = {
                    if (!isReady) UiState.Loading
                    else UiState.Ready(reviewUi(it, review, lessons, calendar, local.given, local.writing, local.voice))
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
            } else {
                // The process may have died between the tap and the write.
                val given = given()
                val session = study.reviewState.first().session
                if (given != null && session != null && session.log.size == given.logSize && session.holds(given)) {
                    study.grade(given.grade, given.logSize)
                }
            }
            ready.value = true
        }
    }

    private fun given(): Given? = saved.get<Array<String>>(GIVEN)?.let { Given.load(it) }

    /** The card [serial] while it waits for an answer. A tap meant for another card gives null. */
    private fun waiting(serial: String): CardUi? =
        state.value.card()?.takeIf { !busy && it.serial == serial && it.answer == null && given()?.serial != serial }

    /** One of the choices was tapped: that is the answer. */
    fun choose(serial: String, choice: String) {
        val card = waiting(serial) ?: return
        if (card.ask is Ask.Choose) answer(card, gradeOf(choice == card.detailId), picked = choice)
    }

    /** "Nhớ" or "Không nhớ". */
    fun tell(serial: String, remembered: Boolean) {
        val card = waiting(serial) ?: return
        // Remembering a kanji that can be written is shown by writing it.
        if (remembered && card.ask is Ask.Write) return
        answer(card, gradeOf(remembered))
    }

    private fun answer(card: CardUi, grade: Grade, picked: String? = null, written: WritingResult? = null) {
        saved[GIVEN] = Given(card.logSize, card.key, grade, picked, written).save()
        if (card.ask is Ask.Write && grade == Grade.QUEN) playOrder(card)
        speaker.stop()
        sfx.play(if (grade == Grade.QUEN) Sfx.WRONG else Sfx.CORRECT)
        saving = viewModelScope.launch {
            study.grade(grade, card.logSize)
            if (written != null) study.saveWriting(card.word, written)
        }
    }

    // Writing

    private fun writingOf(card: CardUi): Writing? =
        writing.value?.takeIf { it.serial == card.serial } ?: (card.ask as? Ask.Write)?.let { Writing(card.serial, it.ui) }

    /** Changes the character of the card that waits for an answer; the last stroke answers it. */
    private fun write(change: (Writing) -> Writing) {
        val card = state.value.card()?.let { waiting(it.serial) } ?: return
        val now = writingOf(card) ?: return
        val next = change(now)
        if (next == now) return
        writing.value = next
        if (next.ui.practice.isComplete) answer(card, gradeOf(next.slips), written = next.slips)
    }

    fun touch() = write { it.copy(ui = it.ui.touched()) }

    /** One drawn stroke, in box units. */
    fun draw(points: List<Point>) = write { it.copy(ui = it.ui.drawn(points).first) }

    fun hint() = write { it.copy(ui = it.ui.hinted()) }

    fun skip() = write { it.copy(ui = it.ui.copy(practice = it.ui.practice.skip(), rejected = null, demo = 0)) }

    /** An empty box again. The slips so far still count. */
    fun rewrite() = write {
        Writing(it.serial, it.ui.copy(practice = it.ui.practice.restart(), rejected = null, demo = 0), it.slips)
    }

    /** Only on an answered card: it shows the answer. */
    fun showOrder() {
        state.value.card()?.takeIf { it.answer != null }?.let(::playOrder)
    }

    private fun playOrder(card: CardUi) {
        val now = writingOf(card) ?: return
        writing.value = now.copy(ui = now.ui.orderRequested(++demos))
    }

    fun orderShown(demo: Int) {
        writing.value = writing.value?.let { it.copy(ui = it.ui.orderShown(demo)) }
    }

    // Going on

    /** Waits until the answer on screen is in the database and [state] knows it. */
    private suspend fun settled(): AnswerUi? {
        saving?.join()
        return state.first { it != UiState.Loading && it.card()?.answer?.saved != false }.card()?.answer
    }

    fun next() {
        if (given() == null) return
        once {
            val answer = settled()
            sfx.play(if (answer?.last == true) Sfx.FINISH else Sfx.NEXT)
            writing.value = null
            saved[GIVEN] = null
        }
    }

    /** Takes the last answer back and asks that card again. */
    fun undo() = once {
        settled()
        study.undoGrade()
        if (given() != null) {
            // Not before the session is back on this card, or the next one would show for a moment.
            state.first { it.card()?.answer?.saved != true }
            writing.value = null
            saved[GIVEN] = null
        }
    }

    fun another() = once { study.startReview() }

    fun play() {
        state.value.card()?.let { speaker.speak(it.speak, speaker.preferredSpeed) }
    }

    fun stopAudio() = speaker.stop()

    override fun onCleared() = speaker.stop()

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
        const val GIVEN = "given"
        const val STARTED = "started"
    }
}
