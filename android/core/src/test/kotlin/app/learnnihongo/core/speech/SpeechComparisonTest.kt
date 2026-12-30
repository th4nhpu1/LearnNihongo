package app.learnnihongo.core.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechComparisonTest {
    private val phrase = listOf(
        SpeechToken("私", "わたし"),
        SpeechToken("は"),
        SpeechToken("学生", "がくせい"),
        SpeechToken("です"),
        SpeechToken("。"),
    )

    private fun matched(heard: String, target: List<SpeechToken> = phrase): List<Boolean> =
        SpeechComparison.compare(target, listOf(heard))!!.words.map { it.matched }

    private val all = listOf(true, true, true, true)

    @Test fun `uc06 step5 marks each word and keeps the heard text`() {
        val match = SpeechComparison.compare(phrase, listOf("私は先生です"))!!
        assertEquals(listOf(true, true, false, true), match.words.map { it.matched })
        assertEquals(listOf("学生"), match.unrecognized.map { it.text })
        assertEquals("私は先生です", match.heard)
        assertFalse(match.allMatched)
    }

    @Test fun `uc06 rule kanji or kana both count`() {
        assertEquals(all, matched("私は学生です"))
        assertEquals(all, matched("わたしはがくせいです"))
        assertEquals(all, matched("わたしは学生です"))
    }

    @Test fun `uc06 rule katakana equals hiragana and width, spaces and punctuation are ignored`() {
        assertEquals(all, matched("ワタシ は、ガクセイ　デス！"))
        assertEquals(all, matched("ﾜﾀｼﾊｶﾞｸｾｲﾃﾞｽ."))
        val latin = listOf(SpeechToken("ＩＴ"), SpeechToken("です"))
        assertEquals(listOf(true, true), matched("itです", latin))
    }

    @Test fun `uc06 rule long vowel spellings are equal but length still counts`() {
        val teacher = listOf(SpeechToken("先生", "せんせい"), SpeechToken("どうぞ"))
        assertEquals(listOf(true, true), matched("せんせえどおぞ", teacher))
        assertEquals(listOf(true, true), matched("センセードーゾ", teacher))
        assertEquals(listOf(false), matched("おばさん", listOf(SpeechToken("おばあさん"))))
    }

    @Test fun `uc06 rule a particle written as it sounds matches`() {
        assertEquals(all, matched("わたしわがくせいです"))
    }

    @Test fun `uc06 rule other kanji and digits match only with a known spelling`() {
        val plain = listOf(SpeechToken("はじめまして"), SpeechToken("一", "いち"))
        assertEquals(listOf(false, false), matched("初めまして1", plain))
        val known = listOf(
            SpeechToken("はじめまして", spellings = listOf("初めまして")),
            SpeechToken("一", "いち", listOf("1")),
        )
        assertEquals(listOf(true, true), matched("初めまして１", known))
    }

    @Test fun `uc06 step4 the best alternative is used`() {
        val match = SpeechComparison.compare(phrase, listOf("綿菓子", "私は学生です", "私は"))!!
        assertTrue(match.allMatched)
        assertEquals("私は学生です", match.heard)
    }

    @Test fun `uc06 4a nothing heard is not scored`() {
        assertNull(SpeechComparison.compare(phrase, emptyList()))
        assertNull(SpeechComparison.compare(phrase, listOf("", "。 ")))
    }

    @Test fun `uc06 step5 extra words do not hurt and word order is kept`() {
        assertEquals(all, matched("えっと私は大学生じゃなくて学生ですよ"))
        assertTrue(matched("です学生は私").count { it } < 4)
    }

    @Test fun `uc06 6a three mismatches suggest recording`() {
        val miss = SpeechComparison.compare(phrase, listOf("です"))
        var practice = PhrasePractice().recognized(null)
        assertFalse(practice.attempted)
        practice = practice.recognized(miss).recognized(miss)
        assertFalse(practice.suggestRecordAndCompare)
        practice = practice.recognized(miss)
        assertTrue(practice.suggestRecordAndCompare)
        assertTrue(practice.hasUnrecognized)
        assertFalse(practice.recognized(SpeechComparison.compare(phrase, listOf("私は学生です"))).hasUnrecognized)
    }

    @Test fun `uc07 step4 marking a recording counts as attempted`() {
        assertTrue(PhrasePractice().selfAssessed().attempted)
    }
}
