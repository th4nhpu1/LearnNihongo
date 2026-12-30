package app.learnnihongo.core.lesson

/** In the order S04 lists them. */
enum class LessonPart { VOCABULARY, GRAMMAR, KANJI, EXERCISES, READING, LISTENING, SPEAKING, WRITING }

enum class LessonState { NOT_STARTED, IN_PROGRESS, COMPLETED }

/**
 * Which parts a lesson has and which cannot be done on this phone right now. Only listening
 * (no Japanese voice) and speaking (no microphone) can be excused.
 */
data class LessonShape(
    val parts: Set<LessonPart>,
    val unavailable: Set<LessonPart> = emptySet(),
) {
    val counted: List<LessonPart>
        get() = LessonPart.entries.filter { it in parts && !(it in unavailable && it in EXCUSABLE) }

    companion object {
        private val EXCUSABLE = setOf(LessonPart.LISTENING, LessonPart.SPEAKING)

        /** UC03 2a: without kanji there is no Kanji and no Viết. */
        fun of(hasKanji: Boolean, unavailable: Set<LessonPart> = emptySet()): LessonShape {
            val parts = LessonPart.entries.toSet()
            return LessonShape(
                if (hasKanji) parts else parts - LessonPart.KANJI - LessonPart.WRITING,
                unavailable,
            )
        }
    }
}

data class PartProgress(val done: Boolean = false, val lastScore: Score? = null, val bestScore: Score? = null)

/**
 * Every change takes the current [LessonShape] and returns new progress. [completed] is stored,
 * not derived: a part that becomes available later must not undo it.
 */
data class LessonProgress(
    val parts: Map<LessonPart, PartProgress> = emptyMap(),
    val completed: Boolean = false,
) {
    fun part(part: LessonPart): PartProgress = parts[part] ?: PartProgress()

    val state: LessonState
        get() = when {
            completed -> LessonState.COMPLETED
            parts.isEmpty() -> LessonState.NOT_STARTED
            else -> LessonState.IN_PROGRESS
        }

    /** The first part, in S04 order, that still counts and is not done; null when completed. */
    fun nextPart(shape: LessonShape): LessonPart? =
        if (completed) null else shape.counted.firstOrNull { !part(it).done }

    /** "Đánh dấu đã học" on S15; the caller also adds the items to the review queue. */
    fun markLearned(part: LessonPart, shape: LessonShape): LessonProgress {
        require(part == LessonPart.VOCABULARY || part == LessonPart.KANJI)
        return done(part, shape)
    }

    /** "Đã hiểu, làm bài tập" on S05. */
    fun markGrammarUnderstood(shape: LessonShape): LessonProgress = done(LessonPart.GRAMMAR, shape)

    fun recordScore(part: LessonPart, score: Score, shape: LessonShape): LessonProgress {
        require(part in SCORED) { "$part has no score" }
        val old = part(part)
        val best = old.bestScore
        val isBest = best == null || score.correct * best.total >= best.correct * score.total
        val new = PartProgress(old.done || score.passed, score, if (isBest) score else best)
        return copy(parts = parts + (part to new)).settle(shape)
    }

    /** Done once every phrase has been attempted, whatever the result. */
    fun recordSpeaking(attempted: Set<String>, phrases: Set<String>, shape: LessonShape): LessonProgress =
        attempt(LessonPart.SPEAKING, attempted, phrases, shape)

    /** [required] is the lesson's kanji that have stroke data; [written] those finished to the last stroke. */
    fun recordWriting(written: Set<String>, required: Set<String>, shape: LessonShape): LessonProgress =
        attempt(LessonPart.WRITING, written, required, shape)

    /** Call when availability changes: losing a part may complete the lesson. */
    fun settle(shape: LessonShape): LessonProgress {
        val all = parts.isNotEmpty() && shape.counted.all { part(it).done }
        return if (all && !completed) copy(completed = true) else this
    }

    private fun attempt(part: LessonPart, got: Set<String>, needed: Set<String>, shape: LessonShape): LessonProgress {
        if (got.none { it in needed }) return this
        val old = part(part)
        val new = old.copy(done = old.done || got.containsAll(needed))
        return copy(parts = parts + (part to new)).settle(shape)
    }

    private fun done(part: LessonPart, shape: LessonShape): LessonProgress =
        copy(parts = parts + (part to part(part).copy(done = true))).settle(shape)

    private companion object {
        val SCORED = setOf(LessonPart.EXERCISES, LessonPart.READING, LessonPart.LISTENING)
    }
}
