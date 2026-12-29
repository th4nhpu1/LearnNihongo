package app.learnnihongo.core.speech

import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTokensTest {
    private val word = Vocab("v-t", "ともだち", "ともだち", "bạn", spellings = listOf("友達", "友だち"))
    private val vocab = mapOf(word.id to word)

    @Test
    fun takesReadingAndSpellingsFromTheVocabulary() {
        val tokens = speechTokens(listOf(Token("ともだち", vocab = "v-t"), Token("。")), vocab)

        assertEquals(SpeechToken("ともだち", "ともだち", listOf("友達", "友だち")), tokens[0])
        assertEquals(SpeechToken("。"), tokens[1])
    }

    @Test
    fun tokenKanaAndSpellingsComeFirstAndAreNotRepeated() {
        val token = Token("ともだち", vocab = "v-t", kana = "とも", spellings = listOf("友達", "朋"))

        assertEquals(
            listOf(SpeechToken("ともだち", "とも", listOf("友達", "朋", "友だち"))),
            speechTokens(listOf(token), vocab),
        )
    }

    @Test
    fun anotherFormDoesNotBorrowTheDictionaryReading() {
        assertEquals(SpeechToken("友"), speechTokens(listOf(Token("友", vocab = "v-t")), vocab).single())
        assertEquals(SpeechToken("x"), speechTokens(listOf(Token("x", vocab = "v-missing")), vocab).single())
    }

    @Test
    fun lessonPhrasesMatchWhatARecogniserMayWrite() {
        val content = ContentLoader { name ->
            File("../app/src/main/assets/content/$name").takeIf { it.exists() }?.readText()
        }.load()
        val phrases = content.lessons.first().speaking.associateBy { it.id }
        fun heard(id: String, text: String) {
            val match = SpeechComparison.compare(speechTokens(phrases.getValue(id).ja, content.vocabById), listOf(text))!!
            assertTrue("$id $text: ${match.unrecognized}", match.allMatched)
        }

        heard("p1", "初めまして")
        heard("p1", "始めまして")
        heard("p2", "はじめまして私は学生です")
        heard("p2", "初めましてわたしはがくせいです")
        heard("p5", "初めまして凛ですベトナム人の大学生ですどうぞ宜しく")
        heard("p5", "はじめまして鈴ですベトナム人の大学生ですどうぞよろしく")
    }
}
