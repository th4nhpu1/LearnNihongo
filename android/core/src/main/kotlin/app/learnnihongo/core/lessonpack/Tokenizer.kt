package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.STEM_NI
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.hasKanji
import app.learnnihongo.core.content.inflect

/**
 * Splits plain Japanese into tokens with the words taught so far and their forms, names, particles and the
 * forms of です.
 * The split with the fewest unknown characters wins, then the fewest tokens, then the longest first one.
 * In a sentence, a space forces a split and [chữ:cách đọc:nghĩa] makes one token of what it holds.
 */
internal class Tokenizer(words: List<Vocab>, names: List<Token>, glossed: List<Token>) {
    class Result(
        val tokens: List<Token>,
        val unknown: List<String>,
        val problems: List<String>,
        /** Forms in the sentence that more than one word has. */
        val ambiguous: List<String>,
    )

    /** For each conjugated text, one token per word that has it; the last is the one used. */
    private val forms = LinkedHashMap<String, MutableList<Pair<Vocab, Token>>>()
    private val lexicon = HashMap<String, Token>()
    private val wordsByText: Map<String, List<Vocab>> = words.groupBy { it.ja }

    init {
        // Later entries win: a taught word beats an older gloss of the same text.
        COPULA.forEach { lexicon[it] = Token(it) }
        PARTICLES.forEach { (text, role) -> lexicon[text] = Token(text, kind = "particle", role = role) }
        glossed.forEach { lexicon[it.t] = it }
        // A form beats an older gloss, never a word, a name, a particle or です.
        // 休みに is the noun 休み and に, not a form of 休む.
        val written = buildSet { words.forEach { add(it.ja) }; names.forEach { add(it.t) }; addAll(PARTICLES.keys) }
        words.distinctBy { it.id }.forEach { addForms(it, written) }
        forms.forEach { (text, found) ->
            if (text !in PARTICLES && text !in COPULA) lexicon[text] = found.last().second
        }
        names.forEach { lexicon[it.t] = it }
        words.forEach { lexicon[it.ja] = Token(it.ja, vocab = it.id) }
    }

    private val longest = lexicon.keys.maxOfOrNull { it.length } ?: 1

    private fun addForms(word: Vocab, written: Set<String>) {
        val wordClass = word.wordClass ?: return
        // The other ways to write the word take the same ending, so speech in kanji still matches.
        val others = word.spellings.map { spelling -> inflect(spelling, word.kana, wordClass) }
        inflect(word.ja, word.kana, wordClass).forEachIndexed { i, form ->
            if (form.written == word.ja) return@forEachIndexed
            if (form.label == STEM_NI && form.written.dropLast(1) in written) return@forEachIndexed
            val token = Token(
                form.written,
                vocab = word.id,
                role = form.label,
                kana = form.kana.takeIf { form.written.hasKanji() },
                spellings = others.mapNotNull { it.getOrNull(i)?.written }.filter { it != form.written }.distinct(),
            )
            val found = forms.getOrPut(form.written) { mutableListOf() }
            if (found.none { it.first.id == word.id }) found += word to token
        }
    }

    /** A warning when [token] is a form that another word has too. */
    private fun doubt(token: Token): String? {
        val found = forms[token.t]?.takeIf { it.size > 1 && lexicon[token.t]?.vocab == token.vocab } ?: return null
        if (found.none { it.first.id == token.vocab }) return null
        fun name(word: Vocab) = if (word.ja == word.kana) word.ja else "${word.ja} (${word.kana})"
        val used = found.first { it.first.id == token.vocab }.first
        return "“${token.t}” là dạng của cả ${found.joinToString(" và ") { name(it.first) }}; đang hiểu là ${name(used)}."
    }

    fun tokenize(sentence: String): Result {
        val tokens = mutableListOf<Token>()
        val unknown = mutableListOf<String>()
        val problems = mutableListOf<String>()
        val ambiguous = mutableListOf<String>()
        var i = 0
        var start = 0
        fun flush(end: Int) {
            if (end > start) split(sentence.substring(start, end), tokens, unknown)
        }
        while (i < sentence.length) {
            val c = sentence[i]
            when {
                c == '[' || c == '［' -> {
                    flush(i)
                    var end = i + 1
                    while (end < sentence.length && sentence[end] != ']' && sentence[end] != '］') end++
                    if (end == sentence.length) problems += "Thiếu dấu ] sau “${sentence.substring(i)}”."
                    marked(sentence.substring(i + 1, end), problems)?.let { tokens += it }
                    i = end + 1
                    start = i
                }
                c == ' ' || c == '\u3000' -> {
                    flush(i)
                    start = ++i
                }
                c in PUNCTUATION -> {
                    flush(i)
                    tokens += Token(c.toString())
                    start = ++i
                }
                else -> i++
            }
        }
        flush(sentence.length)
        tokens.mapNotNullTo(ambiguous, ::doubt)
        return Result(tokens, unknown, problems, ambiguous.distinct())
    }

    private fun marked(inside: String, problems: MutableList<String>): Token? {
        val parts = inside.split(':', '：').map { it.trim() }
        val text = parts[0]
        if (text.isEmpty() || parts.size > 3) {
            problems += "Không hiểu [$inside]. Dùng [chữ], [chữ:cách đọc] hoặc [chữ:cách đọc:nghĩa]."
            return null
        }
        val kana = parts.getOrNull(1)?.ifEmpty { null }
        val vi = parts.getOrNull(2)?.ifEmpty { null }
        val word = wordsByText[text]?.lastOrNull { kana == null || it.kana == kana }
        if (word != null) return Token(text, vocab = word.id, vi = vi)
        val form = forms[text]?.lastOrNull { kana == null || it.first.kana == kana || it.second.kana == kana }
        if (form != null && lexicon[text]?.vocab != null) return form.second.copy(vi = vi)
        val known = lexicon[text]?.takeIf { it.vocab == null }
        if (known?.kind == "particle") return known.copy(role = vi ?: known.role)
        return if (known != null) {
            known.copy(kana = kana ?: known.kana, vi = vi ?: known.vi)
        } else {
            Token(text, kana = kana, vi = vi)
        }
    }

    private fun split(run: String, tokens: MutableList<Token>, unknown: MutableList<String>) {
        val n = run.length
        // Best split of run[i..]: unknown characters, tokens, and the length of the first piece.
        val bad = IntArray(n + 1)
        val count = IntArray(n + 1)
        val take = IntArray(n + 1)
        val known = BooleanArray(n + 1)
        for (i in n - 1 downTo 0) {
            bad[i] = bad[i + 1] + 1
            count[i] = count[i + 1] + 1
            take[i] = 1
            for (length in minOf(longest, n - i) downTo 1) {
                if (run.substring(i, i + length) !in lexicon) continue
                val b = bad[i + length]
                val c = count[i + length] + 1
                if (b < bad[i] || (b == bad[i] && (c < count[i] || (c == count[i] && !known[i])))) {
                    bad[i] = b
                    count[i] = c
                    take[i] = length
                    known[i] = true
                }
            }
        }
        var i = 0
        var missed = ""
        fun flush() {
            if (missed.isEmpty()) return
            tokens += Token(missed)
            unknown += missed
            missed = ""
        }
        while (i < n) {
            val piece = run.substring(i, i + take[i])
            if (known[i]) {
                flush()
                tokens += lexicon.getValue(piece)
            } else {
                missed += piece
            }
            i += take[i]
        }
        flush()
    }

    companion object {
        const val PUNCTUATION = "。、！？!?「」『』…・（）"
        val PARTICLES = linkedMapOf(
            "は" to "chủ đề, đọc “wa”",
            "が" to "chủ ngữ",
            "を" to "tân ngữ, đọc “o”",
            "に" to "nơi, thời điểm, đích đến",
            "で" to "nơi hành động, phương tiện",
            "へ" to "hướng, đọc “e”",
            "と" to "và, cùng với",
            "も" to "cũng",
            "の" to "nối hai danh từ",
            "か" to "câu hỏi",
            "ね" to "xác nhận",
            "よ" to "nhấn mạnh",
            "や" to "và, liệt kê chưa hết",
            "から" to "từ",
            "まで" to "đến",
            "より" to "hơn",
        )
        val COPULA = listOf(
            "です", "でした", "でしょう", "じゃありません", "ではありません", "じゃないです",
            "じゃありませんでした", "ではありませんでした",
        )
    }
}
