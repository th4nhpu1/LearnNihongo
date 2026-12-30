package app.learnnihongo.core.srs

import java.time.LocalDate

enum class Grade { QUEN, KHO, DUOC, DE }

enum class Direction { RECOGNITION, RECALL }

enum class ItemKind { WORD, KANJI }

data class CardKey(val itemId: String, val direction: Direction)

/** [step] indexes [IntervalLadder.DAYS]; a card never reviewed sits on step 0. */
data class ReviewCard(
    val key: CardKey,
    val kind: ItemKind,
    val step: Int,
    val due: LocalDate,
    val lastReviewed: LocalDate? = null,
)

object IntervalLadder {
    val DAYS: List<Int> = listOf(1, 3, 7, 14, 30, 90, 180)

    /** Index of the first step long enough to start the recall card. */
    val RECALL_STEP: Int = DAYS.indexOf(7)

    fun nextStep(step: Int, grade: Grade): Int = when (grade) {
        Grade.QUEN -> 0
        Grade.KHO -> step
        Grade.DUOC -> step + 1
        Grade.DE -> step + 2
    }.coerceIn(0, DAYS.lastIndex)
}

/** [relearn] marks a card that was forgotten earlier in this session. */
data class SessionEntry(val key: CardKey, val relearn: Boolean = false)

/** Everything needed to take one grade back. */
data class LogEntry(
    val entry: SessionEntry,
    val grade: Grade,
    val before: ReviewCard,
    val startedRecall: CardKey? = null,
)

data class ReviewSession(
    val day: LocalDate,
    val queue: List<SessionEntry>,
    val log: List<LogEntry> = emptyList(),
) {
    val isFinished: Boolean get() = queue.isEmpty()
}

/** The whole saved state of the review; persist it after every call that returns a new one. */
data class ReviewState(
    val cards: Map<CardKey, ReviewCard> = emptyMap(),
    val session: ReviewSession? = null,
)

data class ReviewOverview(
    val totalCards: Int,
    val dueCount: Int,
    val overdueCount: Int,
    val nextDue: LocalDate?,
    val nextDueCount: Int,
    val suggestClearingBacklog: Boolean,
)

data class SessionSummary(val reviewed: Int, val forgotten: Int, val stillDue: Int)
