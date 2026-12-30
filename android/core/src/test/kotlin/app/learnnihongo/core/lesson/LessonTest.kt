package app.learnnihongo.core.lesson

import app.learnnihongo.core.lesson.LessonPart.EXERCISES
import app.learnnihongo.core.lesson.LessonPart.GRAMMAR
import app.learnnihongo.core.lesson.LessonPart.KANJI
import app.learnnihongo.core.lesson.LessonPart.LISTENING
import app.learnnihongo.core.lesson.LessonPart.READING
import app.learnnihongo.core.lesson.LessonPart.SPEAKING
import app.learnnihongo.core.lesson.LessonPart.VOCABULARY
import app.learnnihongo.core.lesson.LessonPart.WRITING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonTest {
    private val shape = LessonShape.of(hasKanji = true)
    private val questions = listOf(ExerciseQuestion("e1", "g1"), ExerciseQuestion("e2", "g1"), ExerciseQuestion("e3", "g2"))
    private val pass = Score(7, 10)

    private fun allBut(skip: Set<LessonPart>, shape: LessonShape = this.shape): LessonProgress {
        var p = LessonProgress()
        for (part in shape.parts - skip) p = when (part) {
            VOCABULARY, KANJI -> p.markLearned(part, shape)
            GRAMMAR -> p.markGrammarUnderstood(shape)
            EXERCISES, READING, LISTENING -> p.recordScore(part, pass, shape)
            SPEAKING -> p.recordSpeaking(setOf("p1"), setOf("p1"), shape)
            WRITING -> p.recordWriting(setOf("学"), setOf("学"), shape)
        }
        return p
    }

    @Test fun `uc08 step7 70 percent passes`() {
        assertTrue(Score(7, 10).passed)
        assertFalse(Score(6, 10).passed)
        assertFalse(Score(2, 3).passed)
        assertEquals(66, Score(2, 3).percent)
    }

    @Test fun `uc08 step6 wrong questions are asked once more and the score uses first answers`() {
        var s = ExerciseSession(questions).answer(false).answer(true).answer(false)
        assertEquals("e1", s.current!!.id)
        assertTrue(s.isRetry)
        assertNull(s.score)
        s = s.answer(false)
        assertEquals("e3", s.current!!.id)
        s = s.answer(true)
        assertTrue(s.isFinished)
        assertEquals(Score(1, 3), s.score)
        assertEquals(listOf("g1", "g2"), s.grammarToRevisit)
        assertEquals(s, s.answer(true))
    }

    @Test fun `uc08 5a a saved set resumes at the same question and can restart`() {
        val s = ExerciseSession(questions).answer(false)
        val restored = ExerciseSession(s.questions, s.firstAnswers, s.retried)
        assertEquals("e2", restored.current!!.id)
        assertFalse(restored.isRetry)
        assertEquals("e1", ExerciseSession(restored.questions).current!!.id)
    }

    @Test fun `uc08 3a every listed order is accepted and identical tiles swap`() {
        val tiles = listOf("私", "の", "本", "の")
        val answers = listOf(listOf(0, 1, 2), listOf(2, 1, 0))
        assertTrue(AnswerCheck.order(tiles, listOf(0, 1, 2), answers))
        assertTrue(AnswerCheck.order(tiles, listOf(2, 3, 0), answers))
        assertFalse(AnswerCheck.order(tiles, listOf(1, 0, 2), answers))
        assertFalse(AnswerCheck.order(tiles, listOf(0, 1), answers))
        assertTrue(AnswerCheck.particle("は", listOf("は", "も")))
        assertFalse(AnswerCheck.choice(0, listOf(1)))
    }

    @Test fun `uc16 step4 check needs every question answered`() {
        var a = ComprehensionAttempt(listOf(ComprehensionQuestion("q1", 0), ComprehensionQuestion("q2", 1)))
        a = a.choose("q1", 0)
        assertFalse(a.canCheck)
        assertEquals(a, a.check())
        assertNull(a.score)
        a = a.choose("q2", 0).check()
        assertEquals(Score(1, 2), a.score)
        assertTrue(a.isCorrect("q1"))
        assertFalse(a.isCorrect("q2"))
        assertEquals(a, a.choose("q2", 1))
    }

    @Test fun `uc16 2c translation asked early is noted and tapped words listed once`() {
        var a = ComprehensionAttempt(listOf(ComprehensionQuestion("q1", 0)))
        assertFalse(a.translationVisible)
        a = a.tapWord("v-a").tapWord("v-a").showTranslation().choose("q1", 0).check()
        assertTrue(a.sawTranslationEarly)
        assertEquals(Score(1, 1), a.score)
        assertEquals(listOf("v-a"), a.tappedWords)
    }

    @Test fun `uc17 rule the transcript is hidden until check`() {
        val a = ComprehensionAttempt(listOf(ComprehensionQuestion("q1", 0))).choose("q1", 1)
        assertFalse(a.transcriptVisible)
        assertTrue(a.check().transcriptVisible)
    }

    @Test fun `uc03 step8 the lesson completes when every counted part is done`() {
        for (part in shape.parts) assertFalse("without $part", allBut(setOf(part)).completed)
        assertTrue(allBut(emptySet()).completed)
    }

    @Test fun `uc03 2a a lesson without kanji has no Kanji or Viet`() {
        val kana = LessonShape.of(hasKanji = false)
        assertFalse(KANJI in kana.parts || WRITING in kana.parts)
        assertTrue(allBut(emptySet(), kana).completed)
    }

    @Test fun `uc03 8a 8b unavailable Nghe or Noi does not block`() {
        val excused = shape.copy(unavailable = setOf(LISTENING, SPEAKING))
        assertTrue(allBut(setOf(LISTENING, SPEAKING), excused).completed)
        val notExcusable = shape.copy(unavailable = setOf(READING))
        assertFalse(allBut(setOf(READING), notExcusable).completed)
        assertTrue(allBut(setOf(LISTENING)).settle(shape.copy(unavailable = setOf(LISTENING))).completed)
    }

    @Test fun `uc03 8c a part available later can be done and the lesson stays completed`() {
        val done = allBut(setOf(LISTENING), shape.copy(unavailable = setOf(LISTENING)))
        val after = done.recordScore(LISTENING, Score(0, 2), shape)
        assertTrue(after.completed)
        assertTrue(after.settle(shape).completed)
        assertFalse(after.part(LISTENING).done)
    }

    @Test fun `uc08 rule a retry never removes a completion and keeps last and best`() {
        val p = LessonProgress()
            .recordScore(EXERCISES, Score(9, 10), shape)
            .recordScore(EXERCISES, Score(1, 10), shape)
        assertEquals(PartProgress(true, Score(1, 10), Score(9, 10)), p.part(EXERCISES))
        assertFalse(LessonProgress().recordScore(READING, Score(1, 2), shape).part(READING).done)
    }

    @Test fun `uc03 rule Noi needs each phrase once and Viet each kanji once`() {
        val phrases = setOf("p1", "p2")
        val some = LessonProgress().recordSpeaking(setOf("p1"), phrases, shape)
        assertFalse(some.part(SPEAKING).done)
        assertTrue(some.recordSpeaking(phrases, phrases, shape).part(SPEAKING).done)
        assertFalse(LessonProgress().recordWriting(setOf("大"), setOf("大", "人"), shape).part(WRITING).done)
        assertTrue(LessonProgress().recordWriting(setOf("大", "人"), setOf("大", "人"), shape).part(WRITING).done)
        assertEquals(LessonProgress(), LessonProgress().recordSpeaking(emptySet(), phrases, shape))
    }

    @Test fun `uc02 step2 lesson state is not started, in progress or completed`() {
        assertEquals(LessonState.NOT_STARTED, LessonProgress().state)
        assertEquals(LessonState.IN_PROGRESS, LessonProgress().markLearned(VOCABULARY, shape).state)
        assertEquals(LessonState.COMPLETED, allBut(emptySet()).state)
    }

    @Test fun `uc03 step7 the next part is the first not done in S04 order`() {
        assertEquals(VOCABULARY, LessonProgress().nextPart(shape))
        assertEquals(GRAMMAR, LessonProgress().markLearned(VOCABULARY, shape).nextPart(shape))
        val excused = shape.copy(unavailable = setOf(LISTENING))
        assertEquals(SPEAKING, allBut(setOf(SPEAKING, LISTENING), excused).nextPart(excused))
        assertNull(allBut(emptySet()).nextPart(shape))
    }
}
