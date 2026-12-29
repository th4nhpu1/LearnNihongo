package app.learnnihongo.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentLoaderTest {
    @Test
    fun `loads every file and the three exercise types`() {
        val content = Fixtures.load()
        val lesson = content.lessons.single()
        assertEquals(listOf("学生", "です"), lesson.grammar.single().examples.single().ja.map { it.t })
        assertTrue(lesson.exercises[0] is ParticleExercise)
        assertEquals(listOf(listOf(1, 0)), (lesson.exercises[1] as OrderExercise).answers)
        assertEquals(listOf(1), (lesson.exercises[2] as ChoiceExercise).answers)
        assertEquals("học", content.vocabById.getValue("v-gakusei").kanji.first().hv)
        assertEquals(2, content.strokes.getValue("学").size)
    }

    @Test
    fun `a missing file is named in the error`() {
        val error = assertThrows(ContentException::class.java) { Fixtures.load(Fixtures.files - "kanji.json") }
        assertEquals("kanji.json", error.file)
    }

    @Test
    fun `broken JSON and unknown keys are errors`() {
        listOf("[{", """[{ "id": "v", "ja": "a", "kana": "a", "vi": "a", "meaning": "a" }]""").forEach { bad ->
            val error = assertThrows(ContentException::class.java) {
                Fixtures.load(Fixtures.files + ("vocab.json" to bad))
            }
            assertEquals("vocab.json", error.file)
        }
    }

    @Test
    fun `ruby words carry reading and per-kanji Han Viet`() {
        val content = Fixtures.load()
        val word = rubyWord(Token("学生", vocab = "v-gakusei"), content)
        assertEquals("がくせい", word.reading)
        assertEquals(listOf("học", "sinh"), word.chars.map { it.hv })
        val plain = rubyWord(Token("です"), content)
        assertEquals(null, plain.reading)
        assertEquals(false, plain.hasHanViet)
    }
}
