package app.learnnihongo.core.hanviet

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.FalseFriend
import app.learnnihongo.core.content.isKanji

/** A word of a lesson. [hanViet] is the whole word when [wholeWord], otherwise one reading per kanji. */
data class WordEntry(
    val id: String,
    val text: String,
    val kana: String,
    val meaning: String,
    val hanViet: String?,
    val wholeWord: Boolean,
    val falseFriend: FalseFriend?,
    val lessonId: String,
    val lesson: Int,
)

/** A kanji. [id] and [lessonId] are null for one that is only in the jouyou data: not taught yet. */
data class KanjiEntry(
    val char: String,
    val hanViet: List<String>,
    val on: List<String>,
    val kun: List<String>,
    val meaning: String?,
    val strokes: Int,
    val id: String?,
    val lessonId: String?,
) {
    val taught: Boolean get() = lessonId != null
}

/** The lesson words written with one kanji. */
data class WordFamily(val kanji: KanjiEntry, val words: List<WordEntry>)

data class SearchResult(
    val words: List<WordEntry> = emptyList(),
    val kanji: List<KanjiEntry> = emptyList(),
    /** Families of the taught kanji found. */
    val families: List<WordFamily> = emptyList(),
    /** Kanji not taught yet: the first few, and how many there are in all. */
    val others: List<KanjiEntry> = emptyList(),
    val otherCount: Int = 0,
) {
    val isEmpty: Boolean get() = words.isEmpty() && kanji.isEmpty() && otherCount == 0
}

/** A kun reading as the app writes it, without the okurigana dot and the affix hyphen. */
private fun plainKun(kun: String) = kun.replace(".", "").replace("-", "")

/** Katakana as hiragana, without the dictionary marks of a kun reading. */
private fun kanaKey(text: String): String = buildString {
    text.forEach { c ->
        when (c) {
            in 'ァ'..'ヶ' -> append(c - 0x60)
            '.', '-', ' ' -> Unit
            else -> append(c)
        }
    }
}

private fun Char.isKana() = this in 'ぁ'..'ゖ' || this in 'ァ'..'ヺ' || this == 'ー'

/** A Vietnamese text with its two search forms. */
private class Viet(text: String) {
    val marked = " " + VietText.marked(text.replace(PUNCTUATION, " "))
    val plain = " " + VietText.plain(text.replace(PUNCTUATION, " "))

    private companion object {
        val PUNCTUATION = Regex("[,;.()“”\"/?!]")
    }
}

/** The typed text: matched at the start of a word, with the marks only if some were typed. */
private class Query(text: String) {
    private val marks = VietText.hasMarks(text)
    private val key = if (marks) VietText.marked(text) else VietText.plain(text)

    /** 2 when whole words match, 1 when the last one is only begun, 0 otherwise. */
    fun rank(text: Viet): Int {
        val where = if (marks) text.marked else text.plain
        return when {
            "$where ".contains(" $key ") -> 2
            where.contains(" $key") -> 1
            else -> 0
        }
    }
}

/**
 * Everything S11 searches and lists, built once from the content and the jouyou data. Building it takes a
 * moment, so call it off the main thread.
 */
class HanVietIndex(content: Content, jouyou: List<JouyouKanji>) {
    private class Indexed<T>(val item: T, val hanViet: List<Viet>, val meaning: Viet?, val kana: List<String>)

    private val words: List<Indexed<WordEntry>>
    private val kanji: List<Indexed<KanjiEntry>>

    val falseFriends: List<WordEntry>
    val families: List<WordFamily>
    val patterns: List<PatternSummary>

    init {
        val wordLesson = LinkedHashMap<String, Pair<String, Int>>()
        val kanjiLesson = LinkedHashMap<String, String>()
        content.lessons.sortedBy { it.number }.forEach { lesson ->
            lesson.vocab.forEach { wordLesson.putIfAbsent(it, lesson.id to lesson.number) }
            lesson.kanji.forEach { kanjiLesson.putIfAbsent(it, lesson.id) }
        }
        val wordEntries = wordLesson.mapNotNull { (id, lesson) ->
            val word = content.vocabById[id] ?: return@mapNotNull null
            val perKanji = word.kanji.mapNotNull { it.hv }.joinToString(" ").ifEmpty { null }
            WordEntry(
                word.id, word.ja, word.kana, word.vi, word.hanviet ?: perKanji, word.hanviet != null,
                word.falseFriend, lesson.first, lesson.second,
            )
        }
        words = wordEntries.map {
            Indexed(it, listOfNotNull(it.hanViet?.let(::Viet)), Viet(it.meaning), listOf(kanaKey(it.kana)))
        }

        val data = jouyou.associateBy { it.char }
        val taught = kanjiLesson.mapNotNull { (id, lessonId) ->
            val k = content.kanjiById[id] ?: return@mapNotNull null
            val all = data[k.char]
            KanjiEntry(k.char, k.hv, k.on, k.kun, k.vi, k.strokes, k.id, lessonId) to (all?.on ?: k.on)
        }
        val taughtChars = taught.map { it.first.char }.toSet()
        val others = jouyou.filter { it.char !in taughtChars }.map {
            KanjiEntry(it.char, HanVietCorrections.apply(it.char, it.hv), it.on, it.kun.map(::plainKun).distinct(), null, it.strokes, null, null)
        }
        kanji = (taught.map { it.first } + others).map { k ->
            Indexed(k, k.hanViet.map(::Viet), k.meaning?.let(::Viet), (k.on + k.kun).map(::kanaKey))
        }

        falseFriends = wordEntries.filter { it.falseFriend != null }
        families = taught.map { (entry, _) -> family(entry) }
            .filter { it.words.size >= 2 }
            .sortedByDescending { it.words.size }

        // For the counts a taught kanji brings all its on readings, not only the ones the lesson lists.
        val forPatterns = taught.mapNotNull { (k, allOn) ->
            k.hanViet.firstOrNull()?.let { PatternKanji(k.char, it, allOn.map(::kanaKey), k.strokes, true) }
        } + others.mapNotNull { k ->
            k.hanViet.firstOrNull()?.let { PatternKanji(k.char, it, k.on.map(::kanaKey), k.strokes, false) }
        }
        patterns = SoundPattern.entries.map { summarise(it, forPatterns) }
    }

    private fun family(kanji: KanjiEntry) = WordFamily(kanji, words.map { it.item }.filter { kanji.char in it.text })

    fun search(text: String, otherLimit: Int = 20): SearchResult {
        val query = text.trim()
        if (query.isEmpty()) return SearchResult()
        val chars = query.filter { it.isKanji() }.map { it.toString() }.toSet()
        val kana = if (query.all { it.isKana() || it.isWhitespace() }) kanaKey(query) else null
        return when {
            chars.isNotEmpty() -> result(
                words.filter { w -> query in w.item.text || chars.any { it in w.item.text } }.map { it.item }
                    .sortedBy { if (it.text == query) 0 else if (query in it.text) 1 else 2 },
                kanji.filter { it.item.char in chars }.map { it.item }.sortedBy { query.indexOf(it.char) },
                otherLimit,
            )

            kana != null -> result(
                words.filter { w -> w.kana.any { kana in it } || kana in kanaKey(w.item.text) }
                    .sortedBy { w -> if (w.kana.first() == kana) 0 else 1 }
                    .map { it.item },
                kanji.filter { k -> k.kana.any { it.startsWith(kana) } }
                    .sortedBy { k -> if (kana in k.kana) 0 else 1 }
                    .map { it.item },
                otherLimit,
            )

            else -> {
                val q = Query(query)
                // Hán Việt first, whole syllables before begun ones, then meaning.
                fun <T> rank(entry: Indexed<T>): Int {
                    val hv = entry.hanViet.maxOfOrNull(q::rank) ?: 0
                    if (hv > 0) return hv + 2
                    return entry.meaning?.let(q::rank) ?: 0
                }
                fun <T> found(list: List<Indexed<T>>) =
                    list.map { it.item to rank(it) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
                result(found(words), found(kanji), otherLimit)
            }
        }
    }

    private fun result(words: List<WordEntry>, found: List<KanjiEntry>, otherLimit: Int): SearchResult {
        val (taught, others) = found.partition { it.taught }
        return SearchResult(
            words = words,
            kanji = taught,
            families = taught.map(::family).filter { it.words.size >= 2 },
            others = others.take(otherLimit),
            otherCount = others.size,
        )
    }
}
