package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.Question
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.spokenText
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * lessons/bai-01.txt compiles to the hand-written lesson 1. The differences, all of which this test
 * takes out before comparing:
 * 1. Ids of words, grammar points, exercises, sentences, lines, questions and phrases are generated.
 * 2. Options of exercises and questions, and tiles, are shuffled by the compiler.
 * 3. Exercises are grouped under their grammar point, so the last one of the hand-written file
 *    (another "じゃありません" question) comes sixth.
 * 4. Recogniser spellings of the name リン are on every occurrence, not only in the last phrase.
 */
class RoundTripTest {
    private val result = Repo.compiler.compile(Repo.source(1), emptyContent())
    private val built = checkNotNull(result.lesson) { result.issues.joinToString("\n") }
    private val bundled = Repo.bundled()
    private val original = bundled.lessons.first()

    /** Generated word id to the hand-written one, matched by writing and reading. */
    private val wordIds = result.vocab.associate { word ->
        word.id to bundled.vocab.first { it.ja == word.ja && it.kana == word.kana }.id
    }

    private fun List<Token>.plain() = map { it.copy(vocab = it.vocab?.let { id -> wordIds.getValue(id) }, spellings = emptyList()) }
    private fun List<Token>.bare() = map { it.copy(spellings = emptyList()) }

    @Test
    fun `it compiles without errors or warnings`() {
        assertEquals(emptyList<Issue>(), result.issues)
    }

    @Test
    fun `the lesson header, words and kanji are the same`() {
        assertEquals(listOf(original.id, original.number, original.title), listOf(built.id, built.number, built.title))
        assertEquals(original.genki to original.minna, built.genki to built.minna)
        assertEquals(original.vocab, built.vocab.map { wordIds.getValue(it) })
        assertEquals(original.kanji, built.kanji)

        val words = result.vocab.map { it.copy(id = wordIds.getValue(it.id)) }
        assertEquals(bundled.vocab.filter { it.id in original.vocab }, words)

        val kanji = result.kanji.map { k -> k.copy(words = k.words.map { wordIds.getValue(it) }) }
        val handWritten = bundled.kanji.filter { it.id in original.kanji }
            .map { k -> k.copy(words = k.words.filter { it in original.vocab }) }
        assertEquals(handWritten, kanji)
        assertEquals(bundled.strokes.filterKeys { "k-$it" in original.kanji }, result.strokes)
    }

    @Test
    fun `grammar is the same`() {
        assertEquals(
            original.grammar.map { g -> g.copy(id = "", examples = g.examples.map { it.copy(ja = it.ja.bare()) }) },
            built.grammar.map { g -> g.copy(id = "", examples = g.examples.map { it.copy(ja = it.ja.plain()) }) },
        )
    }

    /** What an exercise asks and accepts, without ids and without the order of options and tiles. */
    private fun meaning(e: Exercise, lesson: Lesson, tokens: (List<Token>) -> List<Token>): List<Any> {
        val point = lesson.grammar.first { it.id == e.grammar }.title
        val asked = when (e) {
            is ParticleExercise -> listOf(tokens(e.ja), e.options.toSet(), e.answers)
            is OrderExercise -> listOf(
                tokens(e.tiles).map { it.toString() }.sorted(),
                e.answers.map { answer -> tokens(answer.map { e.tiles[it] }).spokenText() },
            )
            is ChoiceExercise -> listOf(
                e.options.map { tokens(it).toString() }.sorted(),
                e.answers.map { tokens(e.options[it]) },
            )
        }
        return listOf(point, e.vi, e.explanation, asked)
    }

    @Test
    fun `exercises ask the same and accept the same`() {
        val expected = original.exercises.map { meaning(it, original) { t -> t.bare() } }
        val actual = built.exercises.map { meaning(it, built) { t -> t.plain() } }
        assertEquals(expected.sortedBy { it.toString() }, actual.sortedBy { it.toString() })
    }

    private fun meaning(q: Question, ids: List<String>) =
        listOf(q.vi, q.options.toSet(), q.options[q.answer], ids.indexOf(q.evidence), q.explanation)

    @Test
    fun `reading, listening and speaking are the same`() {
        val reading = original.reading
        assertEquals(reading.title, built.reading.title)
        assertEquals(reading.sentences.map { it.ja.bare() to it.vi }, built.reading.sentences.map { it.ja.plain() to it.vi })
        assertEquals(
            reading.questions.map { q -> meaning(q, reading.sentences.map { it.id }) },
            built.reading.questions.map { q -> meaning(q, built.reading.sentences.map { it.id }) },
        )

        val listening = original.listening
        assertEquals(
            listOf(listening.title, listening.situation, listening.speakers),
            listOf(built.listening.title, built.listening.situation, built.listening.speakers),
        )
        assertEquals(
            listening.lines.map { Triple(it.speaker, it.ja.bare(), it.vi) },
            built.listening.lines.map { Triple(it.speaker, it.ja.plain(), it.vi) },
        )
        assertEquals(
            listening.questions.map { q -> meaning(q, listening.lines.map { it.id }) },
            built.listening.questions.map { q -> meaning(q, built.listening.lines.map { it.id }) },
        )

        assertEquals(original.speaking.map { it.ja.bare() to it.vi }, built.speaking.map { it.ja.plain() to it.vi })
    }
}
