package app.learnnihongo.core.kana

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaTest {
    @Test
    fun `the groups have the usual kana`() {
        assertEquals(46, KanaQuiz.pool(setOf(KanaGroup.BASIC)).size)
        assertEquals(25, KanaQuiz.pool(setOf(KanaGroup.VOICED)).size)
        assertEquals(33, KanaQuiz.pool(setOf(KanaGroup.COMBINED)).size)
        assertEquals(AllKana.size, AllKana.map { it.hiragana }.toSet().size)
        assertEquals("キャ", AllKana.first { it.romaji == "kya" }.katakana)
        assertEquals("ヲ", AllKana.first { it.romaji == "wo" }.katakana)
        assertEquals("ヅ", AllKana.first { it.hiragana == "づ" }.katakana)
    }

    @Test
    fun `no question offers two options with one sound`() {
        repeat(200) { seed ->
            KanaQuiz.build(KanaGroup.entries.toSet(), KanaDirection.BOTH, seed.toLong()).forEach { q ->
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.map { it.romaji }.toSet().size)
                assertEquals(q.kana, q.options[q.answer])
            }
        }
        // The kana that sound alike, asked both ways.
        val alike = AllKana.filter { it.hiragana in listOf("じ", "ぢ", "ず", "づ") }
        repeat(100) { seed ->
            KanaQuiz.of(alike, KanaDirection.TO_KANA, seed.toLong()).forEach { q ->
                assertEquals(4, q.options.map { it.romaji }.toSet().size)
            }
        }
    }

    @Test
    fun `a quiz asks each kana once and can be rebuilt`() {
        val quiz = KanaQuiz.build(setOf(KanaGroup.BASIC), KanaDirection.TO_ROMAJI, 7)
        assertEquals(KanaQuiz.LENGTH, quiz.map { it.kana }.toSet().size)
        assertEquals(quiz, KanaQuiz.build(setOf(KanaGroup.BASIC), KanaDirection.TO_ROMAJI, 7))
        assertTrue(quiz.all { it.toRomaji })
        assertEquals(3, KanaQuiz.of(quiz.take(3).map { it.kana }, KanaDirection.TO_KANA, 1).size)
    }
}
