package app.learnnihongo.ui.speak

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Phrase
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.speech.SpeechComparison
import app.learnnihongo.core.speech.SpeechMatch
import app.learnnihongo.core.speech.speechTokens
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.SavedPhrase
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Availability
import app.learnnihongo.device.Download
import app.learnnihongo.device.Listening
import app.learnnihongo.device.Recognizer
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.Recorder
import app.learnnihongo.device.RecorderState
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What needs the microphone. */
enum class MicUse { LISTEN, RECORD }

/** A phrase of the summary that is worth practising again. */
data class SummaryRow(val text: String, val vi: String, val note: String)

data class SpeakSummary(val attempted: Int, val total: Int, val rows: List<SummaryRow>)

data class SpeakUi(
    val index: Int,
    val total: Int,
    val words: List<RubyWord> = emptyList(),
    val vi: String = "",
    val alwaysFurigana: Boolean = false,
    val voice: VoiceState = VoiceState.READY,
    /** The speed of the model phrase being spoken now. */
    val playing: Speed? = null,
    val status: RecognizerStatus = RecognizerStatus.READY,
    val download: Download = Download(),
    val listening: Listening = Listening.Idle,
    /** The words of the last recognised utterance. */
    val match: SpeechMatch? = null,
    val recorder: RecorderState = RecorderState.Empty,
    val assessment: SelfAssessment? = null,
    /** The microphone was refused: reading and hearing still work. */
    val micRefused: Boolean = false,
    /** The reason is on screen, before Android asks. */
    val asking: Boolean = false,
    /** After three attempts with a missed word (UC06 6a). */
    val suggestRecording: Boolean = false,
    val summary: SpeakSummary? = null,
) {
    /** Moving on is the main action once there is something to show for this phrase. */
    val hasAttempt: Boolean get() = (match != null || recorder is RecorderState.Recorded) && recorder !is RecorderState.Recording
}

private data class Local(
    val index: Int = 0,
    val heard: List<String>? = null,
    val asking: MicUse? = null,
    val summary: Boolean = false,
    val speed: Speed = Speed.NORMAL,
    val granted: Boolean = false,
)

class SpeakViewModel(
    private val contentRepository: ContentRepository,
    private val study: StudyRepository,
    private val speaker: Speaker,
    private val recognizer: Recognizer,
    private val recorder: Recorder,
    private val availability: Availability,
    private val settings: SettingsStore,
    private val saved: SavedStateHandle,
    private val lessonId: String,
    private val sfx: SoundEffects = SoundEffects.Silent,
    private val micGranted: () -> Boolean,
) : ViewModel() {
    private val local = MutableStateFlow(
        Local(
            index = saved[INDEX] ?: 0,
            heard = saved.get<Array<String>>(HEARD)?.toList(),
            summary = saved[SUMMARY] ?: false,
            granted = micGranted(),
        ),
    )
    private val content = MutableStateFlow<Result<Content>?>(null)
    private val phrases: List<Phrase>
        get() = content.value?.getOrNull()?.lesson(lessonId)?.speaking.orEmpty()

    private data class Device(
        val voice: VoiceState,
        val playing: Boolean,
        val status: RecognizerStatus,
        val download: Download,
        val listening: Listening,
    )

    val state: StateFlow<UiState<SpeakUi>> =
        combine(
            combine(content, local, study.speaking(lessonId), ::Triple),
            combine(speaker.voice, speaker.playback, recognizer.status, recognizer.download, recognizer.listening) { v, p, s, d, l ->
                Device(v, p.playing, s, d, l)
            },
            recorder.state,
            settings.settings,
        ) { (loaded, local, phrasesSaved), device, recording, prefs ->
            when {
                loaded == null -> UiState.Loading
                loaded.isFailure -> UiState.Failed(loaded.exceptionOrNull()?.message.orEmpty())
                else -> UiState.Ready(ui(loaded.getOrThrow(), local, phrasesSaved, device, recording, prefs.alwaysShowFurigana, prefs.microphoneRefused))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun ui(
        content: Content,
        local: Local,
        saved: Map<String, SavedPhrase>,
        device: Device,
        recording: RecorderState,
        furigana: Boolean,
        refused: Boolean,
    ): SpeakUi {
        val all = content.lesson(lessonId)?.speaking.orEmpty()
        val index = local.index.coerceIn(0, (all.size - 1).coerceAtLeast(0))
        val phrase = all.getOrNull(index) ?: return SpeakUi(0, 0)
        val practice = saved[phrase.id]?.practice
        return SpeakUi(
            index = index,
            total = all.size,
            words = phrase.ja.map { rubyWord(it, content) },
            vi = phrase.vi,
            alwaysFurigana = furigana,
            voice = device.voice,
            playing = local.speed.takeIf { device.playing },
            status = device.status,
            download = device.download,
            listening = device.listening,
            match = local.heard?.let { SpeechComparison.compare(speechTokens(phrase.ja, content.vocabById), it) },
            recorder = recording,
            assessment = saved[phrase.id]?.assessment,
            micRefused = refused && !local.granted,
            asking = local.asking != null,
            suggestRecording = practice?.suggestRecordAndCompare == true,
            summary = if (!local.summary) null else SpeakSummary(
                attempted = all.count { saved[it.id]?.practice?.attempted == true },
                total = all.size,
                rows = all.mapNotNull { p ->
                    val s = saved[p.id]
                    val note = when {
                        s?.assessment == SelfAssessment.NEEDS_PRACTICE -> "Bạn đánh dấu cần luyện thêm"
                        s?.practice?.hasUnrecognized == true -> "Có từ chưa nhận ra"
                        else -> null
                    }
                    note?.let { SummaryRow(p.ja.spokenText(), p.vi, it) }
                },
            ),
        )
    }

    init {
        viewModelScope.launch {
            val loaded = contentRepository.content()
            // Without a saved place, go on with the first phrase not tried yet.
            if (saved.get<Int>(INDEX) == null) {
                val done = study.speaking(lessonId).first()
                val first = loaded.getOrNull()?.lesson(lessonId)?.speaking.orEmpty()
                    .indexOfFirst { done[it.id]?.practice?.attempted != true }
                move(first.coerceAtLeast(0))
            }
            content.value = loaded
            opened()
        }
        viewModelScope.launch {
            recognizer.listening.collect { if (it is Listening.Result) recognized(it.alternatives) }
        }
    }

    private suspend fun opened() = study.setLastOpened(LastOpened(lessonId, LessonPart.SPEAKING, local.value.index))

    private fun move(index: Int) {
        saved[INDEX] = index
        local.value = local.value.copy(index = index)
    }

    private fun heard(alternatives: List<String>?) {
        saved[HEARD] = alternatives?.toTypedArray()
        local.value = local.value.copy(heard = alternatives)
    }

    private suspend fun shape(): LessonShape {
        val lesson = content.value?.getOrNull()?.lesson(lessonId)
        return LessonShape.of(lesson?.kanji?.isNotEmpty() == true, availability.unavailable.first())
    }

    private val phrase: Phrase? get() = phrases.getOrNull(local.value.index)

    private fun recognized(alternatives: List<String>) {
        val phrase = phrase ?: return
        val content = content.value?.getOrNull() ?: return
        val match = SpeechComparison.compare(speechTokens(phrase.ja, content.vocabById), alternatives)
        heard(alternatives)
        val ids = phrases.map { it.id }.toSet()
        viewModelScope.launch {
            study.updatePhrase(lessonId, phrase.id, ids, shape()) { it.recognized(match) }
        }
    }

    fun play(speed: Speed) {
        val phrase = phrase ?: return
        recognizer.cancel()
        recorder.stopPlayback()
        recorder.stop()
        local.value = local.value.copy(speed = speed)
        speaker.speak(phrase.ja.spokenText(), speed)
    }

    /** Starts [use], or first says why the microphone is needed. */
    fun use(use: MicUse) {
        refreshPermission()
        if (local.value.granted) {
            start(use)
            return
        }
        saved[PENDING] = use.name
        local.value = local.value.copy(asking = use)
    }

    /** "Cho phép" on the reason. */
    fun allow() {
        local.value = local.value.copy(asking = null)
    }

    fun later() {
        saved.remove<String>(PENDING)
        local.value = local.value.copy(asking = null)
    }

    fun permissionResult(granted: Boolean) {
        local.value = local.value.copy(granted = granted, asking = null)
        viewModelScope.launch { settings.setMicrophoneRefused(!granted) }
        val pending = saved.remove<String>(PENDING)
        if (granted) {
            recognizer.check()
            pending?.let { start(MicUse.valueOf(it)) }
        }
    }

    private fun refreshPermission() {
        val granted = micGranted()
        if (granted != local.value.granted) local.value = local.value.copy(granted = granted)
        if (granted) viewModelScope.launch { settings.setMicrophoneRefused(false) }
    }

    /** Back in the app: the permission, the voice or the speech pack may have changed. */
    fun resumed() {
        refreshPermission()
        recognizer.check()
        if (speaker.voice.value != VoiceState.READY) speaker.refresh()
    }

    /** The app went to the background (UC06 4c). */
    fun backgrounded() {
        recognizer.interrupt()
        recorder.interrupt()
    }

    private fun start(use: MicUse) {
        speaker.stop()
        when (use) {
            MicUse.LISTEN -> {
                recorder.stop()
                recorder.stopPlayback()
                // A new try: the last result must not stay next to it.
                if (recognizer.status.value == RecognizerStatus.READY) heard(null)
                recognizer.listen()
            }
            MicUse.RECORD -> {
                recognizer.cancel()
                recorder.start()
            }
        }
    }

    fun stopListening() = recognizer.stopListening()

    fun stopRecording() = recorder.stop()

    fun playRecording() {
        speaker.stop()
        recognizer.cancel()
        recorder.play()
    }

    fun download() = recognizer.downloadModel()

    fun assess(assessment: SelfAssessment) {
        val phrase = phrase ?: return
        val ids = phrases.map { it.id }.toSet()
        viewModelScope.launch { study.assessPhrase(lessonId, phrase.id, assessment, ids, shape()) }
    }

    private fun quiet() {
        speaker.stop()
        recognizer.cancel()
        recorder.discard()
        heard(null)
    }

    fun next() {
        val last = local.value.index >= phrases.lastIndex
        quiet()
        sfx.play(if (last) Sfx.FINISH else Sfx.NEXT)
        if (last) {
            saved[SUMMARY] = true
            local.value = local.value.copy(summary = true)
        } else {
            move(local.value.index + 1)
            viewModelScope.launch { opened() }
        }
    }

    fun again() {
        saved[SUMMARY] = false
        local.value = local.value.copy(summary = false)
        move(0)
    }

    override fun onCleared() = leave()

    /** Frees the recogniser and deletes the recording. */
    fun leave() {
        speaker.stop()
        recognizer.release()
        recorder.release()
    }

    private companion object {
        const val INDEX = "index"
        const val HEARD = "heard"
        const val SUMMARY = "summary"
        const val PENDING = "pending"
    }
}
