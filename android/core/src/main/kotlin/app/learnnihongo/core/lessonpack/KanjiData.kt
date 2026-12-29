package app.learnnihongo.core.lessonpack

import java.io.InputStream

/** What the compiler knows about a kanji. [kun] keeps KANJIDIC2's "." and "-" marks. */
data class KanjiInfo(
    val char: String,
    val strokes: Int,
    val on: List<String>,
    val kun: List<String>,
    val hv: List<String>,
    val paths: List<String>,
)

fun interface KanjiData {
    /** Only the kanji that have data are in the result. */
    fun lookup(chars: Set<String>): Map<String, KanjiInfo>
}

/**
 * assets/kanjidata/jouyou.tsv, written by tools/extract_kanjidata.py. Each lookup reads the file once,
 * line by line, and keeps only the kanji asked for.
 */
class KanjiDataFile(private val open: () -> InputStream) : KanjiData {
    override fun lookup(chars: Set<String>): Map<String, KanjiInfo> {
        if (chars.isEmpty()) return emptyMap()
        val out = HashMap<String, KanjiInfo>()
        open().bufferedReader(Charsets.UTF_8).use { reader ->
            while (out.size < chars.size) {
                val line = reader.readLine() ?: break
                val char = line.substringBefore('\t')
                if (char !in chars) continue
                val fields = line.split('\t')
                if (fields.size != 6) continue
                fun list(i: Int, by: Char = ',') = fields[i].split(by).filter { it.isNotEmpty() }
                out[char] = KanjiInfo(
                    char, fields[1].toInt(), list(2), list(3), list(4), list(5, '|'),
                )
            }
        }
        return out
    }
}
