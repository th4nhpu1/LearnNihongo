package app.learnnihongo.core.lessonpack

import java.security.MessageDigest
import java.text.Normalizer

internal fun nfc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

/** Lower case without Vietnamese marks, so keywords may be typed with or without them. */
internal fun fold(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd')
        .replace(Regex("\\s+"), " ")
        .trim()

/** Katakana to hiragana, so that readings compare. */
internal fun hiragana(text: String): String =
    text.map { if (it in 'ァ'..'ヶ') it - 0x60 else it }.joinToString("")

internal fun isKana(c: Char): Boolean = c in '\u3041'..'\u30FF'

internal fun shortHash(vararg parts: String): String =
    MessageDigest.getInstance("SHA-1")
        .digest(parts.joinToString("\u0001").toByteArray(Charsets.UTF_8))
        .take(4)
        .joinToString("") { "%02x".format(it) }

/** The same key always gives the same order, on every machine. */
internal fun <T> List<T>.shuffledBy(key: String): List<T> {
    val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(Charsets.UTF_8))
    val random = java.util.Random(digest.take(8).fold(0L) { seed, b -> seed * 256 + (b.toInt() and 0xff) })
    val out = toMutableList()
    for (i in out.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        out[i] = out[j].also { out[j] = out[i] }
    }
    return out
}
