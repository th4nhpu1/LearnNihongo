package app.learnnihongo.core.exam

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun bundled(name: String): Exam = ExamLoader.parse(File("../app/src/main/assets/exams/$name.json").readText())

private const val MINUTE = 60_000L

/** [ms] after the start, on the same boot with an unchanged clock. */
private fun at(ms: Long, boot: Int = 1, wall: Long = 1_000_000 + ms, elapsed: Long = 500_000 + ms) =
    ExamNow(wall, elapsed, boot)

class ExamTest {
    private val n5 = bundled("n5-1")

    private fun session(single: SectionKind? = null, timed: Boolean = true, voice: Boolean = true) =
        ExamSession.create(n5, single, timed, repeat = false, voice = voice)

    /** A finished attempt with the given numbers of right answers per section; the rest stay blank. */
    private fun attempt(vocab: Int, grammar: Int, listening: Int, exam: Exam = n5, voice: Boolean = true): ExamAttempt {
        var s = ExamSession.create(exam, null, true, repeat = false, voice = voice)
        for ((kind, right) in SectionKind.entries.zip(listOf(vocab, grammar, listening))) {
            if (s.phase == ExamPhase.FINISHED) break
            s = s.start(at(0))
            exam.questions(kind).take(right).forEach { s = s.answer(it.question.id, it.question.answer, at(1)) }
            s = s.submit(at(2))
        }
        return s.result(exam, 123)
    }

    @Test
    fun bundledExamsLoad() {
        for (name in listOf("n5-1", "n4-1")) {
            val exam = bundled(name)
            assertEquals(name, exam.id)
            assertEquals(SectionKind.entries, exam.sections.map { it.kind })
        }
        assertEquals(listOf(20, 40, 30), n5.sections.map { it.minutes })
        assertEquals(listOf(25, 55, 35), bundled("n4-1").sections.map { it.minutes })
        assertEquals(67, SectionKind.entries.sumOf { n5.questions(it).size })
        assertNull(n5.words.first().note)
        assertNull(n5.words.first().falseFriend)
    }

    @Test
    fun everyBundledExamLoads() {
        val files = File("../app/src/main/assets/exams").listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }
        val exams = files.map { ExamLoader.parse(it.readText()) }
        assertEquals(files.map { it.name.removeSuffix(".json") }, exams.map { it.id })
        for (exam in exams) {
            assertEquals(SectionKind.entries, exam.sections.map { it.kind })
            val total = SectionKind.entries.sumOf { exam.questions(it).size }
            assertEquals(exam.id, if (exam.level == ExamLevel.N5) 67 else 85, total)
        }
        assertEquals(6, exams.count { it.level == ExamLevel.N5 })
        assertEquals(6, exams.count { it.level == ExamLevel.N4 })
    }

    @Test(expected = IllegalArgumentException::class)
    fun brokenTextIsRefused() {
        ExamLoader.parse("{}")
    }

    @Test
    fun spokenOrderByType() {
        val items = n5.questions(SectionKind.LISTENING)
        val task = items.first { it.type == QuestionType.TASK }
        val script = task.question.script
        assertEquals(
            listOf(script[0].ja, task.question.ask) + script.drop(1).map { it.ja } + task.question.ask,
            task.spoken().map { it.second },
        )
        val utterance = items.first { it.type == QuestionType.UTTERANCE }
        assertEquals(
            listOf("1", utterance.question.options[0], "2", utterance.question.options[1], "3", utterance.question.options[2]),
            utterance.spoken().takeLast(6).map { it.second },
        )
        assertEquals(utterance.question.ask, utterance.spoken()[utterance.question.script.size].second)
        val response = items.first { it.type == QuestionType.RESPONSE }
        assertEquals(response.question.script.size + 6, response.spoken().size)
        assertTrue(n5.questions(SectionKind.VOCAB).first().spoken().isEmpty())
    }

    @Test
    fun sectionsRunInOrderAndCannotBeReopened() {
        var s = session()
        assertEquals(ExamPhase.BREAK, s.phase)
        assertEquals(s, s.answer("x", 0, at(0)))
        s = s.start(at(0))
        assertEquals(SectionKind.VOCAB, s.current.kind)
        s = s.answer("n5-1-s1-q01", 2, at(1)).answer("n5-1-s1-q01", 1, at(2)).toggleFlag("n5-1-s1-q02", at(3)).goTo(4, at(4))
        assertEquals(1, s.current.answers["n5-1-s1-q01"])
        assertEquals(setOf("n5-1-s1-q02"), s.current.flags)
        assertEquals(4, s.current.position)
        assertTrue(s.toggleFlag("n5-1-s1-q02", at(5)).current.flags.isEmpty())
        s = s.submit(at(5 * MINUTE))
        assertEquals(ExamPhase.BREAK, s.phase)
        assertEquals(SectionKind.GRAMMAR, s.current.kind)
        assertEquals(5 * MINUTE, s.sections[0].spentMillis)
        assertEquals(s, s.submit(at(6 * MINUTE)))
        // The break does not use time of either section.
        s = s.start(at(30 * MINUTE))
        assertEquals(40 * MINUTE, s.remainingMillis(at(30 * MINUTE)))
        s = s.submit(at(31 * MINUTE)).start(at(32 * MINUTE)).submit(at(33 * MINUTE))
        assertEquals(ExamPhase.FINISHED, s.phase)
        assertEquals(1, s.sections[0].answers["n5-1-s1-q01"])
    }

    @Test
    fun timeRunningOutClosesTheSectionAndIgnoresLateAnswers() {
        val running = session().start(at(0)).answer("n5-1-s1-q01", 0, at(1))
        val late = running.answer("n5-1-s1-q02", 0, at(20 * MINUTE))
        assertEquals(ExamPhase.BREAK, late.phase)
        assertTrue(late.sections[0].closed)
        assertTrue(late.sections[0].timeUp)
        assertEquals(20 * MINUTE, late.sections[0].spentMillis)
        assertEquals(setOf("n5-1-s1-q01"), late.sections[0].answers.keys)
        // Far later, still only that section: the next one has not started.
        assertEquals(ExamPhase.BREAK, running.tick(at(500 * MINUTE)).phase)
        assertEquals(SectionKind.GRAMMAR, running.tick(at(500 * MINUTE)).current.kind)
    }

    @Test
    fun clockRunsWhileAwayAndAChangedPhoneClockGivesNoTime() {
        val running = session().start(at(0))
        assertEquals(15 * MINUTE, running.remainingMillis(at(5 * MINUTE)))
        // Same boot: the time of day set back or forward does not matter.
        assertEquals(15 * MINUTE, running.remainingMillis(at(5 * MINUTE, wall = 0)))
        assertEquals(15 * MINUTE, running.remainingMillis(at(5 * MINUTE, wall = 99_000_000)))
        // Restarted: wall time.
        val rebooted = at(6 * MINUTE, boot = 2, elapsed = 1000)
        assertEquals(14 * MINUTE, running.remainingMillis(rebooted))
        // Restarted with the clock set back: never more time than before, and it runs on.
        val saved = running.tick(at(8 * MINUTE))
        val back = ExamNow(wall = 0, elapsed = MINUTE, boot = 2)
        val after = saved.tick(back)
        assertEquals(11 * MINUTE, after.remainingMillis(back))
        assertEquals(10 * MINUTE, after.remainingMillis(ExamNow(wall = 0, elapsed = 2 * MINUTE, boot = 2)))
    }

    @Test
    fun timerOffOnlyForOneSection() {
        assertTrue(session(timed = false).timed)
        var s = session(SectionKind.GRAMMAR, timed = false).start(at(0))
        assertNull(s.remainingMillis(at(0)))
        s = s.tick(at(500 * MINUTE))
        assertEquals(ExamPhase.RUNNING, s.phase)
        assertEquals(ExamPhase.FINISHED, s.submit(at(501 * MINUTE)).phase)
    }

    @Test
    fun aListeningItemPlaysOnceAndOnceMoreAfterAnInterruption() {
        var s = session(SectionKind.LISTENING).start(at(0))
        fun plays() = s.current.playsOf("q")
        s = s.playStarted("q", at(1))
        assertTrue(plays().playing)
        s = s.playFinished()
        assertFalse(plays().canPlay)
        s = s.playStarted("q", at(2))
        assertEquals(1, plays().count)

        s = s.playStarted("r", at(3)).playInterrupted()
        assertTrue(s.current.playsOf("r").canPlay)
        s = s.playStarted("r", at(4)).playInterrupted()
        assertFalse(s.current.playsOf("r").canPlay)

        s = s.playStarted("t", at(5)).playFailed()
        assertTrue(s.current.playsOf("t").canPlay)
        assertEquals(0, s.current.playsOf("t").count)

        val result = s.submit(at(6)).result(n5, 1)
        assertEquals(1, result.sections.single().replayed)
    }

    @Test
    fun withoutAVoiceListeningIsLeftOutAndThereIsNoEstimate() {
        val result = attempt(21, 22, 0, voice = false)
        assertTrue(result.incomplete)
        assertNull(result.estimate)
        assertTrue(result.sections[2].leftOut)
        assertEquals(n5.questions(SectionKind.VOCAB).size + n5.questions(SectionKind.GRAMMAR).size, result.review(n5).size)
    }

    @Test
    fun voiceFailingDuringListeningLeavesItOut() {
        var s = session()
        s = s.start(at(0)).submit(at(1)).start(at(2)).submit(at(3)).start(at(4)).leaveOutListening()
        assertEquals(ExamPhase.FINISHED, s.phase)
        assertTrue(s.result(n5, 1).incomplete)
    }

    @Test(expected = IllegalArgumentException::class)
    fun listeningAloneNeedsAVoice() {
        session(SectionKind.LISTENING, voice = false)
    }

    @Test
    fun singleSectionHasNoEstimate() {
        val result = session(SectionKind.VOCAB).start(at(0)).submit(at(1)).result(n5, 1)
        assertNull(result.estimate)
        assertFalse(result.incomplete)
        assertEquals(n5.questions(SectionKind.VOCAB).size, result.sections.single().total)
    }

    @Test
    fun estimateScalesAndNeedsTotalAndBothMinimums() {
        // N5: 21 + 22 questions of language, 24 of listening.
        val full = attempt(21, 22, 24).estimate!!
        assertEquals(Estimate(ExamLevel.N5, 120, 60), full)
        assertTrue(full.passed)
        val none = attempt(0, 0, 0).estimate!!
        assertEquals(0, none.total)
        assertFalse(none.passed)
        // 14 of 43 is 39 of 120 (rounded down), 7 of 24 is 17 of 60: listening under its minimum.
        val low = attempt(21, 8, 7)
        assertEquals(17, low.estimate!!.listening)
        assertFalse(low.estimate!!.passed)
        assertEquals(SectionKind.LISTENING, Estimate.weakest(low)!!.kind)
        // Both minimums but the total short of 80.
        val short = attempt(9, 9, 10)
        assertEquals(Estimate(ExamLevel.N5, 50, 25), short.estimate)
        assertFalse(short.estimate!!.passed)
        assertEquals(SectionKind.GRAMMAR, Estimate.weakest(short)!!.kind)
        assertNull(Estimate.weakest(attempt(21, 22, 24)))
    }

    @Test
    fun passMarksAreInclusive() {
        assertTrue(Estimate(ExamLevel.N5, 61, 19).passed)
        assertFalse(Estimate(ExamLevel.N5, 60, 19).passed)
        assertFalse(Estimate(ExamLevel.N5, 37, 60).passed)
        assertTrue(Estimate(ExamLevel.N5, 38, 42).passed)
        assertFalse(Estimate(ExamLevel.N4, 61, 19).passed)
        assertTrue(Estimate(ExamLevel.N4, 71, 19).passed)
    }

    @Test
    fun reviewFilters() {
        var s = session(SectionKind.VOCAB).start(at(0))
        val (a, b, c) = n5.questions(SectionKind.VOCAB).map { it.question }
        s = s.answer(a.id, a.answer, at(1)).answer(b.id, (b.answer + 1) % 4, at(2)).toggleFlag(c.id, at(3))
        val items = s.submit(at(4)).result(n5, 1).review(n5)
        fun ids(filter: ReviewFilter) = items.filter { it.matches(filter) }.map { it.item.question.id }
        assertEquals(listOf(b.id), ids(ReviewFilter.WRONG))
        assertEquals(listOf(c.id), ids(ReviewFilter.FLAGGED))
        assertEquals(items.size - 2, ids(ReviewFilter.BLANK).size)
        assertEquals(items.size, ids(ReviewFilter.ALL).size)
    }
}
