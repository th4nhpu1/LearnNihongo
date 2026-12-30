package app.learnnihongo.core.hanviet

import java.text.Normalizer
import java.util.Locale

/** Vietnamese text as the search compares it. */
object VietText {
    /** Huyền, sắc, ngã, hỏi, nặng. The other marks (â, ă, ơ, ư) belong to the letter. */
    private val TONES = setOf('\u0300', '\u0301', '\u0303', '\u0309', '\u0323')
    private val SPACES = Regex("\\s+")
    private val LOCALE = Locale.forLanguageTag("vi")

    private fun clean(text: String) = text.trim().lowercase(LOCALE).replace(SPACES, " ")

    /** Lower case without any mark: "Đông" is "dong". */
    fun plain(text: String): String = Normalizer.normalize(clean(text), Normalizer.Form.NFD)
        .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
        .replace('đ', 'd')

    /** Lower case with each syllable's tone moved to its end, so that "hoà" and "hòa" are the same. */
    fun marked(text: String): String = clean(text).split(' ').joinToString(" ") { syllable ->
        val parts = Normalizer.normalize(syllable, Normalizer.Form.NFD)
        val tones = parts.filter { it in TONES }
        Normalizer.normalize(parts.filterNot { it in TONES }, Normalizer.Form.NFC) + tones
    }

    /** True when [text] was typed with a tone mark, a letter mark or đ. */
    fun hasMarks(text: String): Boolean = plain(text) != clean(text)
}
