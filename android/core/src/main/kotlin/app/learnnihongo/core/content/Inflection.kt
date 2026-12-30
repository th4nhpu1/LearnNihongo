package app.learnnihongo.core.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How a word conjugates. [code] is what a lesson file writes after "loại:", [title] what a screen shows. */
@Serializable
enum class WordClass(val code: String, val title: String) {
    @SerialName("godan") GODAN("động 1", "Động từ nhóm 1"),
    @SerialName("ichidan") ICHIDAN("động 2", "Động từ nhóm 2"),
    @SerialName("irregular") IRREGULAR("động 3", "Động từ nhóm 3"),
    @SerialName("adj-i") I_ADJECTIVE("tính い", "Tính từ い"),
    @SerialName("adj-na") NA_ADJECTIVE("tính な", "Tính từ な"),
}

val WordClass.isVerb: Boolean get() = this == WordClass.GODAN || this == WordClass.ICHIDAN || this == WordClass.IRREGULAR

/** The ます stem with に, as in 見に行く. The bare stem is not a form. */
const val STEM_NI = "Dạng ます bỏ ます, thêm に"

/** One form of a word. [label] is the Vietnamese name shown to the learner. */
data class Form(val written: String, val kana: String, val label: String)

/** Whether a word written [written] and read [kana] can conjugate as [wordClass]. */
fun WordClass.fits(written: String, kana: String): Boolean {
    fun both(end: String) = written.endsWith(end) && kana.endsWith(end)
    return when (this) {
        WordClass.GODAN -> written != "来る" && written.length > 1 &&
            written.last() in GODAN_ROWS && kana.lastOrNull() == written.last()
        WordClass.ICHIDAN -> written != "来る" && both("る") && kana.length > 1 && kana[kana.length - 2] in I_E_ROWS
        WordClass.IRREGULAR -> both("する") || (written == "来る" || written == "くる") && kana == "くる"
        WordClass.I_ADJECTIVE -> both("い") && written.length > 1
        WordClass.NA_ADJECTIVE -> true
    }
}

/**
 * The forms of a word that lessons may use, empty when the word does not fit [wordClass]. です is not part
 * of a form, and neither is the bare ます stem.
 */
fun inflect(written: String, kana: String, wordClass: WordClass): List<Form> {
    if (!wordClass.fits(written, kana)) return emptyList()
    return when (wordClass) {
        WordClass.NA_ADJECTIVE -> listOf(Form(written + "な", kana + "な", "Dạng な"))
        WordClass.I_ADJECTIVE -> iForms(written, kana)
        else -> verbForms(written, kana, wordClass)
    }
}

/** A piece of a form as written and as read. */
private data class Stem(val written: String, val kana: String) {
    operator fun plus(end: String) = Stem(written + end, kana + end)
    fun form(end: String, label: String) = Form(written + end, kana + end, label)
}

/** The three stems a verb builds on, and its て and た forms. */
private class Stems(val masu: Stem, val nai: Stem, val te: Stem, val ta: Stem)

private fun verbForms(written: String, kana: String, wordClass: WordClass): List<Form> {
    val stems = when (wordClass) {
        WordClass.GODAN -> godan(written, kana)
        WordClass.ICHIDAN -> Stem(written.dropLast(1), kana.dropLast(1)).let { Stems(it, it, it + "て", it + "た") }
        else -> irregular(written, kana)
    }
    // ある has no あらない: its plain negative is ない alone.
    val nai = if (wordClass == WordClass.GODAN && kana == "ある") Stem("", "") else stems.nai
    val polite = listOf("ます", "ません", "ました", "ませんでした", "ましょう").map { stems.masu.form(it, "Dạng $it") }
    val want = stems.masu + "た"
    val wish = listOf("い", "く", "くて", "くない", "くなかった", "かった").map { want.form(it, "Dạng た$it") }
    val linked = listOf(Form(stems.te.written, stems.te.kana, "Dạng て"), Form(stems.ta.written, stems.ta.kana, "Dạng た"))
    val negative = listOf("ない", "なかった", "ないで", "なければ", "なくて").map { nai.form(it, "Dạng $it") }
    val listed = listOf(stems.ta.form("り", "Dạng たり"), stems.ta.form("ら", "Dạng たら"))
    val purpose = stems.masu.form("に", STEM_NI)
    return polite + wish + linked + listed + negative + purpose + Form(written, kana, "Dạng từ điển")
}

private fun godan(written: String, kana: String): Stems {
    val row = GODAN_ROWS.getValue(written.last())
    val stem = Stem(written.dropLast(1), kana.dropLast(1))
    // 行く is the one く verb that doubles the consonant.
    val iku = written.endsWith("行く") || written == "いく" || written.endsWith("ていく")
    val te = if (iku && kana.endsWith("いく")) "って" else row.te
    return Stems(stem + row.i, stem + row.a, stem + te, stem + te.dropLast(1) + if (te.endsWith("て")) "た" else "だ")
}

private fun irregular(written: String, kana: String): Stems {
    if (kana.endsWith("する")) {
        val stem = Stem(written.dropLast(2), kana.dropLast(2)) + "し"
        return Stems(stem, stem, stem + "て", stem + "た")
    }
    // 来る keeps its kanji while its reading changes.
    fun stem(read: String) = Stem(if (written == "来る") "来" else read, read)
    return Stems(stem("き"), stem("こ"), stem("き") + "て", stem("き") + "た")
}

private fun iForms(written: String, kana: String): List<Form> {
    // いい, and words ending in it, conjugate from よい. かわいい does not.
    val good = kana.endsWith("いい") && (written == "いい" || written == "良い" || GOOD.any { written.endsWith(it) })
    val stem = when {
        !good -> Stem(written.dropLast(1), kana.dropLast(1))
        written.endsWith("良い") -> Stem(written.dropLast(1), kana.dropLast(2) + "よ")
        else -> Stem(written.dropLast(2) + "よ", kana.dropLast(2) + "よ")
    }
    val endings = listOf("く", "くて", "くない", "くなかった", "かった", "かったり", "かったら")
    return endings.map { stem.form(it, "Dạng $it") }
}

private class Row(val a: String, val i: String, val te: String)

private val GODAN_ROWS = mapOf(
    'う' to Row("わ", "い", "って"),
    'つ' to Row("た", "ち", "って"),
    'る' to Row("ら", "り", "って"),
    'む' to Row("ま", "み", "んで"),
    'ぶ' to Row("ば", "び", "んで"),
    'ぬ' to Row("な", "に", "んで"),
    'く' to Row("か", "き", "いて"),
    'ぐ' to Row("が", "ぎ", "いで"),
    'す' to Row("さ", "し", "して"),
)

private const val I_E_ROWS = "いきぎしじちぢにひびぴみりえけげせぜてでねへべぺめれ"

private val GOOD = listOf("かっこいい", "かっこ良い", "格好いい", "気持ちいい", "きもちいい", "頭がいい")
