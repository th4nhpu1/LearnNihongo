package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentValidator
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.spokenText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The lesson files of the repository and what is bundled from them. */
class LessonFilesTest {
    private val bundled = Repo.bundled()

    private fun compile(number: Int, content: Content = bundled) =
        Repo.compiler.compile(Repo.source(number), content)

    @Test
    fun `lessons 2 and 3 compile cleanly`() {
        listOf(2, 3).forEach { number -> assertEquals("lesson $number", emptyList<Issue>(), compile(number).issues) }
    }

    @Test
    fun `the bundled lessons 2 and 3 are what their files compile to`() {
        listOf(2, 3).forEach { number ->
            val result = compile(number)
            assertEquals("run: gradlew :core:lesson --args=\"bundle lessons/bai-0$number.txt\"",
                bundled.lessons[number - 1], result.lesson)
            assertEquals(result.vocab, result.vocab.map { bundled.vocabById.getValue(it.id) })
            result.kanji.forEach { k ->
                val shipped = bundled.kanjiById.getValue(k.id)
                assertEquals(k, shipped.copy(words = shipped.words.filter { it in k.words }))
                assertEquals(result.strokes.getValue(k.char), bundled.strokes.getValue(k.char))
            }
        }
    }

    @Test
    fun `each has the size of lesson 1`() {
        bundled.lessons.drop(1).forEach {
            assertTrue(it.vocab.size in 14..20)
            assertTrue(it.kanji.size in 5..8)
            assertTrue(it.grammar.size in 4..5)
            assertEquals(12, it.exercises.size)
            assertTrue(it.reading.sentences.size in 5..8)
            assertTrue(it.listening.lines.size in 6..8)
            assertEquals(3, it.reading.questions.size)
            assertEquals(3, it.listening.questions.size)
            assertEquals(5, it.speaking.size)
        }
    }

    @Test
    fun `no wrong option spells a right answer`() {
        bundled.lessons.flatMap { it.exercises }.forEach { e ->
            when (e) {
                is ParticleExercise -> assertEquals(e.id, e.options.distinct(), e.options)
                is ChoiceExercise -> assertEquals(e.id, e.options.size, e.options.map { it.spokenText() }.distinct().size)
                is OrderExercise -> e.answers.forEach { assertEquals(e.id, e.tiles.indices.toList(), it.sorted()) }
            }
        }
    }

    @Test
    fun `compiling twice gives the same result`() {
        assertEquals(compile(3), compile(3))
    }

    @Test
    fun `the whole bundled content is valid`() {
        assertEquals(emptyList<String>(), ContentValidator.validate(bundled))
    }

    @Test
    fun `the prompt lists what was taught and stays within one paste`() {
        val prompt = LessonPrompt.build(bundled, 4)
        listOf("Bài 4:", "ここ", "いくら", "N をください", "駅", "田中").forEach { assertTrue(it, it in prompt) }
        assertTrue(prompt.length < 20_000)
    }
}
