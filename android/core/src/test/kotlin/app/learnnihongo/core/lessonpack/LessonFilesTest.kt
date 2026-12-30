package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentValidator
import app.learnnihongo.core.content.Kanji
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import app.learnnihongo.core.content.spokenText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The lesson files of the repository and what is bundled from them. */
class LessonFilesTest {
    private val bundled = Repo.bundled()

    private fun compile(number: Int, content: Content = bundled) =
        Repo.compiler.compile(Repo.source(number), content)

    /** Lesson 1 is written by hand; RoundTripTest compares it with its file. */
    private val compiled = bundled.lessons.map { it.number }.filter { it >= 2 }

    @Test
    fun `every bundled lesson from 2 on compiles cleanly`() {
        // 今日 and the like are read as a whole word, which the compiler mentions.
        compiled.forEach { number ->
            assertEquals("lesson $number", emptyList<Issue>(), compile(number).issues.filterNot { "đọc đặc biệt" in it.message })
        }
    }

    @Test
    fun `every bundled lesson from 2 on is what its file compiles to`() {
        assertEquals((2..bundled.lessons.size).toList(), compiled)
        compiled.forEach { number ->
            val result = compile(number)
            assertEquals("run: gradlew :core:lesson --args=\"bundle lessons/bai-%02d.txt\"".format(number),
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
    fun `each has the size of its part of the path`() {
        bundled.lessons.drop(1).forEach {
            val long = it.number >= 4
            assertTrue(it.vocab.size in 14..if (long) 30 else 20)
            assertTrue(it.kanji.size in if (long) 4..12 else 5..8)
            assertTrue(it.grammar.size in 4..5)
            assertTrue(it.exercises.size in 12..if (long) 14 else 12)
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

    /** The authoring request is pasted into an assistant in one piece. */
    private val promptCap = 40_000

    @Test
    fun `the prompt lists what was taught and stays within one paste`() {
        val next = bundled.lessons.maxOf { it.number } + 1
        val prompt = LessonPrompt.build(bundled, next)
        listOf("Bài $next:", "ここ", "いくら", "N をください", "駅", "田中").forEach { assertTrue(it, it in prompt) }
        bundled.vocab.forEach { assertTrue(it.ja, it.ja in prompt) }
        assertTrue(prompt.length < promptCap)
    }

    @Test
    fun `the prompt of the whole path still fits`() {
        val first = bundled.lessons.first()
        // Longer than the average N5 entry: four characters, a two-word meaning, a class on every third.
        val words = (0 until 700).map {
            Vocab("v-$it", "図書館$it", "としょかん$it", "thư viện lớn, nhà sách", wordClass = WordClass.GODAN.takeIf { _ -> it % 3 == 0 })
        }
        val kanji = (0 until 130).map { Kanji("k-$it", "${'一' + it}", listOf("nhất"), "một", strokes = 1) }
        val lessons = words.chunked(25).mapIndexed { i, some ->
            first.copy(
                id = "s$i", number = i + 1, title = "Đi mua sắm cuối tuần",
                vocab = some.map { it.id },
                kanji = kanji.drop(i * 5).take(5).map { it.id },
                grammar = List(5) { first.grammar.first().copy(title = "N1 は N2 より いちばん じょうずです") },
            )
        }
        val prompt = LessonPrompt.build(Content(lessons, words, kanji, emptyMap()), 29)
        words.forEach { assertTrue(it.ja, "${it.ja}(${it.kana}) " in prompt) }
        kanji.forEach { assertTrue(it.char, it.char in prompt) }
        lessons.forEach { assertTrue("Bài ${it.number}: 図書館" in prompt) }
        assertTrue("${prompt.length}", prompt.length < promptCap)
    }
}
