package app.learnnihongo.ui.write

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.strokes.CharacterPractice
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.StrokeVerdict
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Availability
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A rejected stroke, shown in red until the box is touched again. */
data class Rejected(val points: List<Point>, val verdict: StrokeVerdict)

data class WriteUi(
    val char: String,
    val hanViet: String,
    val meaning: String,
    val readings: List<String>,
    /** KanjiVG path data on the 109 box, in order. */
    val paths: List<String>,
    val practice: CharacterPractice,
    /** Position among [count] characters; [single] when only one was asked for. */
    val index: Int,
    val count: Int,
    val single: Boolean,
    val rejected: Rejected? = null,
    /** Non-zero while the stroke order plays; each replay has its own number. */
    val demo: Int = 0,
)

/** The lesson's kanji that have stroke data, in lesson order. */
fun lessonCharacters(content: Content, lessonId: String): List<String> =
    content.lesson(lessonId)?.kanji.orEmpty()
        .mapNotNull { content.kanjiById[it]?.char }
        .filter { it in content.strokes }

fun writeUi(
    content: Content,
    char: String,
    practice: CharacterPractice,
    index: Int,
    count: Int,
    single: Boolean,
): WriteUi {
    val kanji = content.kanjiByChar[char]
    return WriteUi(
        char = char,
        hanViet = kanji?.hv?.firstOrNull().orEmpty(),
        meaning = kanji?.vi.orEmpty(),
        readings = kanji?.let { it.on + it.kun }.orEmpty(),
        paths = content.strokes.getValue(char),
        practice = practice,
        index = index,
        count = count,
        single = single,
    )
}

class WriteViewModel(
    private val contentRepository: ContentRepository,
    private val study: StudyRepository,
    private val availability: Availability,
    private val saved: SavedStateHandle,
    private val lessonId: String,
    private val singleChar: String?,
) : ViewModel() {
    private val mutable = MutableStateFlow<UiState<WriteUi?>>(UiState.Loading)

    /** Ready with null when there is nothing to write. */
    val state: StateFlow<UiState<WriteUi?>> = mutable

    private var content: Content? = null
    private var characters: List<String> = emptyList()
    private var demos = 0

    init {
        viewModelScope.launch {
            val loaded = contentRepository.content().getOrElse {
                mutable.value = UiState.Failed(it.message ?: it.javaClass.simpleName)
                return@launch
            }
            content = loaded
            characters = if (singleChar != null) {
                listOfNotNull(singleChar.takeIf { it in loaded.strokes })
            } else {
                lessonCharacters(loaded, lessonId)
            }
            if (characters.isEmpty()) {
                mutable.value = UiState.Ready(null)
                return@launch
            }
            // Leaving midway keeps the finished kanji: start at the first one not written yet.
            val index = saved.get<Int>(INDEX) ?: study.writtenCharacters.first().let { written ->
                characters.indexOfFirst { it !in written }.coerceAtLeast(0)
            }
            open(index.coerceIn(characters.indices), restore = true)
        }
    }

    private val ui: WriteUi? get() = (mutable.value as? UiState.Ready)?.data

    private fun show(ui: WriteUi) {
        mutable.value = UiState.Ready(ui)
    }

    private fun open(index: Int, restore: Boolean) {
        val content = content ?: return
        val char = characters[index]
        val strokes = content.strokes.getValue(char).map(KanjiVgPath::parse)
        val mode = saved.get<Boolean>(MEMORY)?.let { if (it) WritingMode.MEMORY else WritingMode.TRACE } ?: WritingMode.TRACE
        var practice = CharacterPractice(strokes, mode)
        // A finished character stays finished after process death; a half-written one starts again (UC05 5a).
        val done = if (restore) saved.get<IntArray>(DONE) else null
        if (done != null) {
            practice = practice.copy(
                doneStrokes = strokes.size,
                mistakes = done[0],
                hintedStrokes = (0 until done[1]).toSet(),
                skippedStrokes = (0 until done[2]).toSet(),
            )
        } else {
            saved.remove<IntArray>(DONE)
        }
        saved[INDEX] = index
        show(writeUi(content, char, practice, index, characters.size, singleChar != null))
        viewModelScope.launch { study.setLastOpened(LastOpened(lessonId, LessonPart.WRITING, index)) }
    }

    /** The finger is down: the rejected stroke clears and the stroke order stops. */
    fun touch() {
        val ui = ui ?: return
        if (ui.rejected != null || ui.demo != 0) show(ui.copy(rejected = null, demo = 0))
    }

    /** One drawn stroke, in box units. */
    fun draw(points: List<Point>) {
        val ui = ui ?: return
        if (ui.practice.isComplete) return
        val (practice, verdict) = ui.practice.submit(points)
        when (verdict) {
            StrokeVerdict.IGNORED -> Unit
            StrokeVerdict.CORRECT -> advance(ui, practice)
            else -> show(ui.copy(practice = practice, rejected = Rejected(points, verdict)))
        }
    }

    private fun advance(ui: WriteUi, practice: CharacterPractice) {
        val next = ui.copy(practice = practice, rejected = null, demo = 0)
        val result = practice.result
        if (result == null) {
            show(next)
            return
        }
        saved[DONE] = intArrayOf(result.mistakes, result.hintsUsed, result.skippedStrokes)
        show(next.copy(demo = ++demos))
        val content = content ?: return
        viewModelScope.launch {
            val required = lessonCharacters(content, lessonId).toSet()
            val lesson = content.lesson(lessonId)
            if (lesson != null && ui.char in required) {
                val shape = LessonShape.of(lesson.kanji.isNotEmpty(), availability.unavailable.first())
                study.saveWriting(ui.char, result, lessonId, required, shape)
            } else {
                study.saveWriting(ui.char, result)
            }
        }
    }

    fun hint() {
        val ui = ui ?: return
        show(ui.copy(practice = ui.practice.hint(), demo = 0))
    }

    fun showOrder() {
        val ui = ui ?: return
        show(ui.copy(practice = ui.practice.replayed(), demo = ++demos, rejected = null))
    }

    fun orderShown(demo: Int) {
        val ui = ui ?: return
        if (ui.demo == demo) show(ui.copy(demo = 0))
    }

    fun skip() {
        val ui = ui ?: return
        val practice = ui.practice.skip()
        if (practice !== ui.practice) advance(ui, practice)
    }

    fun restart() {
        restart(ui?.practice?.mode ?: return)
    }

    fun mode(mode: WritingMode) {
        if (ui?.practice?.mode == mode) return
        saved[MEMORY] = mode == WritingMode.MEMORY
        restart(mode)
    }

    private fun restart(mode: WritingMode) {
        val ui = ui ?: return
        saved.remove<IntArray>(DONE)
        show(ui.copy(practice = ui.practice.restart(mode), rejected = null, demo = 0))
    }

    fun next() {
        val ui = ui ?: return
        if (ui.index < characters.lastIndex && ui.practice.isComplete) open(ui.index + 1, restore = false)
    }

    private companion object {
        const val INDEX = "index"
        const val MEMORY = "memory"
        const val DONE = "done"
    }
}
