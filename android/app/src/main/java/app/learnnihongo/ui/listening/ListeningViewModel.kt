package app.learnnihongo.ui.listening

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Question
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.core.lesson.ComprehensionQuestion
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.speech.VoiceCast
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Availability
import app.learnnihongo.device.Playback
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.Speed
import app.learnnihongo.device.SpokenLine
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.components.WordInfo
import app.learnnihongo.ui.components.wordInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LineUi(
    val id: String,
    val speaker: String,
    /** 0 is drawn on the left, others on the right. */
    val side: Int,
    val words: List<RubyWord>,
    val vi: String,
    /** The numbers of the questions this line answers. */
    val answers: List<Int> = emptyList(),
)

data class ListeningUi(
    val title: String,
    val situation: String,
    val speakers: List<String>,
    val lines: List<LineUi>,
    val glosses: List<Pair<String, String>>,
    val questions: List<Question>,
    val attempt: ComprehensionAttempt,
    val voice: VoiceState = VoiceState.READY,
    val speed: Speed = Speed.NORMAL,
    /** The dialogue is being played. */
    val playing: Boolean = false,
    /** The line being spoken or, when stopped, the one that playing continues from. */
    val line: Int? = null,
    val interrupted: Boolean = false,
    val failed: Boolean = false,
    /** A single line of the transcript being replayed. */
    val replaying: Int? = null,
    val volumeZero: Boolean = false,
    /** The word of the popup, as "lineId:index". */
    val selected: String? = null,
    val popup: WordInfo? = null,
    val alwaysFurigana: Boolean = false,
)

/** The dialogue as the content has it, not yet played. */
fun listeningUi(content: Content, lessonId: String, attempt: ComprehensionAttempt? = null): ListeningUi? {
    val item = content.lesson(lessonId)?.listening ?: return null
    if (item.questions.isEmpty()) return null
    return ListeningUi(
        title = item.title,
        situation = item.situation,
        speakers = item.speakers,
        lines = item.lines.map { line ->
            LineUi(
                line.id,
                item.speakers.getOrElse(line.speaker) { "" },
                line.speaker,
                line.ja.map { rubyWord(it, content) },
                line.vi,
                item.questions.indices.filter { item.questions[it].evidence == line.id }.map { it + 1 },
            )
        },
        glosses = item.lines.flatMap { it.ja }.filter { it.vi != null && it.kind != "name" }.distinctBy { it.t }
            .map { it.t to it.vi!! },
        questions = item.questions,
        attempt = attempt ?: ComprehensionAttempt(item.questions.map { ComprehensionQuestion(it.id, it.answer) }),
    )
}

private data class Player(val line: Int? = null, val single: Int? = null, val speed: Speed = Speed.NORMAL)

class ListeningViewModel(
    private val contentRepository: ContentRepository,
    private val study: StudyRepository,
    private val speaker: Speaker,
    private val availability: Availability,
    settings: SettingsStore,
    private val saved: SavedStateHandle,
    private val lessonId: String,
    private val sfx: SoundEffects = SoundEffects.Silent,
) : ViewModel() {
    private val content = MutableStateFlow<Result<Content>?>(null)
    private val attempt = MutableStateFlow<Pair<Boolean, ComprehensionAttempt?>>(false to null)

    // The audio starts from the beginning on return (UC17 4b); only the speed is kept.
    private val player = MutableStateFlow(Player(speed = if (saved.get<Boolean>(SLOW) == true) Speed.SLOW else Speed.NORMAL))

    private val listening get() = content.value?.getOrNull()?.lesson(lessonId)?.listening
    private val questions: List<ComprehensionQuestion>
        get() = listening?.questions.orEmpty().map { ComprehensionQuestion(it.id, it.answer) }
    private val lines: List<SpokenLine>
        get() {
            val current = listening ?: return emptyList()
            val voices = VoiceCast.forDialogue(current.speakers)
            return current.lines.map { SpokenLine(it.ja.spokenText(), it.speaker, voices.getOrNull(it.speaker)) }
        }

    private data class Sound(val voice: VoiceState, val playback: Playback, val volumeZero: Boolean)

    val state: StateFlow<UiState<ListeningUi?>> =
        combine(
            combine(content, attempt, ::Pair),
            combine(speaker.voice, speaker.playback, speaker.volumeZero, ::Sound),
            player,
            saved.getStateFlow<String?>(SELECTED, null),
            settings.settings,
        ) { (loaded, attempt), sound, player, selected, prefs ->
            when {
                loaded == null || !attempt.first -> UiState.Loading
                loaded.isFailure -> UiState.Failed(loaded.exceptionOrNull()?.message.orEmpty())
                else -> UiState.Ready(ui(loaded.getOrThrow(), attempt.second, sound, player, selected, prefs.alwaysShowFurigana))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun ui(
        content: Content,
        attempt: ComprehensionAttempt?,
        sound: Sound,
        player: Player,
        selected: String?,
        furigana: Boolean,
    ): ListeningUi? {
        if (attempt == null) return null
        val popup = selected?.let { key ->
            content.lesson(lessonId)?.listening?.lines?.firstOrNull { it.id == key.substringBefore(':') }
                ?.ja?.getOrNull(key.substringAfter(':').toInt())?.let { wordInfo(it, content) }
        }
        val single = player.single
        return listeningUi(content, lessonId, attempt)?.copy(
            voice = sound.voice,
            speed = player.speed,
            playing = sound.playback.playing && single == null,
            line = player.line,
            interrupted = sound.playback.interrupted && single == null,
            failed = sound.playback.error,
            replaying = single.takeIf { sound.playback.playing },
            volumeZero = sound.volumeZero,
            selected = selected,
            popup = popup,
            alwaysFurigana = furigana,
        )
    }

    init {
        viewModelScope.launch {
            // The setting is where the toggle starts; a choice made on this screen stays.
            if (!saved.contains(SLOW)) player.value = player.value.copy(speed = settings.settings.first().speechSpeed)
            val loaded = contentRepository.content()
            content.value = loaded
            val asked = questions
            if (asked.isEmpty()) {
                attempt.value = true to null
                return@launch
            }
            study.setLastOpened(LastOpened(lessonId, LessonPart.LISTENING, 0))
            study.comprehension(lessonId, LessonPart.LISTENING, asked).collect {
                attempt.value = true to (it?.attempt ?: ComprehensionAttempt(asked))
            }
        }
        // Remembers where the dialogue is, also while a single line is replayed afterwards.
        viewModelScope.launch {
            // The speaker is shared: what it did before this screen opened is not this dialogue.
            speaker.playback.drop(1).collect { playback ->
                if (player.value.single == null) player.value = player.value.copy(line = playback.line)
            }
        }
    }

    /** "Nghe" and "Dừng": goes on from the line where it stopped. */
    fun toggle() {
        if (speaker.playback.value.playing && player.value.single == null) {
            speaker.stop()
        } else {
            playFrom(player.value.line ?: 0)
        }
    }

    fun fromStart() = playFrom(0)

    private fun playFrom(line: Int) {
        if (lines.isEmpty()) return
        player.value = player.value.copy(line = line, single = null)
        speaker.play(lines, player.value.speed, line)
    }

    fun speed(speed: Speed) {
        if (speed == player.value.speed) return
        saved[SLOW] = speed == Speed.SLOW
        val playing = speaker.playback.value.playing && player.value.single == null
        player.value = player.value.copy(speed = speed)
        if (playing) playFrom(player.value.line ?: 0)
    }

    /** One line of the transcript. */
    fun replay(index: Int) {
        val line = lines.getOrNull(index) ?: return
        if (speaker.playback.value.playing && player.value.single == index) {
            speaker.stop()
            return
        }
        // Stop first, so that the dialogue's place is noted before the single line takes over.
        speaker.stop()
        player.value = player.value.copy(single = index)
        speaker.play(listOf(line), player.value.speed, 0)
    }

    fun refreshVolume() = speaker.refreshVolume()

    /** Back in the app, perhaps from installing the voice. */
    fun resumed() {
        if (speaker.voice.value == VoiceState.NO_VOICE || speaker.voice.value == VoiceState.FAILED) speaker.refresh()
        speaker.refreshVolume()
    }

    fun retryVoice() = speaker.refresh()

    fun stop() = speaker.stop()

    private fun change(change: (ComprehensionAttempt) -> ComprehensionAttempt) {
        val asked = questions
        if (asked.isEmpty()) return
        viewModelScope.launch {
            val lesson = content.value?.getOrNull()?.lesson(lessonId) ?: return@launch
            val shape = LessonShape.of(lesson.kanji.isNotEmpty(), availability.unavailable.first())
            study.updateComprehension(lessonId, LessonPart.LISTENING, asked, shape, change)
        }
    }

    fun choose(questionId: String, option: Int) = change { it.choose(questionId, option) }

    fun check() {
        speaker.stop()
        attempt.value.second?.takeIf { it.canCheck }?.let { attempt ->
            sfx.play(if (attempt.questions.all { attempt.isCorrect(it.id) }) Sfx.CORRECT else Sfx.WRONG)
        }
        change { it.check() }
    }

    fun tap(lineId: String, index: Int) {
        val key = "$lineId:$index"
        if (saved.get<String>(SELECTED) == key) {
            close()
            return
        }
        saved[SELECTED] = key
        listening?.lines?.firstOrNull { it.id == lineId }?.ja?.getOrNull(index)?.vocab
            ?.let { word -> change { it.tapWord(word) } }
    }

    fun close() {
        saved[SELECTED] = null
    }

    fun restart() {
        speaker.stop()
        saved[SELECTED] = null
        player.value = player.value.copy(line = null, single = null)
        viewModelScope.launch { study.restartComprehension(lessonId, LessonPart.LISTENING) }
    }

    override fun onCleared() = speaker.stop()

    private companion object {
        const val SLOW = "slow"
        const val SELECTED = "selected"
    }
}
