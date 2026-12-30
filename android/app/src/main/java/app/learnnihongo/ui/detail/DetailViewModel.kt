package app.learnnihongo.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.FalseFriend
import app.learnnihongo.core.content.Kanji
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.inflect
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.core.content.isVerb
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.srs.CardKey
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.ScreenAudio
import app.learnnihongo.ui.StudyDeps
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.grammar.Example
import app.learnnihongo.ui.grammar.example
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One kanji as S06 shows it. [hanViet] has the reading of this word first; empty when none is known. */
data class KanjiInfo(
    val id: String?,
    val char: String,
    val hanViet: List<String>,
    val meaning: String?,
    val on: List<String>,
    val kun: List<String>,
    val strokes: Int,
    val writable: Boolean,
)

data class WordRow(val id: String, val text: String, val kana: String, val meaning: String)

data class Detail(
    val id: String,
    val kind: ItemKind,
    val text: String,
    val chars: List<CharUnit>,
    val reading: String?,
    val meaning: String,
    /** The whole word read as a Vietnamese word, only for a Sino-Japanese compound. */
    val hanViet: String?,
    /** A compound whose characters' Hán Việt only helps memory (UC04 3a). */
    val hanVietByCharacterOnly: Boolean,
    /** UC04 3c: the reading cannot be put together from the kanji. */
    val specialReading: Boolean,
    val falseFriend: FalseFriend?,
    val note: String?,
    /** For a word: its kanji. For a kanji: itself. */
    val kanji: List<KanjiInfo>,
    val words: List<WordRow>,
    val lessons: List<String>,
    /** The first lesson that teaches the item; null when none lists it. */
    val lessonId: String?,
    val speech: String,
    /** For a verb or adjective: its class and, for a verb, the ます form. */
    val grammar: String? = null,
)

private fun grammarLine(word: Vocab): String? {
    val wordClass = word.wordClass ?: return null
    val masu = if (wordClass.isVerb) inflect(word.ja, word.kana, wordClass).firstOrNull() else null
    if (masu == null) return wordClass.title
    val reading = if (masu.written == masu.kana) "" else "（${masu.kana}）"
    return "${wordClass.title} · thể ます: ${masu.written}$reading"
}

private fun info(content: Content, kanji: Kanji?, char: String, wordHv: String?): KanjiInfo {
    val readings = listOfNotNull(wordHv) + kanji?.hv.orEmpty().filter { !it.equals(wordHv, ignoreCase = true) }
    return KanjiInfo(
        id = kanji?.id,
        char = char,
        hanViet = readings,
        meaning = kanji?.vi,
        on = kanji?.on.orEmpty(),
        kun = kanji?.kun.orEmpty(),
        strokes = kanji?.strokes ?: content.strokes[char]?.size ?: 0,
        writable = !content.strokes[char].isNullOrEmpty(),
    )
}

private fun lessonLines(content: Content, id: String) = content.lessons
    .filter { id in it.vocab || id in it.kanji }
    .map { "Bài ${it.number}: ${it.title}" }

private fun lessonOf(content: Content, id: String) =
    content.lessons.firstOrNull { id in it.vocab || id in it.kanji }?.id

fun wordDetail(content: Content, word: Vocab): Detail = Detail(
    id = word.id,
    kind = ItemKind.WORD,
    text = word.ja,
    chars = word.ja.map { c ->
        CharUnit(c.toString(), if (c.isKanji()) word.kanji.firstOrNull { it.char == c.toString() }?.hv else null)
    },
    reading = word.kana.takeIf { it != word.ja },
    meaning = word.vi,
    hanViet = word.hanviet,
    hanVietByCharacterOnly = word.hanviet == null && word.kanji.size > 1,
    specialReading = word.kanji.any { it.kana == null },
    falseFriend = word.falseFriend,
    note = word.note,
    kanji = word.kanji.map { info(content, content.kanjiByChar[it.char], it.char, it.hv) },
    words = emptyList(),
    lessons = lessonLines(content, word.id),
    lessonId = lessonOf(content, word.id),
    speech = word.kana,
    grammar = grammarLine(word),
)

fun kanjiDetail(content: Content, kanji: Kanji): Detail = Detail(
    id = kanji.id,
    kind = ItemKind.KANJI,
    text = kanji.char,
    chars = listOf(CharUnit(kanji.char, kanji.hv.firstOrNull())),
    reading = null,
    meaning = kanji.vi,
    hanViet = null,
    hanVietByCharacterOnly = false,
    specialReading = false,
    falseFriend = null,
    note = null,
    kanji = listOf(info(content, kanji, kanji.char, kanji.hv.firstOrNull())),
    words = kanji.words.mapNotNull { content.vocabById[it] }.map { WordRow(it.id, it.ja, it.kana, it.vi) },
    lessons = lessonLines(content, kanji.id),
    lessonId = lessonOf(content, kanji.id),
    speech = kanji.kun.firstOrNull() ?: kanji.on.firstOrNull() ?: kanji.char,
)

fun detail(content: Content, id: String): Detail? =
    content.vocabById[id]?.let { wordDetail(content, it) } ?: content.kanjiById[id]?.let { kanjiDetail(content, it) }

data class DetailState(
    /** Null when the item is not in the content. */
    val detail: Detail?,
    val added: Boolean = false,
    val example: Example? = null,
    val alwaysFurigana: Boolean = false,
    val audio: AudioUi = AudioUi(),
)

/** A sound pattern that fits one of the item's kanji (UC04 step 5): "-[ending]" gives the [on] reading. */
data class SoundHint(val pattern: SoundPattern, val ending: String, val on: String)

/** Each pattern once, judged by the reading of the kanji that comes first: the one of this word. */
fun soundHints(detail: Detail): List<SoundHint> = detail.kanji.mapNotNull { kanji ->
    val hanViet = kanji.hanViet.firstOrNull() ?: return@mapNotNull null
    val pattern = SoundPattern.entries.firstOrNull { it.appliesTo(hanViet) } ?: return@mapNotNull null
    val on = kanji.on.firstOrNull(pattern::matches) ?: return@mapNotNull null
    SoundHint(pattern, SoundPattern.ending(hanViet)!!, on)
}.distinctBy { it.pattern }

/** The first grammar example that uses the word. */
private fun exampleOf(content: Content, id: String) =
    content.lessons.flatMap { it.grammar }.flatMap { it.examples }.firstOrNull { s -> s.ja.any { it.vocab == id } }

class DetailViewModel(private val deps: StudyDeps, private val itemId: String) : ViewModel() {
    private val audio = ScreenAudio(deps.speaker)
    private var shown: DetailState? = null

    val state: StateFlow<UiState<DetailState>> =
        combine(
            flow { emit(deps.content.content()) },
            deps.study.reviewState,
            deps.settings,
            audio.ui,
        ) { result, review, settings, sound ->
            result.fold(
                onSuccess = { content ->
                    val detail = detail(content, itemId)
                    UiState.Ready(
                        DetailState(
                            detail = detail,
                            added = Direction.entries.any { CardKey(itemId, it) in review.cards },
                            example = exampleOf(content, itemId)?.let { example(content, it) },
                            alwaysFurigana = settings.alwaysShowFurigana,
                            audio = sound,
                        ).also { shown = it },
                    )
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun add() {
        val detail = shown?.detail ?: return
        viewModelScope.launch { deps.study.addToReview(detail.id, detail.kind) }
    }

    fun play() {
        val detail = shown?.detail ?: return
        audio.toggle(WORD, detail.speech)
    }

    fun playExample() {
        val example = shown?.example ?: return
        audio.toggle(EXAMPLE, example.speech)
    }

    fun stopAudio() = audio.stop()

    companion object {
        const val WORD = "word"
        const val EXAMPLE = "example"
    }
}
