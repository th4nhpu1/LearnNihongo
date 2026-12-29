package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab

/**
 * Splits plain Japanese into tokens with the words taught so far, names, particles and the forms of です.
 * The split with the fewest unknown characters wins, then the fewest tokens, then the longest first one.
 * In a sentence, a space forces a split and [chữ:cách đọc:nghĩa] makes one token of what it holds.
 */
internal class Tokenizer(words: List<Vocab>, names: List<Token>, glossed: List<Token>) {
    class Result(val tokens: List<Token>, val unknown: List<String>, val problems: List<String>)

    private val lexicon = HashMap<String, Token>()
    private val wordsByText: Map<String, List<Vocab>> = words.groupBy { it.ja }

    init {
        // Later entries win: a taught word beats an older gloss of the same text.
        COPULA.forEach { lexicon[it] = Token(it) }
        PARTICLES.forEach { (text, role) -> lexicon[text] = Token(text, kind = "particle", role = role) }
        glossed.forEach { lexicon[it.t] = it }
        names.forEach { lexicon[it.t] = it }
        words.forEach { lexicon[it.ja] = Token(it.ja, vocab = it.id) }
    }

    private val longest = lexicon.keys.maxOfOrNull { it.length } ?: 1

    fun tokenize(sentence: String): Result {
        val tokens = mutableListOf<Token>()
        val unknown = mutableListOf<String>()
        val problems = mutableListOf<String>()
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
        return Result(tokens, unknown, problems)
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
