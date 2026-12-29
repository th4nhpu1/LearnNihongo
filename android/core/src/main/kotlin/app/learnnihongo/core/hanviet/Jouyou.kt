package app.learnnihongo.core.hanviet

/** One line of assets/kanjidata/jouyou.tsv without the stroke paths. [kun] keeps the "." and "-" marks. */
data class JouyouKanji(
    val char: String,
    val strokes: Int,
    val on: List<String>,
    val kun: List<String>,
    val hv: List<String>,
)

fun parseJouyou(lines: Sequence<String>): List<JouyouKanji> = lines.mapNotNull { line ->
    val fields = line.split('\t', limit = 6)
    if (fields.size != 6) return@mapNotNull null
    fun list(i: Int) = fields[i].split(',').filter { it.isNotEmpty() }
    JouyouKanji(fields[0], fields[1].toIntOrNull() ?: return@mapNotNull null, list(2), list(3), list(4))
}.toList()
