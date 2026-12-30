package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.isKanji

/** Shares the reading of a word out among its kanji, from the readings each kanji is known to have. */
internal object ReadingSplitter {
    sealed interface Result {
        /** [kana] has one entry per kanji of the word. [guessed] is the index of a reading not in the data. */
        data class Split(val kana: List<String>, val guessed: Int? = null) : Result
        data object Ambiguous : Result
        /** The kana characters of the word are not in its reading. */
        data object Mismatch : Result
        /** A special reading that belongs to the word as a whole, such as 今日. */
        data object Whole : Result
    }

    private data class Path(val parts: List<String>, val changes: Int, val guessed: Int?)

    fun split(ja: String, kana: String, info: Map<String, KanjiInfo>): Result {
        val target = hiragana(kana)
        if (ja.none { it.isKanji() }) {
            return if (hiragana(ja) == target) Result.Split(emptyList()) else Result.Mismatch
        }
        search(ja, target, info, false).let { found ->
            if (found.isNotEmpty()) return pick(found, kana)
        }
        val guessed = search(ja, target, info, true)
        if (guessed.isNotEmpty()) return pick(guessed, kana)
        val literal = ja.filterNot { it.isKanji() }.let(::hiragana)
        var from = 0
        for (c in literal) {
            from = target.indexOf(c, from) + 1
            if (from == 0) return Result.Mismatch
        }
        return Result.Whole
    }

    private fun pick(found: List<Path>, kana: String): Result {
        val fewest = found.minOf { it.changes }
        val best = found.filter { it.changes == fewest }.distinctBy { it.parts }
        if (best.size != 1) return Result.Ambiguous
        return Result.Split(best[0].parts, best[0].guessed)
    }

    private fun search(ja: String, target: String, info: Map<String, KanjiInfo>, mayGuess: Boolean): List<Path> {
        val out = mutableListOf<Path>()
        val hanCount = ja.count { it.isKanji() }

        // Bounds the search for a long run of kanji that does not fit its reading.
        var steps = 0

        fun walk(i: Int, at: Int, parts: List<String>, changes: Int, guessed: Int?) {
            if (out.size > 200 || ++steps > 100_000) return
            if (i == ja.length) {
                if (at == target.length) out += Path(parts, changes, guessed)
                return
            }
            val c = ja[i]
            if (!c.isKanji()) {
                if (at < target.length && target[at] == hiragana(c.toString())[0]) {
                    walk(i + 1, at + 1, parts, changes, guessed)
                }
                return
            }
            val first = parts.isEmpty()
            val last = parts.size == hanCount - 1
            candidates(ja, i, parts, info, first, last).forEach { (reading, change) ->
                if (target.startsWith(reading, at)) {
                    walk(i + 1, at + reading.length, parts + reading, changes + change, guessed)
                }
            }
            // One kanji of a compound may take what the others leave.
            if (mayGuess && guessed == null && hanCount > 1) {
                for (end in at + 1..target.length) {
                    walk(i + 1, end, parts + target.substring(at, end), changes, parts.size)
                }
            }
        }
        walk(0, 0, emptyList(), 0, null)
        return out
    }

    private fun candidates(
        ja: String,
        i: Int,
        parts: List<String>,
        info: Map<String, KanjiInfo>,
        first: Boolean,
        last: Boolean,
    ): List<Pair<String, Int>> {
        val repeat = ja[i] == '々'
        val known = if (repeat) {
            listOfNotNull(parts.lastOrNull())
        } else {
            info[ja[i].toString()]?.let { k ->
                k.on + k.kun.flatMap { listOf(it.substringBefore('.').replace("-", ""), it.replace(".", "").replace("-", "")) }
            }.orEmpty()
        }
        val out = LinkedHashMap<String, Int>()
        fun add(reading: String, changes: Int) {
            if (reading.isNotEmpty() && (out[reading] ?: Int.MAX_VALUE) > changes) out[reading] = changes
        }
        known.map(::hiragana).forEach { base ->
            add(base, 0)
            if (!first) VOICED[base.first()]?.forEach { add(it + base.drop(1), 1) }
            if (!last && base.length > 1 && base.last() in "くきつち") add(base.dropLast(1) + "っ", 1)
        }
        return out.map { it.key to it.value }
    }

    private val VOICED: Map<Char, String> = buildMap {
        "かがきぎくぐけげこごさざしじすずせぜそぞただちぢつづてでとど".chunked(2).forEach { put(it[0], it.substring(1)) }
        "はばぱひびぴふぶぷへべぺほぼぽ".chunked(3).forEach { put(it[0], it.substring(1)) }
    }
}
