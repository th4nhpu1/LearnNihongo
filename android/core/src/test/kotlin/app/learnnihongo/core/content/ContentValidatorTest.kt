package app.learnnihongo.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentValidatorTest {
    private val good = Fixtures.load()

    private fun problemsWith(file: String, old: String, new: String): List<String> {
        val text = Fixtures.files.getValue(file)
        assertTrue("fixture does not contain $old", old in text)
        return ContentValidator.validate(Fixtures.load(Fixtures.files + (file to text.replaceFirst(old, new))))
    }

    private fun assertProblem(problems: List<String>, part: String) =
        assertTrue("no problem containing '$part' in $problems", problems.any { part in it })

    @Test
    fun `good content has no problems`() = assertEquals(emptyList<String>(), ContentValidator.validate(good))

    @Test
    fun `ids must resolve`() {
        assertProblem(problemsWith("lesson01.json", "[\"v-gakusei\"]", "[\"v-none\"]"), "unknown vocab v-none")
        assertProblem(problemsWith("lesson01.json", "[\"k-学\"]", "[\"k-none\"]"), "unknown kanji k-none")
        assertProblem(problemsWith("lesson01.json", "\"grammar\": \"g-wa-desu\"", "\"grammar\": \"g-x\""), "unknown grammar")
        assertProblem(problemsWith("kanji.json", "[\"v-gakusei\"]", "[\"v-x\"]"), "unknown word v-x")
    }

    @Test
    fun `answers must exist`() {
        assertProblem(problemsWith("lesson01.json", "\"answers\": [\"は\"]", "\"answers\": [\"も\"]"), "e01")
        assertProblem(problemsWith("lesson01.json", "[[1, 0]]", "[[1, 1]]"), "e02")
        assertProblem(problemsWith("lesson01.json", "\"answers\": [1]", "\"answers\": [2]"), "e03")
        assertProblem(problemsWith("lesson01.json", "\"answer\": 0", "\"answer\": 5"), "not an option")
    }

    @Test
    fun `kanji must be taught or glossed`() {
        val problems = problemsWith("lesson01.json", "\"kana\": \"なまえ\", ", "")
        assertProblem(problems, "kanji 名 is neither taught nor glossed")
    }

    @Test
    fun `lesson kanji need strokes with the stated count`() {
        assertProblem(problemsWith("strokes.json", ", \"M3,3L4,4\"", ""), "1 stroke paths, expected 2")
        assertProblem(problemsWith("strokes.json", "\"学\"", "\"生\""), "no strokes")
    }

    @Test
    fun `evidence ids must exist`() {
        assertProblem(problemsWith("lesson01.json", "\"evidence\": \"s1\"", "\"evidence\": \"s9\""), "unknown evidence s9")
    }
}
