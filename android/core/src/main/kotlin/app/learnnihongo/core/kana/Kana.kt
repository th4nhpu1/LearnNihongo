package app.learnnihongo.core.kana

enum class KanaScript { HIRAGANA, KATAKANA }

enum class KanaGroup { BASIC, VOICED, COMBINED }

/** One kana or small-kana combination with its Hepburn rōmaji. */
data class Kana(val hiragana: String, val romaji: String, val group: KanaGroup) {
    /** The katakana block sits 0x60 above the hiragana one. */
    val katakana: String = hiragana.map { it + 0x60 }.joinToString("")

    fun text(script: KanaScript): String = if (script == KanaScript.HIRAGANA) hiragana else katakana
}

private fun row(group: KanaGroup, pairs: String) = pairs.split(' ').map {
    val (kana, romaji) = it.split(':')
    Kana(kana, romaji, group)
}

private fun combined(base: Char, stem: String) =
    listOf("ゃ" to "a", "ゅ" to "u", "ょ" to "o").map { (small, vowel) -> Kana("$base$small", stem + vowel, KanaGroup.COMBINED) }

val AllKana: List<Kana> =
    row(KanaGroup.BASIC, "あ:a い:i う:u え:e お:o か:ka き:ki く:ku け:ke こ:ko さ:sa し:shi す:su せ:se そ:so") +
        row(KanaGroup.BASIC, "た:ta ち:chi つ:tsu て:te と:to な:na に:ni ぬ:nu ね:ne の:no は:ha ひ:hi ふ:fu へ:he ほ:ho") +
        row(KanaGroup.BASIC, "ま:ma み:mi む:mu め:me も:mo や:ya ゆ:yu よ:yo ら:ra り:ri る:ru れ:re ろ:ro わ:wa を:wo ん:n") +
        row(KanaGroup.VOICED, "が:ga ぎ:gi ぐ:gu げ:ge ご:go ざ:za じ:ji ず:zu ぜ:ze ぞ:zo だ:da ぢ:ji づ:zu で:de ど:do") +
        row(KanaGroup.VOICED, "ば:ba び:bi ぶ:bu べ:be ぼ:bo ぱ:pa ぴ:pi ぷ:pu ぺ:pe ぽ:po") +
        combined('き', "ky") + combined('し', "sh") + combined('ち', "ch") + combined('に', "ny") +
        combined('ひ', "hy") + combined('み', "my") + combined('り', "ry") + combined('ぎ', "gy") +
        combined('じ', "j") + combined('び', "by") + combined('ぴ', "py")
