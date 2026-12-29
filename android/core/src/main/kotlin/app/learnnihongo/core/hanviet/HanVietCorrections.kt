package app.learnnihongo.core.hanviet

/**
 * KANJIDIC2 lists the Vietnamese readings of a code point, so for some Japanese forms the first one belongs
 * to another character or is not the usual one (税 "thoát", 仮 "phản"). Nothing is added here: a reading is
 * only moved to the front, or all of a kanji's readings are left out. Lesson kanji do not come through
 * here; their readings are checked by hand in kanji.json.
 */
object HanVietCorrections {
    /** The usual reading is in the data, further down the list. */
    val preferred: Map<String, String> = mapOf(
        "会" to "hội",
        "医" to "y",
        "盗" to "đạo",
        "税" to "thuế",
        "穂" to "tuệ",
        "縄" to "thằng",
        "脱" to "thoát",
        "説" to "thuyết",
        "読" to "độc",
        "豊" to "phong",
        "錬" to "luyện",
    )

    /** No reading in the data is the usual one. */
    val unusable: Set<String> =
        "仮伝姫着戦掲払浜鶏堤択晩弐摂拝巣条縦芸県込匂糸".map { it.toString() }.toSet()

    fun apply(char: String, readings: List<String>): List<String> {
        if (char in unusable) return emptyList()
        val first = preferred[char] ?: return readings
        return if (first in readings) listOf(first) + (readings - first) else readings
    }
}
