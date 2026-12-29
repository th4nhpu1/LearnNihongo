package app.learnnihongo.core.hanviet

/** A tendency: a Hán Việt [endings] often goes with an on reading that ends in [kana]. */
enum class SoundPattern(val endings: List<String>, val kana: List<String>) {
    N_M(listOf("n", "m"), listOf("ん")),
    C_CH(listOf("c", "ch"), listOf("く", "き")),
    T(listOf("t"), listOf("つ", "ち")),
    NG_NH(listOf("ng", "nh"), listOf("う", "い"));

    fun appliesTo(hanViet: String): Boolean = ending(hanViet) in endings

    /** True when the on reading [on] ends the way the pattern expects. */
    fun matches(on: String): Boolean = split(on) != null

    /** [on] cut before the part the pattern predicts, or null. */
    fun split(on: String): Pair<String, String>? {
        if (on.length < 2) return null
        val last = on.last()
        val fits = when (this) {
            N_M -> last == 'ん'
            C_CH -> last == 'く' || last == 'き'
            T -> last == 'つ' || last == 'ち'
            // Only a long vowel: う after an o or u sound, い after an e sound. すい and かい are not.
            NG_NH -> (last == 'う' && on[on.length - 2] in BEFORE_U) || (last == 'い' && on[on.length - 2] in BEFORE_I)
        }
        return if (fits) on.dropLast(1) to last.toString() else null
    }

    companion object {
        private const val BEFORE_U = "おこそとのほもよろごぞどぼぽょうくすつぬふむゆるぐずづぶぷゅ"
        private const val BEFORE_I = "えけせてねへめれげぜでべぺ"

        /** The final consonant of a Hán Việt syllable that a pattern can speak about, or null. */
        fun ending(hanViet: String): String? {
            val plain = VietText.plain(hanViet)
            return listOf("ng", "nh", "ch", "n", "m", "c", "t").firstOrNull { plain.endsWith(it) }
        }

        /** [hanViet] cut before its final consonant: "quốc" is "quố" and "c". */
        fun splitHanViet(hanViet: String): Pair<String, String> {
            val length = ending(hanViet)?.length ?: 0
            return hanViet.dropLast(length) to hanViet.takeLast(length)
        }
    }
}

/** A kanji of the data set as the patterns see it: [hanViet] is its main reading. */
data class PatternKanji(
    val char: String,
    val hanViet: String,
    val on: List<String>,
    val strokes: Int,
    /** Taught in a lesson of the content. */
    val taught: Boolean,
)

/** One kanji under a pattern. [on] is the reading shown, cut as [SoundPattern.split] does when it fits. */
data class PatternExample(
    val char: String,
    val hanVietHead: String,
    val hanVietEnding: String,
    val onHead: String,
    val onEnding: String,
    val taught: Boolean,
)

data class PatternSummary(
    val pattern: SoundPattern,
    /** Kanji with such a Hán Việt and at least one on reading that fits. */
    val supporting: Int,
    /** Kanji with such a Hán Việt and no on reading that fits. */
    val against: Int,
    val examples: List<PatternExample>,
    val exceptions: List<PatternExample>,
)

/**
 * Which kanji to show first once the taught ones are taken: the design's examples, and exceptions that
 * were checked by hand. A kanji named here is only shown if the data puts it in that group.
 */
private val SHOW_FIRST = mapOf(
    SoundPattern.N_M to "山三新",
    SoundPattern.C_CH to "学国石実",
    SoundPattern.T to "出一日不帥",
    SoundPattern.NG_NH to "東生種",
)

fun summarise(pattern: SoundPattern, kanji: List<PatternKanji>, examples: Int = 3, exceptions: Int = 2): PatternSummary {
    val applies = kanji.filter { pattern.appliesTo(it.hanViet) && it.on.isNotEmpty() }
    val (fit, against) = applies.partition { k -> k.on.any(pattern::matches) }
    val preferred = SHOW_FIRST.getValue(pattern)
    val order = compareByDescending<PatternKanji> { it.taught }
        .thenBy { preferred.indexOf(it.char).let { i -> if (i < 0) preferred.length else i } }
        .thenBy { it.strokes }
        .thenBy { it.char }

    fun show(k: PatternKanji): PatternExample {
        val (head, ending) = SoundPattern.splitHanViet(k.hanViet)
        val on = k.on.firstNotNullOfOrNull(pattern::split) ?: (k.on.first() to "")
        return PatternExample(k.char, head, ending, on.first, on.second, k.taught)
    }
    // The examples cover as many of the pattern's endings and kana as they can.
    val sorted = fit.sortedWith(order)
    val chosen = sorted.take(examples).toMutableList()
    val missing = pattern.endings.filter { end -> chosen.none { SoundPattern.ending(it.hanViet) == end } }
    missing.forEach { end ->
        val other = sorted.firstOrNull { SoundPattern.ending(it.hanViet) == end } ?: return@forEach
        val spare = chosen.indexOfLast { c ->
            chosen.count { SoundPattern.ending(it.hanViet) == SoundPattern.ending(c.hanViet) } > 1
        }
        if (spare >= 0) chosen[spare] = other
    }
    return PatternSummary(
        pattern,
        fit.size,
        against.size,
        chosen.map(::show),
        against.sortedWith(order).take(exceptions).map(::show),
    )
}
