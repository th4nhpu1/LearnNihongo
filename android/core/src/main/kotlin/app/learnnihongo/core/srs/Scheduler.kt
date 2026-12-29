package app.learnnihongo.core.srs

import java.time.LocalDate

class Scheduler(private val calendar: StudyCalendar) {

    /** UC03 step 6. An item already queued is left exactly as it is. */
    fun add(state: ReviewState, itemId: String, kind: ItemKind): ReviewState {
        if (Direction.entries.any { CardKey(itemId, it) in state.cards }) return state
        val card = newCard(CardKey(itemId, Direction.RECOGNITION), kind, calendar.today())
        return state.copy(cards = state.cards + (card.key to card))
    }

    fun overview(state: ReviewState): ReviewOverview {
        val today = calendar.today()
        val cards = state.cards.values
        val nextDue = cards.filter { it.due > today }.minOfOrNull { it.due }
        val overdue = cards.count { it.due < today }
        return ReviewOverview(
            totalCards = cards.size,
            dueCount = cards.count { it.due <= today },
            overdueCount = overdue,
            nextDue = nextDue,
            nextDueCount = cards.count { it.due == nextDue },
            suggestClearingBacklog = overdue > BACKLOG_WARNING,
        )
    }

    /** Replaces any earlier session. With nothing due the state has no session. */
    fun startSession(state: ReviewState, limit: Int = SESSION_LIMIT): ReviewState {
        val today = calendar.today()
        val queue = state.cards.values
            .filter { it.due <= today }
            .sortedWith(compareBy({ it.due }, { it.key.itemId }, { it.key.direction }))
            .distinctBy { it.key.itemId }
            .take(limit)
            .map { SessionEntry(it.key) }
        return state.copy(session = if (queue.isEmpty()) null else ReviewSession(today, queue))
    }

    /** The unfinished session to resume, or null when a new one should be started. */
    fun resumableSession(state: ReviewState): ReviewSession? =
        state.session?.takeIf { !it.isFinished && it.day == calendar.today() }

    fun currentCard(state: ReviewState): ReviewCard? =
        state.session?.queue?.firstOrNull()?.let { state.cards.getValue(it.key) }

    /** Days until the next review for each button on the current card. */
    fun preview(state: ReviewState): Map<Grade, Int> {
        val entry = state.session?.queue?.firstOrNull() ?: return emptyMap()
        val card = state.cards.getValue(entry.key)
        return Grade.entries.associateWith { IntervalLadder.DAYS[stepAfter(card, entry, it)] }
    }

    fun grade(state: ReviewState, grade: Grade): ReviewState {
        val session = requireNotNull(state.session) { "no session" }
        val entry = requireNotNull(session.queue.firstOrNull()) { "session finished" }
        val before = state.cards.getValue(entry.key)
        val today = calendar.today()
        val step = stepAfter(before, entry, grade)
        val after = before.copy(
            step = step,
            due = today.plusDays(IntervalLadder.DAYS[step].toLong()),
            lastReviewed = today,
        )
        var cards = state.cards + (after.key to after)

        val recallKey = CardKey(after.key.itemId, Direction.RECALL)
        val startsRecall = after.kind == ItemKind.WORD &&
            after.key.direction == Direction.RECOGNITION &&
            step >= IntervalLadder.RECALL_STEP &&
            recallKey !in cards
        if (startsRecall) cards = cards + (recallKey to newCard(recallKey, after.kind, today))

        var queue = session.queue.drop(1)
        if (grade == Grade.QUEN) queue = queue + SessionEntry(entry.key, relearn = true)
        val log = session.log + LogEntry(entry, grade, before, recallKey.takeIf { startsRecall })
        return ReviewState(cards, session.copy(queue = queue, log = log))
    }

    fun canUndo(state: ReviewState): Boolean = !state.session?.log.isNullOrEmpty()

    /** UC09 5a: takes back the last grade; calling again takes back the one before. */
    fun undo(state: ReviewState): ReviewState {
        val session = state.session ?: return state
        val last = session.log.lastOrNull() ?: return state
        var cards = state.cards + (last.before.key to last.before)
        last.startedRecall?.let { cards = cards - it }
        // A forgotten card was appended to the end, so it comes off the end.
        val rest = if (last.grade == Grade.QUEN) session.queue.dropLast(1) else session.queue
        return ReviewState(
            cards,
            session.copy(queue = listOf(last.entry) + rest, log = session.log.dropLast(1)),
        )
    }

    fun summary(state: ReviewState): SessionSummary {
        val log = state.session?.log.orEmpty()
        return SessionSummary(
            reviewed = log.map { it.entry.key }.distinct().size,
            forgotten = log.filter { it.grade == Grade.QUEN }.map { it.entry.key }.distinct().size,
            stillDue = overview(state).dueCount,
        )
    }

    // After "Quên" the next interval is 1 day, however well the repeat goes.
    private fun stepAfter(card: ReviewCard, entry: SessionEntry, grade: Grade): Int =
        if (entry.relearn) 0 else IntervalLadder.nextStep(card.step, grade)

    private fun newCard(key: CardKey, kind: ItemKind, today: LocalDate) =
        ReviewCard(key, kind, step = 0, due = today.plusDays(1))

    companion object {
        const val SESSION_LIMIT = 50
        const val BACKLOG_WARNING = 100
    }
}
