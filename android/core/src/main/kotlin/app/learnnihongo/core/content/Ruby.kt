package app.learnnihongo.core.content

/** One character of a written word; [hv] is its Hán Việt, for kanji only. */
data class CharUnit(val char: String, val hv: String? = null)

/**
 * A token ready to draw: the word, the reading that goes above it when tapped (only for words with kanji)
 * and, for each character, the Hán Việt that goes under it.
 */
data class RubyWord(val token: Token, val chars: List<CharUnit>, val reading: String?) {
    val text: String get() = token.t
    val hasHanViet: Boolean get() = chars.any { it.hv != null }
}

fun Char.isKanji(): Boolean = this in '\u4E00'..'\u9FFF' || this in '\u3400'..'\u4DBF' || this == '々'

fun String.hasKanji(): Boolean = any { it.isKanji() }

/** Punctuation must not start a line, so it is drawn with the word before it. */
fun Token.isPunctuation(): Boolean = t.isNotEmpty() && t.all { it in "。、！？!?.,…「」『』（）() 　" }

fun rubyWord(token: Token, content: Content?): RubyWord {
    val vocab = token.vocab?.let { content?.vocabById?.get(it) }
    val chars = token.t.map { c ->
        val char = c.toString()
        val hv = if (!c.isKanji()) {
            null
        } else {
            vocab?.kanji?.firstOrNull { it.char == char }?.hv ?: content?.kanjiByChar?.get(char)?.hv?.firstOrNull()
        }
        CharUnit(char, hv)
    }
    val reading = if (!token.t.hasKanji()) null else token.kana ?: vocab?.takeIf { it.ja == token.t }?.kana
    return RubyWord(token, chars, reading)
}
