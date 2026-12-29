package app.learnnihongo.core.kana

import kotlin.random.Random

enum class KanaDirection { TO_ROMAJI, TO_KANA, BOTH }

/**
 * One question. [toRomaji] shows the kana and offers rōmaji; otherwise the reverse. No two [options]
 * share a rōmaji, so kana that sound alike (じ and ぢ, ず and づ) are never offered together.
 */
data class KanaQuestion(val kana: Kana, val toRomaji: Boolean, val options: List<Kana>) {
    val answer: Int get() = options.indexOf(kana)

    fun prompt(script: KanaScript): String = if (toRomaji) kana.text(script) else kana.romaji

    fun label(option: Int, script: KanaScript): String =
        if (toRomaji) options[option].romaji else options[option].text(script)
}

object KanaQuiz {
    const val LENGTH = 20
    private const val OPTIONS = 4

    fun pool(groups: Set<KanaGroup>): List<Kana> = AllKana.filter { it.group in groups }

    /** The same [seed] gives the same quiz. */
    fun build(groups: Set<KanaGroup>, direction: KanaDirection, seed: Long, length: Int = LENGTH): List<KanaQuestion> {
        val random = Random(seed)
        return questions(pool(groups).shuffled(random).take(length), direction, random)
    }

    /** A quiz of exactly [kana], as when the missed ones are asked again. */
    fun of(kana: List<Kana>, direction: KanaDirection, seed: Long): List<KanaQuestion> {
        val random = Random(seed)
        return questions(kana.shuffled(random), direction, random)
    }

    private fun questions(kana: List<Kana>, direction: KanaDirection, random: Random) = kana.map { asked ->
        val toRomaji = when (direction) {
            KanaDirection.TO_ROMAJI -> true
            KanaDirection.TO_KANA -> false
            KanaDirection.BOTH -> random.nextBoolean()
        }
        // Wrong answers come from the same group, which always has enough different sounds.
        val wrong = AllKana.filter { it.group == asked.group && it.romaji != asked.romaji }
            .shuffled(random)
            .distinctBy { it.romaji }
            .take(OPTIONS - 1)
        KanaQuestion(asked, toRomaji, (wrong + asked).shuffled(random))
    }
}
