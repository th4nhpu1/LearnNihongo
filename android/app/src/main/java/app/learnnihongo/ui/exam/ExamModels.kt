package app.learnnihongo.ui.exam

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.exam.AnswerStatus
import app.learnnihongo.core.exam.Estimate
import app.learnnihongo.core.exam.Exam
import app.learnnihongo.core.exam.ExamAttempt
import app.learnnihongo.core.exam.ExamItem
import app.learnnihongo.core.exam.ExamLevel
import app.learnnihongo.core.exam.ExamNow
import app.learnnihongo.core.exam.ExamPhase
import app.learnnihongo.core.exam.ExamSession
import app.learnnihongo.core.exam.QuestionType
import app.learnnihongo.core.exam.ReviewFilter
import app.learnnihongo.core.exam.ScoreArea
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.core.exam.review
import app.learnnihongo.data.SavedAttempt
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.theme.Skill
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val SectionKind.label: String
    get() = when (this) {
        SectionKind.VOCAB -> "Từ vựng và kanji"
        SectionKind.GRAMMAR -> "Ngữ pháp và đọc"
        SectionKind.LISTENING -> "Nghe"
    }

val SectionKind.shortLabel: String
    get() = when (this) {
        SectionKind.VOCAB -> "Từ vựng"
        SectionKind.GRAMMAR -> "Ngữ pháp"
        SectionKind.LISTENING -> "Nghe"
    }

val SectionKind.skill: Skill
    get() = when (this) {
        SectionKind.VOCAB -> Skill.VOCAB
        SectionKind.GRAMMAR -> Skill.GRAMMAR
        SectionKind.LISTENING -> Skill.LISTENING
    }

val VoiceState.missing: Boolean get() = this == VoiceState.NO_VOICE || this == VoiceState.FAILED

/** "31:44". A started second counts as left, so 00:00 is shown only when the time is over. */
fun clockText(millis: Long): String {
    val seconds = (millis + 999) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

fun minutesUsed(millis: Long): Long = (millis + 59_999) / 60_000

fun dateText(millis: Long, zone: ZoneId): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

private fun ExamAttempt.kindName(): String = single?.label ?: "toàn bài"

// S16

data class SetUi(
    val examId: String,
    val title: String,
    val minutes: List<Int>,
    val taken: Boolean,
    /** The newest finished attempt at this set, in words. */
    val last: String?,
)

data class ResumeUi(val title: String, val detail: String)

data class HistoryUi(val id: Long, val title: String, val date: String, val value: String, val note: String)

/** A question S16 asks before it starts something. */
sealed interface RoomDialog {
    /** A full exam without a voice (UC18 3a). */
    data class NoVoice(val examId: String) : RoomDialog

    /** Another exam is still open. */
    data class Replace(val examId: String, val single: SectionKind?) : RoomDialog
}

data class RoomUi(
    val level: ExamLevel,
    val sets: List<SetUi>,
    val selected: SetUi?,
    val voice: VoiceState = VoiceState.READY,
    val timed: Boolean = true,
    val resume: ResumeUi? = null,
    val history: List<HistoryUi> = emptyList(),
    val dialog: RoomDialog? = null,
)

fun historyUi(saved: SavedAttempt, zone: ZoneId): HistoryUi {
    val attempt = saved.attempt
    val estimate = attempt.estimate
    val correct = attempt.sections.filterNot { it.leftOut }
    val value = estimate?.let { "${it.total}/180" } ?: "${correct.sumOf { it.correct }}/${correct.sumOf { it.total }}"
    val note = when {
        estimate != null -> "ước tính"
        attempt.incomplete -> "chưa đầy đủ"
        !attempt.timed -> "không tính giờ"
        else -> "câu đúng"
    }
    val name = attempt.single?.label ?: "${attempt.level.name}, toàn bài"
    val title = if (attempt.single != null) "${attempt.level.name}, $name" else name
    return HistoryUi(saved.id, title, dateText(attempt.finishedAt, zone), value, note)
}

fun resumeUi(session: ExamSession, exam: Exam, now: ExamNow): ResumeUi {
    val part = session.current.kind.label
    val detail = when {
        session.phase == ExamPhase.BREAK -> "Đang nghỉ trước phần $part."
        session.timed -> "Phần $part, còn ${clockText(session.remainingMillis(now) ?: 0)}."
        else -> "Phần $part, không tính giờ."
    }
    return ResumeUi("${exam.level.name}, ${exam.title}", detail)
}

fun roomUi(
    exams: List<Exam>,
    level: ExamLevel,
    selected: String?,
    attempts: List<SavedAttempt>,
    taken: Set<String>,
    zone: ZoneId,
): RoomUi {
    val sets = exams.filter { it.level == level }.map { exam ->
        SetUi(
            exam.id,
            exam.title,
            exam.sections.map { it.minutes },
            exam.id in taken,
            attempts.firstOrNull { it.attempt.examId == exam.id }?.let { saved ->
                val h = historyUi(saved, zone)
                "Gần nhất: ${saved.attempt.kindName()}, ${h.value} ${h.note}, ${h.date}"
            },
        )
    }
    return RoomUi(
        level = level,
        sets = sets,
        selected = sets.firstOrNull { it.examId == selected } ?: sets.firstOrNull(),
        history = attempts.filter { it.attempt.level == level }.map { historyUi(it, zone) },
    )
}

// S17

enum class AudioPhase {
    /** Not heard yet. */
    READY,
    PLAYING,
    /** Interrupted: once more from the start. */
    AGAIN,
    HEARD,
}

data class AudioUi(
    val phase: AudioPhase,
    /** Another item is playing. */
    val busy: Boolean = false,
    val failed: Boolean = false,
    val volumeZero: Boolean = false,
)

data class CellUi(val number: Int, val answered: Boolean, val flagged: Boolean, val current: Boolean)

enum class SessionDialog { SUBMIT, LEAVE, TIME_UP, ABANDON }

data class QuestionUi(
    val level: ExamLevel,
    val section: SectionKind,
    /** Null with the timer off. */
    val clock: String?,
    val number: Int,
    val questionId: String,
    val type: QuestionType,
    val instruction: String,
    /** The same instruction in Japanese, shown above [instruction]. */
    val instructionJa: String = "",
    val passage: List<String>,
    val prompt: String,
    /** Empty strings for options that are only spoken. */
    val options: List<String>,
    val chosen: Int?,
    val flagged: Boolean,
    val cells: List<CellUi>,
    /** Listening items only. */
    val audio: AudioUi?,
    /** The voice stopped working during listening (UC18 5b). */
    val voiceLost: Boolean = false,
) {
    val total: Int get() = cells.size
    val answered: Int get() = cells.count { it.answered }
    val blank: Int get() = total - answered
}

data class BreakUi(
    val level: ExamLevel,
    val section: SectionKind,
    /** 1-based, and how many sections this exam has. */
    val number: Int,
    val count: Int,
    val minutes: Int,
    val timed: Boolean,
    val volumeZero: Boolean = false,
    val voiceLost: Boolean = false,
)

data class SessionUi(
    val pause: BreakUi? = null,
    val question: QuestionUi? = null,
    val dialog: SessionDialog? = null,
    /** The section that the time closed was the last one. */
    val over: Boolean = false,
)

fun breakUi(session: ExamSession, exam: Exam, voice: VoiceState, volumeZero: Boolean): BreakUi {
    val listening = session.current.kind == SectionKind.LISTENING
    return BreakUi(
        level = exam.level,
        section = session.current.kind,
        number = session.currentNumber,
        count = session.sections.size,
        minutes = (session.current.limitMillis / 60_000).toInt(),
        timed = session.timed,
        volumeZero = listening && volumeZero,
        voiceLost = listening && voice.missing,
    )
}

fun questionUi(
    session: ExamSession,
    exam: Exam,
    now: ExamNow,
    voice: VoiceState = VoiceState.READY,
    volumeZero: Boolean = false,
    audioFailed: Boolean = false,
): QuestionUi {
    val state = session.current
    val items = exam.questions(state.kind)
    val index = state.position.coerceIn(0, items.lastIndex)
    val item: ExamItem = items[index]
    val question = item.question
    val listening = state.kind == SectionKind.LISTENING
    val plays = state.playsOf(question.id)
    return QuestionUi(
        level = exam.level,
        section = state.kind,
        clock = session.remainingMillis(now)?.let(::clockText),
        number = item.number,
        questionId = question.id,
        type = item.type,
        instruction = item.group.instruction,
        instructionJa = item.type.japaneseInstruction,
        passage = item.group.passage,
        prompt = question.prompt,
        options = if (item.type.spokenOptions) question.options.map { "" } else question.options,
        chosen = state.answers[question.id],
        flagged = question.id in state.flags,
        cells = items.mapIndexed { i, it ->
            CellUi(it.number, it.question.id in state.answers, it.question.id in state.flags, i == index)
        },
        audio = if (!listening) {
            null
        } else {
            AudioUi(
                phase = when {
                    plays.playing -> AudioPhase.PLAYING
                    plays.count == 0 -> AudioPhase.READY
                    plays.canPlay -> AudioPhase.AGAIN
                    else -> AudioPhase.HEARD
                },
                busy = !plays.playing && state.plays.values.any { it.playing },
                failed = audioFailed,
                volumeZero = volumeZero,
            )
        },
        voiceLost = listening && voice.missing,
    )
}

// S18

data class AreaUi(val name: String, val points: Int, val max: Int, val minimum: Int) {
    val reached: Boolean get() = points >= minimum
}

data class EstimateUi(val total: Int, val passTotal: Int, val passed: Boolean, val areas: List<AreaUi>)

data class CountUi(
    val kind: SectionKind,
    val correct: Int,
    val total: Int,
    val minutes: Long?,
    val leftOut: Boolean,
    val timeUp: Boolean,
)

data class WordUi(
    val cardId: String,
    val ja: String,
    val kana: String,
    val hanViet: String?,
    val meaning: String,
    val added: Boolean,
)

data class ScriptUi(val speaker: String, val ja: String, val vi: String)

data class ReviewItemUi(
    val id: String,
    val section: SectionKind,
    val number: Int,
    val status: AnswerStatus,
    val flagged: Boolean,
    val instruction: String,
    /** The same instruction in Japanese, shown above [instruction]. */
    val instructionJa: String = "",
    val passage: List<String>,
    val prompt: String,
    /** Spoken options in writing, shown only here. */
    val spokenOptions: List<String>,
    val chosen: String?,
    val right: String,
    val explanation: String,
    val words: List<WordUi>,
    /** Id and number of the related lesson. */
    val lesson: Pair<String, Int>?,
    val script: List<ScriptUi>,
    val ask: String,
)

data class ResultUi(
    val headline: String,
    val meta: String,
    val estimate: EstimateUi?,
    /** Why there is no estimate. */
    val noEstimate: String?,
    /** Replayed audio and time that ran out. */
    val remarks: List<String>,
    val needsWork: String?,
    val counts: List<CountUi>,
    val filter: ReviewFilter,
    val items: List<ReviewItemUi>,
    val voice: Boolean,
    /** Id of the item whose dialogue is playing. */
    val playing: String? = null,
)

private val speakers = listOf("Người dẫn", "Nữ", "Nam")

fun resultUi(
    attempt: ExamAttempt,
    exam: Exam,
    content: Content,
    zone: ZoneId,
    filter: ReviewFilter = ReviewFilter.ALL,
    queued: Set<String> = emptySet(),
    voice: Boolean = true,
    playing: String? = null,
): ResultUi {
    val estimate = attempt.estimate
    val ids = content.vocab.associateBy({ it.ja to it.kana }, { it.id })
    val labels = listOfNotNull(
        dateText(attempt.finishedAt, zone),
        "lần làm lại".takeIf { attempt.repeat },
        "không tính giờ".takeIf { !attempt.timed },
        "chưa đầy đủ".takeIf { attempt.incomplete },
    )
    val replayed = attempt.sections.sumOf { it.replayed }
    val timedOut = attempt.sections.filter { it.timeUp }.map { it.kind.label }
    return ResultUi(
        headline = when {
            estimate != null -> if (estimate.passed) "Ước tính: đạt" else "Ước tính: chưa đạt"
            attempt.single != null -> attempt.single!!.label
            else -> "Chưa đầy đủ"
        },
        meta = "${attempt.level.name}, ${attempt.kindName()}, ${attempt.title}\n${labels.joinToString(", ")}",
        estimate = estimate?.let { e ->
            EstimateUi(
                e.total,
                e.level.passTotal,
                e.passed,
                ScoreArea.entries.map {
                    AreaUi(
                        if (it == ScoreArea.LANGUAGE) "Kiến thức ngôn ngữ và đọc" else "Nghe",
                        e.points(it), it.max, it.minimum,
                    )
                },
            )
        },
        noEstimate = when {
            estimate != null -> null
            attempt.single != null -> "Chỉ làm một phần nên không ước tính đạt hay không."
            else -> "Không có phần Nghe nên không ước tính đạt hay không."
        },
        remarks = listOfNotNull(
            "Có $replayed câu nghe lại do bị ngắt.".takeIf { replayed > 0 },
            "Hết giờ: ${timedOut.joinToString(", ")}.".takeIf { timedOut.isNotEmpty() },
        ),
        needsWork = Estimate.weakest(attempt)?.let {
            "Phần cần luyện: ${it.kind.label}, đúng ${it.correct}/${it.total} câu."
        },
        counts = attempt.sections.map {
            CountUi(
                it.kind, it.correct, it.total,
                if (attempt.timed) minutesUsed(it.spentMillis) else null,
                it.leftOut, it.timeUp,
            )
        },
        filter = filter,
        items = attempt.review(exam).filter { it.matches(filter) }.map { reviewed ->
            val item = reviewed.item
            val q = item.question
            fun option(i: Int) = if (item.type.spokenOptions) "${i + 1}. ${q.options[i]}" else q.options[i]
            ReviewItemUi(
                id = q.id,
                section = reviewed.kind,
                number = item.number,
                status = reviewed.status,
                flagged = reviewed.flagged,
                instruction = item.group.instruction,
                instructionJa = item.type.japaneseInstruction,
                passage = item.group.passage,
                prompt = q.prompt,
                spokenOptions = if (item.type.spokenOptions) q.options.indices.map(::option) else emptyList(),
                chosen = reviewed.chosen?.takeIf { it in q.options.indices }?.let(::option),
                right = option(q.answer),
                explanation = q.explanation,
                words = q.words.mapNotNull(exam.wordsById::get).map { w ->
                    val cardId = if (w.id in content.vocabById) w.id else ids[w.ja to w.kana] ?: w.id
                    WordUi(
                        cardId, w.ja, w.kana,
                        w.kanji.mapNotNull { it.hv }.joinToString(" ").ifEmpty { null },
                        w.vi, cardId in queued,
                    )
                },
                lesson = q.lesson?.let { id -> content.lesson(id)?.let { id to it.number } },
                script = q.script.map { ScriptUi(speakers.getOrElse(it.speaker) { "" }, it.ja, it.vi) },
                ask = q.ask,
            )
        },
        voice = voice,
        playing = playing,
    )
}
