package app.learnnihongo.core.strokes

enum class WritingMode { TRACE, MEMORY }

/** What the box shows unasked for the stroke being drawn. */
enum class Assist { NONE, START_AND_DIRECTION, ANIMATE }

data class WritingResult(
    val mode: WritingMode,
    val mistakes: Int,
    val hintsUsed: Int,
    val skippedStrokes: Int,
) {
    val isClean: Boolean get() = mode == WritingMode.MEMORY && mistakes == 0 && hintsUsed == 0 && skippedStrokes == 0
}

data class Submission(val practice: CharacterPractice, val verdict: StrokeVerdict)

/** One attempt at one character (UC05). Not saved: leaving mid-character discards it. */
data class CharacterPractice(
    val strokes: List<Stroke>,
    val mode: WritingMode,
    /** Strokes on the box, drawn or skipped; also the index of the next one. */
    val doneStrokes: Int = 0,
    val failuresOnCurrent: Int = 0,
    val mistakes: Int = 0,
    val hintedStrokes: Set<Int> = emptySet(),
    val skippedStrokes: Set<Int> = emptySet(),
    /** Strokes during which the order was replayed from memory mode. */
    val replayedStrokes: Set<Int> = emptySet(),
) {
    init {
        require(strokes.isNotEmpty())
    }

    val isComplete: Boolean get() = doneStrokes == strokes.size
    val expectedStroke: Stroke? get() = strokes.getOrNull(doneStrokes)

    val assist: Assist
        get() = when {
            failuresOnCurrent >= 3 -> Assist.ANIMATE
            failuresOnCurrent >= 2 -> Assist.START_AND_DIRECTION
            else -> Assist.NONE
        }

    /** The learner asked for the start point and direction of this stroke. */
    val isHintShown: Boolean get() = doneStrokes in hintedStrokes

    val canSkip: Boolean get() = !isComplete && failuresOnCurrent >= 5

    val result: WritingResult?
        get() = if (isComplete) WritingResult(mode, mistakes, (hintedStrokes + replayedStrokes).size, skippedStrokes.size) else null

    fun submit(drawn: List<Point>, checker: StrokeChecker = StrokeChecker()): Submission {
        if (isComplete) return Submission(this, StrokeVerdict.IGNORED)
        val verdict = checker.check(drawn, strokes, doneStrokes)
        val next = when (verdict) {
            StrokeVerdict.IGNORED -> this
            StrokeVerdict.CORRECT -> copy(doneStrokes = doneStrokes + 1, failuresOnCurrent = 0)
            else -> copy(failuresOnCurrent = failuresOnCurrent + 1, mistakes = mistakes + 1)
        }
        return Submission(next, verdict)
    }

    fun hint(): CharacterPractice = if (isComplete) this else copy(hintedStrokes = hintedStrokes + doneStrokes)

    /** Replaying shows the answer, so in memory mode it counts as a hint in [result]. */
    fun replayed(): CharacterPractice =
        if (isComplete || mode != WritingMode.MEMORY) this
        else copy(replayedStrokes = replayedStrokes + doneStrokes)

    fun skip(): CharacterPractice =
        if (!canSkip) this
        else copy(doneStrokes = doneStrokes + 1, failuresOnCurrent = 0, skippedStrokes = skippedStrokes + doneStrokes)

    /** Clears the box and starts a new attempt. */
    fun restart(mode: WritingMode = this.mode): CharacterPractice = CharacterPractice(strokes, mode)
}
