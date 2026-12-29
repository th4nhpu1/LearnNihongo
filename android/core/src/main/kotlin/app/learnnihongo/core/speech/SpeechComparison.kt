package app.learnnihongo.core.speech

import java.text.Normalizer

/**
 * One word of the target phrase. [kana] is its reading, if known. [spellings] are further ways a
 * recogniser may write it (another kanji, digits); without one, such text has no known reading
 * and does not match.
 */
data class SpeechToken(val text: String, val kana: String? = null, val spellings: List<String> = emptyList())

/** [index] is the position in the target token list; punctuation tokens get no entry. */
data class WordMatch(val index: Int, val text: String, val matched: Boolean)

/** Which words were recognised. It says nothing about pronunciation. */
data class SpeechMatch(val words: List<WordMatch>, val heard: String) {
    val unrecognized: List<WordMatch> get() = words.filterNot { it.matched }
    val allMatched: Boolean get() = words.all { it.matched }
}

object SpeechComparison {
    /** The best of the recogniser's alternatives, or null when nothing was heard (UC06 4a). */
    fun compare(target: List<SpeechToken>, alternatives: List<String>): SpeechMatch? {
        val words = target.mapIndexedNotNull { index, token ->
            val forms = forms(token)
            if (forms.isEmpty()) null else Word(index, token.text, forms)
        }
        var best: SpeechMatch? = null
        var bestScore = -1
        for (heard in alternatives) {
            val normal = normalize(heard)
            if (normal.isEmpty()) continue
            val (score, matched) = align(words, normal)
            if (score > bestScore) {
                bestScore = score
                best = SpeechMatch(words.mapIndexed { i, w -> WordMatch(w.index, w.text, matched[i]) }, heard)
            }
        }
        return best
    }

    private class Word(val index: Int, val text: String, val forms: List<String>)

    private fun forms(token: SpeechToken): List<String> {
        val written = normalize(token.text)
        if (written.isEmpty()) return emptyList()
        // Particles are often written the way they sound.
        val spoken = when (written) {
            "は" -> "わ"
            "へ" -> "え"
            "を" -> "お"
            else -> null
        }
        return (listOfNotNull(written, token.kana?.let(::normalize), spoken) + token.spellings.map(::normalize))
            .filter { it.isNotEmpty() }
            .distinct()
    }

    /** NFKC for width, katakana to hiragana, and only letters and digits kept. */
    internal fun normalize(text: String): String = buildString {
        for (c in Normalizer.normalize(text, Normalizer.Form.NFKC)) {
            val h = if (c in 'ァ'..'ヶ') c - 0x60 else c
            if (h == 'ー' || h == '々' || h.isLetterOrDigit()) append(h.lowercaseChar())
        }
    }

    // Matches words in order against the heard text, skipping unknown text and missed words,
    // so that as many characters of the target as possible are covered.
    private fun align(words: List<Word>, heard: String): Pair<Int, BooleanArray> {
        val heardLong = longVowels(heard)
        val best = Array(words.size + 1) { IntArray(heard.length + 1) }
        val take = Array(words.size) { IntArray(heard.length + 1) }
        for (i in words.indices.reversed()) {
            // Weigh a word by its longest form so that writing it in kanji counts as much as in kana.
            val weight = words[i].forms.maxOf { it.length } * 100 + 1
            val forms = words[i].forms.map { it to longVowels(it) }
            for (j in heard.length downTo 0) {
                var value = best[i + 1][j]
                var used = 0
                if (j < heard.length) {
                    if (best[i][j + 1] > value) {
                        value = best[i][j + 1]
                        used = -1
                    }
                    for ((raw, long) in forms) {
                        if (!matchesAt(heard, heardLong, j, raw, long)) continue
                        val candidate = weight + best[i + 1][j + raw.length]
                        if (candidate > value) {
                            value = candidate
                            used = raw.length
                        }
                    }
                }
                best[i][j] = value
                take[i][j] = used
            }
        }
        val matched = BooleanArray(words.size)
        var i = 0
        var j = 0
        while (i < words.size) {
            val used = take[i][j]
            when {
                used < 0 -> j++
                used == 0 -> i++
                else -> {
                    matched[i] = true
                    j += used
                    i++
                }
            }
        }
        return best[0][0] to matched
    }

    private fun matchesAt(heard: String, heardLong: String, at: Int, raw: String, long: String): Boolean =
        at + raw.length <= heard.length &&
            raw.indices.all { heard[at + it] == raw[it] || heardLong[at + it] == long[it] }

    private const val A_ROW = "あかがさざただなはばぱまやらわぁゃゎ"
    private const val I_ROW = "いきぎしじちぢにひびぴみりぃ"
    private const val U_ROW = "うくぐすずつづぬふぶぷむゆるぅゅゔ"
    private const val E_ROW = "えけげせぜてでねへべぺめれぇ"
    private const val O_ROW = "おこごそぞとどのほぼぽもよろをぉょ"

    // Writes every long vowel one way: ー as the vowel it lengthens, おう as おお, えい as ええ.
    private fun longVowels(text: String): String {
        val out = StringBuilder(text)
        for (i in 1 until out.length) {
            val previous = out[i - 1]
            val c = out[i]
            out[i] = when {
                c == 'ー' && previous in A_ROW -> 'あ'
                c == 'ー' && previous in I_ROW -> 'い'
                c == 'ー' && previous in U_ROW -> 'う'
                (c == 'ー' || c == 'い') && previous in E_ROW -> 'え'
                (c == 'ー' || c == 'う') && previous in O_ROW -> 'お'
                else -> c
            }
        }
        return out.toString()
    }
}
