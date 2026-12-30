package app.learnnihongo.core.exam

import kotlinx.serialization.Serializable

@Serializable
data class SectionResult(
    val kind: SectionKind,
    val total: Int,
    val correct: Int,
    val answers: Map<String, Int> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val spentMillis: Long = 0,
    val leftOut: Boolean = false,
    val timeUp: Boolean = false,
    /** Listening items heard a second time after an interruption. */
    val replayed: Int = 0,
)

/** A finished exam, as kept in the history. */
@Serializable
data class ExamAttempt(
    val examId: String,
    val level: ExamLevel,
    val title: String,
    val single: SectionKind?,
    val timed: Boolean,
    val repeat: Boolean,
    val sections: List<SectionResult>,
    val finishedAt: Long,
) {
    /** A full exam without its listening section: "chưa đầy đủ". */
    val incomplete: Boolean get() = single == null && sections.any { it.leftOut }

    val estimate: Estimate? get() = Estimate.of(this)
}

enum class ScoreArea(val max: Int, val minimum: Int, val kinds: List<SectionKind>) {
    /** Language knowledge and reading: sections 1 and 2 together. */
    LANGUAGE(120, 38, listOf(SectionKind.VOCAB, SectionKind.GRAMMAR)),
    LISTENING(60, 19, listOf(SectionKind.LISTENING)),
}

/**
 * The estimated result (UC19): the share of correct answers of each scoring area, scaled and rounded down.
 * It is an estimate, never an official JLPT score.
 */
data class Estimate(val level: ExamLevel, val language: Int, val listening: Int) {
    val total: Int get() = language + listening
    val passed: Boolean get() = total >= level.passTotal && ScoreArea.entries.all { points(it) >= it.minimum }

    fun points(area: ScoreArea): Int = if (area == ScoreArea.LANGUAGE) language else listening

    companion object {
        /** Only a full exam with every section taken has one. */
        fun of(attempt: ExamAttempt): Estimate? {
            if (attempt.single != null || attempt.incomplete) return null
            fun scaled(area: ScoreArea): Int? {
                val sections = attempt.sections.filter { it.kind in area.kinds }
                val total = sections.sumOf { it.total }
                return if (total == 0) null else sections.sumOf { it.correct } * area.max / total
            }
            return Estimate(
                attempt.level,
                scaled(ScoreArea.LANGUAGE) ?: return null,
                scaled(ScoreArea.LISTENING) ?: return null,
            )
        }

        /**
         * Where to work after an estimate that did not pass: the section with the smallest share of correct
         * answers in the areas under their minimum, or among all of them when only the total is short.
         */
        fun weakest(attempt: ExamAttempt): SectionResult? {
            val estimate = attempt.estimate?.takeIf { !it.passed } ?: return null
            val low = ScoreArea.entries.filter { estimate.points(it) < it.minimum }.flatMap { it.kinds }
            return attempt.sections.filter { low.isEmpty() || it.kind in low }
                .minByOrNull { it.correct.toDouble() / it.total }
        }
    }
}

enum class AnswerStatus { RIGHT, WRONG, BLANK }

enum class ReviewFilter { ALL, WRONG, BLANK, FLAGGED }

data class ReviewedItem(
    val kind: SectionKind,
    val item: ExamItem,
    val chosen: Int?,
    val flagged: Boolean,
) {
    val status: AnswerStatus
        get() = when (chosen) {
            null -> AnswerStatus.BLANK
            item.question.answer -> AnswerStatus.RIGHT
            else -> AnswerStatus.WRONG
        }

    fun matches(filter: ReviewFilter): Boolean = when (filter) {
        ReviewFilter.ALL -> true
        ReviewFilter.WRONG -> status == AnswerStatus.WRONG
        ReviewFilter.BLANK -> status == AnswerStatus.BLANK
        ReviewFilter.FLAGGED -> flagged
    }
}

/** The questions of the sections that were taken, for the review on S18. */
fun ExamAttempt.review(exam: Exam): List<ReviewedItem> = sections.filterNot { it.leftOut }.flatMap { result ->
    exam.questions(result.kind).map {
        ReviewedItem(result.kind, it, result.answers[it.question.id], it.question.id in result.flags)
    }
}

/** The result of a finished session. */
fun ExamSession.result(exam: Exam, finishedAt: Long): ExamAttempt {
    require(phase == ExamPhase.FINISHED) { "the exam is not finished" }
    require(exam.id == examId) { "another exam" }
    return ExamAttempt(
        examId = examId,
        level = exam.level,
        title = exam.title,
        single = single,
        timed = timed,
        repeat = repeat,
        sections = sections.map { state ->
            val items = exam.questions(state.kind)
            SectionResult(
                kind = state.kind,
                total = items.size,
                correct = items.count { state.answers[it.question.id] == it.question.answer },
                answers = state.answers,
                flags = state.flags,
                spentMillis = state.spentMillis,
                leftOut = state.leftOut,
                timeUp = state.timeUp,
                replayed = state.plays.values.count { it.count > 1 },
            )
        },
        finishedAt = finishedAt,
    )
}
