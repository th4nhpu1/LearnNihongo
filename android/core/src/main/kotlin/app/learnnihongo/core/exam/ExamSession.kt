package app.learnnihongo.core.exam

import kotlinx.serialization.Serializable

/**
 * One reading of the phone's clocks. [wall] is the time of day, which the owner can change; [elapsed] counts
 * since the phone started and cannot be changed; [boot] counts restarts.
 */
@Serializable
data class ExamNow(val wall: Long, val elapsed: Long, val boot: Int)

/** How often one listening item has been played. */
@Serializable
data class Plays(val count: Int = 0, val playing: Boolean = false, val interrupted: Boolean = false) {
    /** Once; once more from the start if it was interrupted (UC18 5, 5a). */
    val canPlay: Boolean get() = !playing && (count == 0 || (count == 1 && interrupted))
}

@Serializable
data class SectionState(
    val kind: SectionKind,
    val limitMillis: Long,
    val startedAt: ExamNow? = null,
    /** Time used, at least; only grows. */
    val spentMillis: Long = 0,
    val closed: Boolean = false,
    val timeUp: Boolean = false,
    /** Listening without a working voice: not taken and not counted. */
    val leftOut: Boolean = false,
    val answers: Map<String, Int> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val plays: Map<String, Plays> = emptyMap(),
    /** Index of the question on screen. */
    val position: Int = 0,
) {
    fun playsOf(questionId: String): Plays = plays[questionId] ?: Plays()

    fun spentAt(now: ExamNow): Long {
        val start = startedAt ?: return spentMillis
        if (closed) return spentMillis
        val passed = if (now.boot == start.boot) {
            // Immune to a change of the phone's clock.
            now.elapsed - start.elapsed
        } else {
            // After a restart: at least what was used before plus the time since the phone started.
            maxOf(now.wall - start.wall, spentMillis + now.elapsed)
        }
        return maxOf(spentMillis, passed)
    }
}

/** BREAK: the current section has not started. */
enum class ExamPhase { BREAK, RUNNING, FINISHED }

/**
 * A running exam (UC18). Every call returns a new value; a call that does not fit the phase returns this one.
 * Calls that take [now] first apply the clock, so nothing is changed after time has run out.
 */
@Serializable
data class ExamSession(
    val examId: String,
    /** The one section practised, or null for the full exam. */
    val single: SectionKind?,
    val timed: Boolean,
    /** The set was started before. */
    val repeat: Boolean,
    val sections: List<SectionState>,
) {
    private val currentIndex: Int get() = sections.indexOfFirst { !it.closed }

    /** The first section that is still open; the last one once all are closed. */
    val current: SectionState get() = sections.getOrNull(currentIndex) ?: sections.last()

    /** 1-based number of [current] among the sections. */
    val currentNumber: Int get() = if (currentIndex < 0) sections.size else currentIndex + 1

    val phase: ExamPhase
        get() = when {
            currentIndex < 0 -> ExamPhase.FINISHED
            current.startedAt == null -> ExamPhase.BREAK
            else -> ExamPhase.RUNNING
        }

    /** Time left in the running or coming section; null without a timer. */
    fun remainingMillis(now: ExamNow): Long? =
        if (!timed) null else (current.limitMillis - current.spentAt(now)).coerceAtLeast(0)

    fun start(now: ExamNow): ExamSession =
        if (phase != ExamPhase.BREAK) this else change { it.copy(startedAt = now) }

    /** Applies the clock: notes the time used and closes a section whose time is over. */
    fun tick(now: ExamNow): ExamSession {
        if (phase != ExamPhase.RUNNING) return this
        val spent = current.spentAt(now)
        if (timed && spent >= current.limitMillis) {
            return change { it.close(spentMillis = it.limitMillis, timeUp = true) }
        }
        return change {
            val start = it.startedAt!!
            // After a restart, count from the new clock so that it runs on.
            val rebased = if (now.boot == start.boot) start else ExamNow(now.wall - spent, now.elapsed - spent, now.boot)
            it.copy(spentMillis = spent, startedAt = rebased)
        }
    }

    /** Null when the section is no longer the one running. */
    private fun running(now: ExamNow): ExamSession? {
        val ticked = tick(now)
        return ticked.takeIf { it.phase == ExamPhase.RUNNING && it.currentNumber == currentNumber }
    }

    private fun inSection(now: ExamNow, block: (SectionState) -> SectionState): ExamSession =
        running(now)?.change(block) ?: tick(now)

    fun answer(questionId: String, option: Int, now: ExamNow): ExamSession =
        inSection(now) { it.copy(answers = it.answers + (questionId to option)) }

    fun toggleFlag(questionId: String, now: ExamNow): ExamSession =
        inSection(now) { it.copy(flags = if (questionId in it.flags) it.flags - questionId else it.flags + questionId) }

    fun goTo(position: Int, now: ExamNow): ExamSession = inSection(now) { it.copy(position = position.coerceAtLeast(0)) }

    /** "Nộp phần thi". The section cannot be opened again. */
    fun submit(now: ExamNow): ExamSession =
        running(now)?.let { s -> s.change { it.close(spentMillis = it.spentMillis, timeUp = false) } } ?: tick(now)

    /** No working voice (UC18 3a, 5b): the listening section closes without being counted. */
    fun leaveOutListening(): ExamSession = copy(
        sections = sections.map {
            if (it.kind == SectionKind.LISTENING && !it.closed) it.close(it.spentMillis, false).copy(leftOut = true) else it
        },
    )

    fun playStarted(questionId: String, now: ExamNow): ExamSession = inSection(now) {
        val plays = it.playsOf(questionId)
        if (it.kind != SectionKind.LISTENING || !plays.canPlay) it
        else it.copy(plays = it.plays + (questionId to Plays(plays.count + 1, playing = true)))
    }

    fun playFinished(): ExamSession = endPlaying { it.copy(playing = false) }

    /** A call, unplugged headphones, leaving or a killed app while an item played (UC18 5a). */
    fun playInterrupted(): ExamSession = endPlaying { it.copy(playing = false, interrupted = true) }

    /** Nothing could be heard: the play is given back. */
    fun playFailed(): ExamSession = endPlaying { Plays(it.count - 1, interrupted = it.count > 1) }

    private fun endPlaying(change: (Plays) -> Plays): ExamSession = copy(
        sections = sections.map { section ->
            section.copy(plays = section.plays.mapValues { (_, p) -> if (p.playing) change(p) else p })
        },
    )

    private fun SectionState.close(spentMillis: Long, timeUp: Boolean) = copy(
        closed = true,
        timeUp = timeUp,
        spentMillis = spentMillis,
        plays = plays.mapValues { (_, p) -> p.copy(playing = false) },
    )

    private fun change(block: (SectionState) -> SectionState): ExamSession {
        val index = currentIndex
        if (index < 0) return this
        return copy(sections = sections.mapIndexed { i, s -> if (i == index) block(s) else s })
    }

    companion object {
        /**
         * The full exam, or one section. Listening is left out of a full exam when [voice] is false; a
         * single listening section needs it. The timer can only be turned off for a single section.
         */
        fun create(exam: Exam, single: SectionKind?, timed: Boolean, repeat: Boolean, voice: Boolean): ExamSession {
            require(single != SectionKind.LISTENING || voice) { "listening needs a voice" }
            val sections = exam.sections.filter { single == null || it.kind == single }.map {
                val out = it.kind == SectionKind.LISTENING && !voice
                SectionState(it.kind, it.minutes * 60_000L, closed = out, leftOut = out)
            }
            return ExamSession(exam.id, single, timed || single == null, repeat, sections)
        }
    }
}
