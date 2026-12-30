package app.learnnihongo.ui.exam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.exam.Exam
import app.learnnihongo.core.exam.ExamLevel
import app.learnnihongo.core.exam.ExamPhase
import app.learnnihongo.core.exam.ExamSession
import app.learnnihongo.core.exam.ReviewFilter
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.speech.VoiceCast
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.ExamCatalog
import app.learnnihongo.data.ExamStore
import app.learnnihongo.data.SavedAttempt
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.SpokenLine
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Where a screen of the exam room wants to go. */
sealed interface ExamEvent {
    data object Session : ExamEvent
    data class Result(val attemptId: Long) : ExamEvent
    data object Leave : ExamEvent
}

/** S16. */
class ExamRoomViewModel(
    private val catalog: ExamCatalog,
    private val store: ExamStore,
    private val speaker: Speaker,
    private val saved: SavedStateHandle,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    val events = MutableStateFlow<ExamEvent?>(null)
    private val dialog = MutableStateFlow<RoomDialog?>(null)
    private var starting = false

    private data class Choice(val level: String, val selected: String?, val timed: Boolean)

    private data class Saved(val session: ExamSession?, val attempts: List<SavedAttempt>, val taken: Set<String>)

    val state: StateFlow<UiState<RoomUi>> =
        combine(
            flow { emit(runCatching { catalog.exams() }) },
            combine(store.session, store.attempts, store.taken, ::Saved),
            combine(
                saved.getStateFlow(LEVEL, ExamLevel.N5.name),
                saved.getStateFlow<String?>(SELECTED, null),
                saved.getStateFlow(TIMED, true),
                ::Choice,
            ),
            speaker.voice,
            dialog,
        ) { loaded, data, choice, voice, dialog ->
            loaded.fold(
                onSuccess = { exams ->
                    val ui = roomUi(exams, ExamLevel.valueOf(choice.level), choice.selected, data.attempts, data.taken, zone())
                    val open = data.session?.let { session ->
                        exams.firstOrNull { it.id == session.examId }?.let { resumeUi(session, it, store.clock.now()) }
                    }
                    UiState.Ready(ui.copy(voice = voice, timed = choice.timed, resume = open, dialog = dialog))
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /**
     * The screen is shown: a timed section goes straight back to S17 (UC18 clock rule), and one whose time
     * ran out while away is closed first.
     */
    fun resumed() {
        if (speaker.voice.value.missing) speaker.refresh()
        speaker.refreshVolume()
        viewModelScope.launch {
            val change = store.update { s, now -> s.tick(now) }
            val session = change.session
            when {
                change.finished != null -> events.value = ExamEvent.Result(change.finished)
                session != null && session.timed && session.phase == ExamPhase.RUNNING -> events.value = ExamEvent.Session
            }
        }
    }

    fun consumed() {
        events.value = null
    }

    fun level(level: ExamLevel) {
        saved[LEVEL] = level.name
    }

    fun select(examId: String) {
        saved[SELECTED] = examId
    }

    fun timed(timed: Boolean) {
        saved[TIMED] = timed
    }

    fun continueExam() {
        events.value = ExamEvent.Session
    }

    fun abandon() {
        viewModelScope.launch { store.abandon() }
    }

    fun dismiss() {
        dialog.value = null
    }

    /** "Thi toàn bài" and the three section cards. [confirmed] after the dialog's own question. */
    fun start(examId: String, single: SectionKind?, confirmed: RoomDialog? = null) {
        if (starting) return
        val voice = !speaker.voice.value.missing
        if (single == SectionKind.LISTENING && !voice) return
        starting = true
        viewModelScope.launch {
            try {
                dialog.value = null
                if (confirmed !is RoomDialog.Replace && store.session.first() != null) {
                    dialog.value = RoomDialog.Replace(examId, single)
                    return@launch
                }
                if (single == null && !voice && confirmed !is RoomDialog.NoVoice) {
                    dialog.value = RoomDialog.NoVoice(examId)
                    return@launch
                }
                val exam = catalog.exam(examId) ?: return@launch
                speaker.refreshVolume()
                // Listening alone waits on the break screen while the volume is off (UC18 3b).
                val begin = single != SectionKind.LISTENING || !speaker.volumeZero.value
                store.start(exam, single, single == null || saved.get<Boolean>(TIMED) != false, voice, begin)
                events.value = ExamEvent.Session
            } finally {
                starting = false
            }
        }
    }

    private companion object {
        const val LEVEL = "level"
        const val SELECTED = "set"
        const val TIMED = "timed"
    }
}

/** S17. All exam state is in the store; this adds the dialogs, the ticking clock and the audio. */
class ExamSessionViewModel(
    private val catalog: ExamCatalog,
    private val store: ExamStore,
    private val speaker: Speaker,
    /** Zero in tests that move the clock by hand. */
    private val tickMillis: Long = 250,
) : ViewModel() {
    val events = MutableStateFlow<ExamEvent?>(null)

    private val dialog = MutableStateFlow<SessionDialog?>(null)
    private val ticks = MutableStateFlow(0L)
    private val audioFailed = MutableStateFlow(false)
    private val lock = Mutex()

    private var session: ExamSession? = null

    /** The exam on screen, so that [play] does not have to wait for it. */
    private var onScreen: Exam? = null
    private var shown = SessionUi()
    private var finished: Long? = null
    private var playingId: String? = null
    private var heard = false

    private data class Sound(val voice: VoiceState, val volumeZero: Boolean, val failed: Boolean)

    val state: StateFlow<UiState<SessionUi>> =
        combine(
            flow { emit(runCatching { catalog.exams() }) },
            store.session,
            combine(speaker.voice, speaker.volumeZero, audioFailed, ::Sound),
            dialog,
            ticks,
        ) { loaded, current, sound, dialog, _ ->
            loaded.fold(
                onSuccess = { exams ->
                    val exam: Exam? = current?.let { s -> exams.firstOrNull { it.id == s.examId } }
                    onScreen = exam
                    shown = if (current != null && exam != null && current.phase != ExamPhase.FINISHED) {
                        if (current.phase == ExamPhase.BREAK) {
                            SessionUi(breakUi(current, exam, sound.voice, sound.volumeZero), null, dialog)
                        } else {
                            val now = store.clock.now()
                            SessionUi(
                                null,
                                questionUi(current, exam, now, sound.voice, sound.volumeZero, sound.failed),
                                dialog,
                            )
                        }
                    } else {
                        // The row is gone: keep the last screen under the closing dialog.
                        shown.copy(dialog = dialog, over = finished != null)
                    }
                    UiState.Ready(shown)
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init {
        viewModelScope.launch {
            val saved = store.session.first()
            if (saved == null) {
                events.value = ExamEvent.Leave
                return@launch
            }
            session = saved
            // An item that was playing when the app was closed counts as interrupted (UC18 clock rule).
            apply { s, now -> s.tick(now).playInterrupted() }
            store.session.collect { session = it ?: session }
        }
        viewModelScope.launch { speaker.playback.collect { heardSoFar(it.playing, it.interrupted, it.error) } }
        if (tickMillis > 0) {
            viewModelScope.launch {
                var count = 0
                while (true) {
                    delay(tickMillis)
                    tick(save = ++count % 20 == 0)
                }
            }
        }
    }

    private fun heardSoFar(playing: Boolean, interrupted: Boolean, error: Boolean) {
        if (playingId == null) return
        when {
            playing -> heard = true
            error || (interrupted && !heard) || (!heard && speaker.voice.value.missing) -> {
                playingId = null
                audioFailed.value = true
                change { s, _ -> s.playFailed() }
            }
            interrupted -> {
                playingId = null
                change { s, _ -> s.playInterrupted() }
            }
            heard -> {
                playingId = null
                change { s, _ -> s.playFinished() }
            }
        }
    }

    /** Redraws the countdown and closes the section when its time is over. [save] also notes the time used. */
    fun tick(save: Boolean = false) {
        ticks.value++
        val current = session ?: return
        if (finished == null && current.phase == ExamPhase.RUNNING &&
            (save || current.remainingMillis(store.clock.now()) == 0L)
        ) {
            change { s, now -> s.tick(now) }
        }
    }

    private fun change(change: (ExamSession, app.learnnihongo.core.exam.ExamNow) -> ExamSession) {
        viewModelScope.launch { apply(change) }
    }

    private suspend fun apply(change: (ExamSession, app.learnnihongo.core.exam.ExamNow) -> ExamSession) {
        lock.withLock {
            var timedUp = false
            val result = store.update { old, now ->
                val new = change(old, now)
                val index = old.currentNumber - 1
                timedUp = new.sections[index].timeUp && !old.sections[index].closed
                new
            }
            result.session?.let { session = it }
            if (timedUp) {
                stopAudio()
                dialog.value = SessionDialog.TIME_UP
            }
            val id = result.finished
            if (id != null) {
                finished = id
                stopAudio()
                if (timedUp) ticks.value++ else events.value = ExamEvent.Result(id)
            } else if (result.session == null && finished == null) {
                stopAudio()
                events.value = ExamEvent.Leave
            }
        }
    }

    private fun stopAudio() {
        playingId = null
        speaker.stop()
    }

    fun consumed() {
        events.value = null
    }

    fun begin() {
        val current = session ?: return
        if (current.current.kind == SectionKind.LISTENING) {
            speaker.refreshVolume()
            if (speaker.volumeZero.value || speaker.voice.value.missing) return
        }
        change { s, now -> s.start(now) }
    }

    private val questionId: String? get() = shown.question?.questionId

    fun choose(option: Int) {
        val id = questionId ?: return
        change { s, now -> s.answer(id, option, now) }
    }

    fun flag() {
        val id = questionId ?: return
        change { s, now -> s.toggleFlag(id, now) }
    }

    fun show(number: Int) {
        audioFailed.value = false
        change { s, now -> s.goTo(number - 1, now) }
    }

    /** Plays the item on screen, once (UC18 5). */
    fun play() {
        val id = questionId ?: return
        val current = session ?: return
        if (playingId != null || speaker.voice.value != VoiceState.READY) return
        speaker.refreshVolume()
        if (speaker.volumeZero.value || !current.current.playsOf(id).canPlay) return
        val item = onScreen?.questions(SectionKind.LISTENING)?.firstOrNull { it.question.id == id } ?: return
        audioFailed.value = false
        // The voice starts in this call, not after the database write: an end or an interruption that
        // comes during the write must find the item playing, or it would be lost.
        heard = false
        playingId = id
        // Launched first, so that whatever the voice reports next is saved after it.
        viewModelScope.launch {
            apply { s, now -> s.playStarted(id, now) }
            if (playingId == id && session?.current?.playsOf(id)?.playing != true) stopAudio()
        }
        speaker.play(item.spoken().map { (speakerIndex, text) -> SpokenLine(text, speakerIndex, VoiceCast.forExam(speakerIndex)) }, from = 0)
        // The same state as before is not sent again, so look once.
        speaker.playback.value.let { heardSoFar(it.playing, it.interrupted, it.error) }
    }

    fun ask(which: SessionDialog) {
        dialog.value = which
    }

    fun dismiss() {
        val was = dialog.value
        dialog.value = null
        if (was == SessionDialog.TIME_UP) finished?.let { events.value = ExamEvent.Result(it) }
    }

    fun submit() {
        dialog.value = null
        stopAudio()
        change { s, now -> s.playInterrupted().submit(now) }
    }

    fun abandon() {
        dialog.value = null
        stopAudio()
        viewModelScope.launch {
            lock.withLock { store.abandon() }
            events.value = ExamEvent.Leave
        }
    }

    /** "Để làm sau" with the timer off. */
    fun leave() {
        dialog.value = null
        stopAudio()
        change { s, _ -> s.playInterrupted() }
        events.value = ExamEvent.Leave
    }

    fun leaveOutListening() {
        stopAudio()
        change { s, _ -> s.leaveOutListening() }
    }

    fun retryVoice() {
        audioFailed.value = false
        speaker.refresh()
    }

    /** Back in the app. */
    fun resumed() {
        if (speaker.voice.value.missing) speaker.refresh()
        speaker.refreshVolume()
        tick(save = true)
    }

    fun refreshVolume() = speaker.refreshVolume()

    override fun onCleared() = speaker.stop()
}

/** S18. */
class ExamResultViewModel(
    private val catalog: ExamCatalog,
    private val store: ExamStore,
    private val contentRepository: ContentRepository,
    private val study: StudyRepository,
    private val speaker: Speaker,
    private val saved: SavedStateHandle,
    private val attemptId: Long,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    private val playing = MutableStateFlow<String?>(null)

    private data class Loaded(val saved: SavedAttempt, val exam: Exam, val content: Content)

    private data class Sound(val voice: VoiceState, val playing: String?)

    val state: StateFlow<UiState<ResultUi>> =
        combine(
            flow {
                emit(
                    runCatching {
                        val attempt = checkNotNull(store.attempt(attemptId)) { "không có bài thi này" }
                        val exam = checkNotNull(catalog.exam(attempt.attempt.examId)) { "không có đề này" }
                        Loaded(attempt, exam, contentRepository.content().getOrThrow())
                    },
                )
            },
            study.reviewState,
            saved.getStateFlow(FILTER, ReviewFilter.ALL.name),
            combine(speaker.voice, playing, speaker.playback) { voice, id, playback ->
                Sound(voice, id.takeIf { playback.playing })
            },
        ) { loaded, review, filter, sound ->
            loaded.fold(
                onSuccess = { data ->
                    UiState.Ready(
                        resultUi(
                            data.saved.attempt, data.exam, data.content, zone(), ReviewFilter.valueOf(filter),
                            review.cards.keys.map { it.itemId }.toSet(), !sound.voice.missing, sound.playing,
                        ),
                    )
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun filter(filter: ReviewFilter) {
        saved[FILTER] = filter.name
    }

    /** A word already in the queue keeps its schedule (UC19 5a). */
    fun addWord(cardId: String) {
        viewModelScope.launch { study.addToReview(cardId, ItemKind.WORD) }
    }

    /** Replays the dialogue of a listening item, or stops it. */
    fun replay(item: ReviewItemUi) {
        if (playing.value == item.id && speaker.playback.value.playing) {
            speaker.stop()
            return
        }
        speaker.stop()
        playing.value = item.id
        viewModelScope.launch {
            val saved = store.attempt(attemptId) ?: return@launch
            val question = catalog.exam(saved.attempt.examId)?.questions(item.section)
                ?.firstOrNull { it.question.id == item.id } ?: return@launch
            speaker.play(question.spoken().map { (speakerIndex, text) -> SpokenLine(text, speakerIndex, VoiceCast.forExam(speakerIndex)) }, from = 0)
        }
    }

    fun stop() = speaker.stop()

    override fun onCleared() = speaker.stop()

    private companion object {
        const val FILTER = "filter"
    }
}
