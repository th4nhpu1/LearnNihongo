package app.learnnihongo.core.srs

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class MutableClock(var now: Instant) : Clock() {
    override fun instant() = now
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId) = this
}

private val HCM = ZoneId.of("Asia/Ho_Chi_Minh")

class SchedulerTest {
    private var zone = HCM
    private val clock = MutableClock(at("2026-03-01T10:00", HCM))
    private val calendar = StudyCalendar(clock) { zone }
    private val scheduler = Scheduler(calendar)

    private fun at(local: String, zone: ZoneId): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()
    private fun day(s: String) = LocalDate.parse(s)
    private fun nextDay(days: Long = 1) {
        clock.now = clock.now.plusSeconds(days * 86_400)
    }

    private fun added(vararg ids: String, kind: ItemKind = ItemKind.WORD): ReviewState =
        ids.fold(ReviewState()) { s, id -> scheduler.add(s, id, kind) }

    private fun card(id: String, step: Int, due: LocalDate, direction: Direction = Direction.RECOGNITION) =
        ReviewCard(CardKey(id, direction), ItemKind.WORD, step, due)

    private fun stateOf(vararg cards: ReviewCard) = ReviewState(cards.associateBy { it.key })

    private fun single(step: Int) = scheduler.startSession(stateOf(card("a", step, calendar.today())))

    private fun ReviewState.rec(id: String) = cards.getValue(CardKey(id, Direction.RECOGNITION))
    private fun ReviewState.queue() = session!!.queue.map { it.key.itemId }

    @Test fun `uc03 step6 first review is due the next study day`() {
        val state = added("a")
        assertEquals(day("2026-03-02"), state.rec("a").due)
        assertNull(scheduler.startSession(state).session)
        nextDay()
        assertEquals(listOf("a"), scheduler.startSession(state).queue())
    }

    @Test fun `uc03 6a adding an item twice changes nothing`() {
        val once = added("a")
        nextDay(5)
        val graded = scheduler.grade(scheduler.startSession(once), Grade.DUOC)
        assertEquals(graded, scheduler.add(graded, "a", ItemKind.WORD))
        assertEquals(once, scheduler.add(once, "a", ItemKind.WORD))
    }

    @Test fun `uc09 rule ladder is 1 3 7 14 30 90 180 with 180 the maximum`() {
        var step = 0
        val seen = mutableListOf(IntervalLadder.DAYS[step])
        repeat(8) {
            step = IntervalLadder.nextStep(step, Grade.DUOC)
            seen += IntervalLadder.DAYS[step]
        }
        assertEquals(listOf(1, 3, 7, 14, 30, 90, 180, 180, 180), seen)
        assertEquals(6, IntervalLadder.nextStep(5, Grade.DE))
    }

    @Test fun `uc09 rule duoc goes one step, de two, kho repeats`() {
        val days = scheduler.preview(single(step = 2))
        assertEquals(mapOf(Grade.QUEN to 1, Grade.KHO to 7, Grade.DUOC to 14, Grade.DE to 30), days)
    }

    @Test fun `uc09 rule a brand new card counts as on the 1 day step`() {
        nextDay(0)
        val state = added("a")
        nextDay()
        val open = scheduler.startSession(state)
        assertEquals(mapOf(Grade.QUEN to 1, Grade.KHO to 1, Grade.DUOC to 3, Grade.DE to 7), scheduler.preview(open))
    }

    @Test fun `uc09 step6 grading saves the next due date as previewed`() {
        for (grade in Grade.entries) {
            val open = single(step = 3)
            val days = scheduler.preview(open).getValue(grade)
            val after = scheduler.grade(open, grade).rec("a")
            assertEquals(calendar.today().plusDays(days.toLong()), after.due)
            assertEquals(calendar.today(), after.lastReviewed)
        }
    }

    @Test fun `uc09 rule a forgotten card returns later in the session then 1 day`() {
        val today = calendar.today()
        var state = scheduler.startSession(stateOf(card("a", 4, today), card("b", 0, today), card("c", 0, today)))
        state = scheduler.grade(state, Grade.QUEN)
        assertEquals(listOf("b", "c", "a"), state.queue())
        assertEquals(today.plusDays(1), state.rec("a").due)
        state = scheduler.grade(scheduler.grade(state, Grade.DUOC), Grade.DUOC)
        assertEquals(setOf(1), scheduler.preview(state).values.toSet())
        state = scheduler.grade(state, Grade.DE)
        assertTrue(state.session!!.isFinished)
        assertEquals(0, state.rec("a").step)
        assertEquals(today.plusDays(1), state.rec("a").due)
    }

    @Test fun `uc09 rule forgetting again keeps the card in the session`() {
        var state = single(step = 1)
        repeat(3) { state = scheduler.grade(state, Grade.QUEN) }
        assertEquals(listOf("a"), state.queue())
    }

    @Test fun `uc09 rule recall starts when recognition reaches 7 days and is due next day`() {
        val recall = CardKey("a", Direction.RECALL)
        assertFalse(recall in scheduler.grade(single(step = 0), Grade.DUOC).cards)
        val reached = scheduler.grade(single(step = 1), Grade.DUOC)
        assertEquals(calendar.today().plusDays(1), reached.cards.getValue(recall).due)
        assertEquals(0, reached.cards.getValue(recall).step)
        assertTrue(recall in scheduler.grade(single(step = 0), Grade.DE).cards)
    }

    @Test fun `uc09 rule kanji have recognition cards only`() {
        var state = added("k", kind = ItemKind.KANJI)
        repeat(4) {
            nextDay(200)
            state = scheduler.grade(scheduler.startSession(state), Grade.DE)
        }
        assertEquals(1, state.cards.size)
    }

    @Test fun `uc09 rule recognition and recall of one word never share a session`() {
        val today = calendar.today()
        val state = stateOf(
            card("a", 3, today),
            card("a", 0, today.minusDays(4), Direction.RECALL),
            card("b", 3, today),
            card("b", 0, today, Direction.RECALL),
        )
        val queue = scheduler.startSession(state).session!!.queue.map { it.key }
        assertEquals(listOf(CardKey("a", Direction.RECALL), CardKey("b", Direction.RECOGNITION)), queue)
    }

    @Test fun `uc09 1b a session holds 50 cards, most overdue first, in a stable order`() {
        val today = calendar.today()
        val cards = (0 until 70).map { card("w%02d".format(it), 0, today.minusDays((it % 7).toLong())) }
        val first = scheduler.startSession(stateOf(*cards.toTypedArray()))
        val again = scheduler.startSession(stateOf(*cards.shuffled().toTypedArray()))
        assertEquals(50, first.session!!.queue.size)
        assertEquals(first.session!!.queue, again.session!!.queue)
        assertEquals("w06", first.queue().first())
        val dues = first.session.queue.map { first.cards.getValue(it.key).due }
        assertEquals(dues.sorted(), dues)
        assertEquals(70, scheduler.summary(first).stillDue)
    }

    @Test fun `uc09 1c more than 100 overdue suggests clearing`() {
        val yesterday = calendar.today().minusDays(1)
        fun overdue(n: Int) = stateOf(*(0 until n).map { card("w$it", 0, yesterday) }.toTypedArray())
        assertFalse(scheduler.overview(overdue(100)).suggestClearingBacklog)
        assertTrue(scheduler.overview(overdue(101)).suggestClearingBacklog)
    }

    @Test fun `uc09 1a nothing due shows when the next cards are due`() {
        assertEquals(0, scheduler.overview(ReviewState()).totalCards)
        val overview = scheduler.overview(added("a", "b"))
        assertEquals(0, overview.dueCount)
        assertEquals(day("2026-03-02"), overview.nextDue)
        assertEquals(2, overview.nextDueCount)
    }

    @Test fun `uc09 5a undo restores card, queue position and a started recall card`() {
        val today = calendar.today()
        val start = scheduler.startSession(stateOf(card("a", 1, today), card("b", 2, today), card("c", 0, today)))
        for (grade in Grade.entries) {
            val graded = scheduler.grade(start, grade)
            assertTrue(scheduler.canUndo(graded))
            assertEquals(start, scheduler.undo(graded))
        }
    }

    @Test fun `uc09 5a undo of a repeated forgotten card is exact`() {
        var state = single(step = 3)
        val history = mutableListOf(state)
        for (grade in listOf(Grade.QUEN, Grade.QUEN, Grade.DUOC)) {
            state = scheduler.grade(state, grade)
            history += state
        }
        for (expected in history.dropLast(1).asReversed()) {
            state = scheduler.undo(state)
            assertEquals(expected, state)
        }
        assertFalse(scheduler.canUndo(state))
        assertEquals(state, scheduler.undo(state))
    }

    @Test fun `uc09 step8 summary counts reviewed, forgotten and still due`() {
        val today = calendar.today()
        var state = scheduler.startSession(stateOf(card("a", 0, today), card("b", 0, today), card("c", 0, today)))
        state = scheduler.grade(state, Grade.QUEN)
        state = scheduler.grade(state, Grade.DUOC)
        assertEquals(SessionSummary(reviewed = 2, forgotten = 1, stillDue = 1), scheduler.summary(state))
    }

    @Test fun `uc09 7a a saved state resumes with graded cards saved and the rest due`() {
        val today = calendar.today()
        val state = scheduler.grade(
            scheduler.startSession(stateOf(card("a", 0, today), card("b", 0, today))), Grade.DUOC,
        )
        val restored = ReviewState(state.cards.toMap(), state.session!!.copy())
        assertNotNull(scheduler.resumableSession(restored))
        assertEquals("b", scheduler.currentCard(restored)!!.key.itemId)
        nextDay()
        assertNull(scheduler.resumableSession(restored))
        assertEquals(listOf("b"), scheduler.startSession(restored).queue())
    }

    @Test fun `uc09 rule a study day starts at 0400 local time`() {
        clock.now = at("2026-03-02T03:59:59", HCM)
        assertEquals(day("2026-03-01"), calendar.today())
        clock.now = at("2026-03-02T04:00:00", HCM)
        assertEquals(day("2026-03-02"), calendar.today())
    }

    @Test fun `uc09 rule the study day follows a time zone change`() {
        clock.now = Instant.parse("2026-03-02T00:00:00Z")
        assertEquals(day("2026-03-02"), calendar.today())
        zone = ZoneId.of("America/Los_Angeles")
        assertEquals(day("2026-03-01"), calendar.today())
        zone = ZoneId.of("Pacific/Kiritimati")
        assertEquals(day("2026-03-02"), calendar.today())
    }

    @Test fun `uc09 rule the study day turns at 0400 across daylight saving changes`() {
        zone = ZoneId.of("America/New_York")
        // Clocks jump forward on 2026-03-08 and back on 2026-11-01.
        for (date in listOf("2026-03-08", "2026-11-01")) {
            clock.now = at("${date}T03:59", zone)
            assertEquals(day(date).minusDays(1), calendar.today())
            clock.now = at("${date}T04:00", zone)
            assertEquals(day(date), calendar.today())
        }
    }

    @Test fun `uc09 rule missed days only leave cards overdue`() {
        val state = added("a")
        nextDay(400)
        assertEquals(1, scheduler.overview(state).overdueCount)
        assertEquals(state.rec("a"), scheduler.currentCard(scheduler.startSession(state)))
    }
}
