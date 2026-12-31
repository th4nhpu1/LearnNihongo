package app.learnnihongo.core.srs

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Vocab
import java.text.Normalizer
import kotlin.math.abs
import kotlin.random.Random

const val WORD_CHOICES = 4

private val NOTE = Regex("""\([^()]*\)""")
private val SPACES = Regex("""\s+""")

/** "bố (của mình), ba" is bố and ba: a note in brackets does not make another meaning. */
internal fun meanings(vi: String): Set<String> {
    fun parts(text: String) = text.split(',', ';')
        .map { it.trim().replace(SPACES, " ") }
        .filter { it.isNotEmpty() }
        .toSet()
    val text = Normalizer.normalize(vi, Normalizer.Form.NFC).lowercase()
    return parts(text.replace(NOTE, " ")).ifEmpty { parts(text) }
}

/**
 * [asked] and up to three other words, in the order to show them. None of them shares a meaning, a writing
 * or a reading with another, so exactly one is right in both directions. Words of the same class come
 * first, and among those the ones from the nearest lesson. The same [seed] gives the same list. The list
 * is shorter when the content has too few words.
 */
fun wordChoices(content: Content, asked: Vocab, seed: Long): List<Vocab> {
    val random = Random(seed)
    val lessons = HashMap<String, Int>()
    content.lessons.forEach { lesson -> lesson.vocab.forEach { lessons.putIfAbsent(it, lesson.number) } }
    val home = lessons[asked.id]
    // Words of the mock exams belong to no lesson; they go best with one another.
    fun distance(word: Vocab): Int {
        val lesson = lessons[word.id]
        return if (home == null || lesson == null) (if (home == lesson) 0 else Int.MAX_VALUE) else abs(home - lesson)
    }
    val taken = mutableListOf(asked to meanings(asked.vi))
    val candidates = content.vocab.shuffled(random)
        .sortedWith(compareBy({ it.wordClass != asked.wordClass }, ::distance))
    for (word in candidates) {
        if (taken.size == WORD_CHOICES) break
        val own = meanings(word.vi)
        if (own.isEmpty()) continue
        if (taken.none { (other, theirs) -> other.ja == word.ja || other.kana == word.kana || theirs.any { it in own } }) {
            taken += word to own
        }
    }
    return taken.map { it.first }.shuffled(random)
}
