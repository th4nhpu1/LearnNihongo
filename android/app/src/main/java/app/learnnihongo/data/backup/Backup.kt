package app.learnnihongo.data.backup

import app.learnnihongo.core.exam.Exam
import app.learnnihongo.core.exam.ExamAttempt
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.IntervalLadder
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.Settings
import app.learnnihongo.data.db.AnswerRow
import app.learnnihongo.data.db.CardRow
import app.learnnihongo.data.db.ComprehensionRow
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.data.db.ExamTakenRow
import app.learnnihongo.data.db.ExerciseRow
import app.learnnihongo.data.db.LastOpenedRow
import app.learnnihongo.data.db.LessonRow
import app.learnnihongo.data.db.LogRow
import app.learnnihongo.data.db.PartRow
import app.learnnihongo.data.db.PhraseRow
import app.learnnihongo.data.db.QueueRow
import app.learnnihongo.data.db.ReviewDayRow
import app.learnnihongo.data.db.SessionRow
import app.learnnihongo.data.db.TappedRow
import app.learnnihongo.data.db.WritingRow
import app.learnnihongo.device.Speed
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The settings a backup carries. What belongs to the phone (permissions, last backup) stays out. */
@Serializable
data class BackupSettings(
    val alwaysShowFurigana: Boolean = false,
    val reduceMotion: Boolean? = null,
    val speechSpeed: Speed = Speed.NORMAL,
    val reminderOn: Boolean = false,
    val reminderMinutes: Int = Settings.DEFAULT_REMINDER_MINUTES,
    val cardsPerSession: Int = Settings.DEFAULT_CARDS,
    val soundEffects: Boolean = true,
)

fun Settings.forBackup() = BackupSettings(
    alwaysShowFurigana, reduceMotion, speechSpeed, reminderOn, reminderMinutes, cardsPerSession,
    soundEffects,
)

/** Everything the learner has done: one list for each saved table, and the settings. */
@Serializable
data class BackupData(
    val lessons: List<LessonRow>,
    val parts: List<PartRow>,
    val cards: List<CardRow>,
    val sessions: List<SessionRow>,
    val queue: List<QueueRow>,
    val log: List<LogRow>,
    val reviewDays: List<ReviewDayRow>,
    val exercises: List<ExerciseRow>,
    val comprehensions: List<ComprehensionRow>,
    val answers: List<AnswerRow>,
    val tapped: List<TappedRow>,
    val writing: List<WritingRow>,
    val phrases: List<PhraseRow>,
    val lastOpened: List<LastOpenedRow>,
    val attempts: List<ExamAttemptRow>,
    val taken: List<ExamTakenRow>,
    val settings: BackupSettings,
) {
    /** Nothing was studied: there is nothing to show or to export. */
    val isEmpty: Boolean
        get() = lessons.isEmpty() && parts.isEmpty() && cards.isEmpty() && reviewDays.isEmpty() &&
            exercises.isEmpty() && comprehensions.isEmpty() && writing.isEmpty() && phrases.isEmpty() &&
            attempts.isEmpty()

    /**
     * The study days that left a trace. Marking a part learned saves no date of its own, so the day a
     * card was queued stands for it.
     */
    fun studyDays(zone: ZoneId): Set<LocalDate> = buildSet {
        reviewDays.forEach { add(it.day) }
        parts.forEach { it.scoredOn?.let(::add) }
        writing.forEach { add(it.day) }
        phrases.forEach { add(it.day) }
        cards.forEach {
            val reviewed = it.lastReviewed
            if (reviewed != null) {
                add(reviewed)
            } else if (it.step == 0) {
                add(it.due.minusDays(1))
            }
        }
        attempts.forEach {
            val time = Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDateTime()
            add(time.minusHours(StudyCalendar.DAY_START_HOUR).toLocalDate())
        }
    }

    fun summary(zone: ZoneId) = BackupSummary(
        lessonsCompleted = lessons.count { it.completed },
        daysStudied = studyDays(zone).size,
        cards = cards.size,
        attempts = attempts.size,
    )
}

data class BackupSummary(val lessonsCompleted: Int, val daysStudied: Int, val cards: Int, val attempts: Int)

/** A backup that was read and passed every check. */
data class BackupDocument(val createdAt: Long, val data: BackupData)

enum class Rejection { NOT_A_BACKUP, DAMAGED, NEWER_VERSION, TOO_LARGE, UNREADABLE }

sealed interface ReadResult {
    data class Ready(val document: BackupDocument) : ReadResult

    data class Rejected(val reason: Rejection) : ReadResult
}

/**
 * The backup file: JSON with a format name, a version and a checksum of the data. The file comes from
 * outside the app, so everything in it is checked before any of it is used.
 */
object BackupFormat {
    const val NAME = "learnnihongo-backup"

    /** Raise it when [BackupData] changes, and convert the older versions in [read]. */
    const val VERSION = 1

    /** Far above what years of study produce. */
    const val MAX_BYTES = 10 * 1024 * 1024

    private const val MAX_DEPTH = 16
    private const val MAX_ROWS = 100_000
    private const val MAX_TEXT = 200
    private const val MAX_COUNT = 1_000_000
    private const val MAX_TIME = 7_258_118_400_000 // the year 2200
    private val DAYS = LocalDate.of(1970, 1, 1)..LocalDate.of(2200, 1, 1)

    private val json = Json { encodeDefaults = true }
    private val lenient = Json { ignoreUnknownKeys = true }

    fun encode(data: BackupData, createdAt: Long): ByteArray {
        val body = json.encodeToJsonElement(BackupData.serializer(), data)
        val file = buildJsonObject {
            put("format", NAME)
            put("version", VERSION)
            put("createdAt", createdAt)
            put("checksum", checksum(body))
            put("data", body)
        }
        return file.toString().toByteArray()
    }

    /** [exams] are those of this app, to check the answers of finished attempts against. */
    fun read(bytes: ByteArray, exams: List<Exam>): ReadResult {
        if (bytes.size > MAX_BYTES) return rejected(Rejection.TOO_LARGE)
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
        } catch (_: CharacterCodingException) {
            return rejected(broken(String(bytes, Charsets.UTF_8)))
        }
        // The parser and the checksum walk the tree: a file of nested brackets must not reach them.
        if (depth(text) > MAX_DEPTH) return rejected(broken(text))
        val file = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: IllegalArgumentException) {
            return rejected(broken(text))
        }
        if (file == null || (file["format"] as? JsonPrimitive)?.content != NAME) return rejected(Rejection.NOT_A_BACKUP)
        val version = (file["version"] as? JsonPrimitive)?.content?.toLongOrNull()
        // Before anything else is looked at: a newer version may be laid out differently.
        if (version != null && version > VERSION) return rejected(Rejection.NEWER_VERSION)
        // There is no version before 1, so there is nothing to convert yet.
        if (version != VERSION.toLong()) return rejected(Rejection.DAMAGED)
        return try {
            val body = requireNotNull(file["data"])
            require((file["checksum"] as? JsonPrimitive)?.content == checksum(body))
            val createdAt = requireNotNull((file["createdAt"] as? JsonPrimitive)?.content?.toLongOrNull())
            require(createdAt in 0..MAX_TIME)
            val data = json.decodeFromJsonElement(BackupData.serializer(), body)
            check(data, exams)
            ReadResult.Ready(BackupDocument(createdAt, data))
        } catch (_: RuntimeException) {
            // SerializationException, a failed require, a day outside what LocalDate holds.
            rejected(Rejection.DAMAGED)
        }
    }

    private fun rejected(reason: Rejection) = ReadResult.Rejected(reason)

    /** Text that cannot be parsed: a cut off backup names itself near the start. */
    private fun broken(text: String) = if (NAME in text.take(200)) Rejection.DAMAGED else Rejection.NOT_A_BACKUP

    private fun checksum(data: JsonElement): String =
        MessageDigest.getInstance("SHA-256").digest(data.toString().toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun depth(text: String): Int {
        var depth = 0
        var deepest = 0
        var inString = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inString) {
                if (c == '\\') i++ else if (c == '"') inString = false
            } else {
                when (c) {
                    '"' -> inString = true
                    '{', '[' -> deepest = maxOf(deepest, ++depth)
                    '}', ']' -> depth--
                }
            }
            i++
        }
        return deepest
    }

    private fun <T> unique(rows: List<T>, key: (T) -> Any) {
        require(rows.size <= MAX_ROWS)
        require(rows.mapTo(HashSet(), key).size == rows.size)
    }

    private fun text(vararg values: String?) = values.forEach { require(it == null || it.length <= MAX_TEXT) }

    private fun day(vararg values: LocalDate?) = values.forEach { require(it == null || it in DAYS) }

    private fun count(vararg values: Int) = values.forEach { require(it in 0..MAX_COUNT) }

    private fun score(correct: Int?, total: Int?) {
        if (correct == null && total == null) return
        require(correct != null && total != null && total in 1..MAX_COUNT && correct in 0..total)
    }

    private fun step(value: Int) = require(value in IntervalLadder.DAYS.indices)

    /**
     * Unknown lesson, item and exam ids are kept: they may belong to a lesson added later, and the screens
     * pass over them. What would break a screen or the database is refused.
     */
    private fun check(data: BackupData, exams: List<Exam>) = with(data) {
        unique(lessons) { it.lessonId }
        lessons.forEach { text(it.lessonId) }

        unique(parts) { it.lessonId to it.part }
        parts.forEach {
            text(it.lessonId)
            day(it.scoredOn)
            score(it.lastCorrect, it.lastTotal)
            score(it.bestCorrect, it.bestTotal)
        }

        unique(cards) { it.itemId to it.direction }
        cards.forEach {
            text(it.itemId)
            step(it.step)
            day(it.due, it.lastReviewed)
        }
        val keys = cards.mapTo(HashSet()) { it.itemId to it.direction }

        require(sessions.size <= 1)
        sessions.forEach {
            require(it.id == 0)
            day(it.day)
        }
        require(sessions.isNotEmpty() || (queue.isEmpty() && log.isEmpty()))
        unique(queue) { it.position }
        queue.forEach {
            count(it.position)
            require((it.itemId to it.direction) in keys)
        }
        unique(log) { it.seq }
        log.forEachIndexed { index, it ->
            // Undo counts on the entries being numbered from 0 without gaps.
            require(it.seq == index)
            require((it.itemId to it.direction) in keys)
            step(it.beforeStep)
            day(it.beforeDue, it.beforeLastReviewed)
            require((it.startedRecallItemId == null) == (it.startedRecallDirection == null))
            text(it.startedRecallItemId)
        }

        unique(reviewDays) { it.day }
        reviewDays.forEach {
            day(it.day)
            require(it.grades in 1..MAX_COUNT)
        }

        unique(exercises) { it.lessonId to it.position }
        exercises.forEach {
            text(it.lessonId, it.questionId, it.grammarId)
            count(it.position)
        }

        unique(comprehensions) { it.lessonId to it.part }
        comprehensions.forEach {
            text(it.lessonId)
            require(it.part == LessonPart.READING || it.part == LessonPart.LISTENING)
            count(it.position)
        }
        unique(answers) { Triple(it.lessonId, it.part, it.questionId) }
        answers.forEach {
            text(it.lessonId, it.questionId)
            count(it.chosen)
        }
        unique(tapped) { Triple(it.lessonId, it.part, it.vocabId) }
        tapped.forEach {
            text(it.lessonId, it.vocabId)
            count(it.position)
        }

        unique(writing) { it.id }
        writing.forEach {
            require(it.id > 0 && it.id < Int.MAX_VALUE)
            text(it.character)
            count(it.mistakes, it.hintsUsed, it.skippedStrokes)
            day(it.day)
        }

        unique(phrases) { it.lessonId to it.phraseId }
        phrases.forEach {
            text(it.lessonId, it.phraseId)
            count(it.mismatches)
            day(it.day)
        }

        require(lastOpened.size <= 1)
        lastOpened.forEach {
            require(it.id == 0)
            text(it.lessonId)
            count(it.position)
        }

        unique(attempts) { it.id }
        attempts.forEach { checkAttempt(it, exams) }

        unique(taken) { it.examId }
        taken.forEach { text(it.examId) }

        require(settings.reminderMinutes in Settings.MINUTES)
        require(settings.cardsPerSession in Settings.CARDS)
    }

    private fun checkAttempt(row: ExamAttemptRow, exams: List<Exam>) {
        require(row.id > 0 && row.id < Int.MAX_VALUE)
        require(row.finishedAt in 0..MAX_TIME)
        text(row.examId)
        require(depth(row.json) <= MAX_DEPTH)
        val attempt = lenient.decodeFromString(ExamAttempt.serializer(), row.json)
        require(attempt.examId == row.examId && attempt.finishedAt == row.finishedAt)
        text(attempt.title)
        require(attempt.sections.isNotEmpty())
        unique(attempt.sections) { it.kind }
        val exam = exams.firstOrNull { it.id == attempt.examId }
        attempt.sections.forEach { section ->
            require(section.total in 1..1_000 && section.correct in 0..section.total)
            require(section.spentMillis in 0..MAX_TIME)
            count(section.replayed)
            require(section.answers.values.all { it in 0..99 })
            if (exam != null) {
                require(exam.sections.any { it.kind == section.kind })
                val options = exam.questions(section.kind).associate { it.question.id to it.question.options.size }
                // The result screen looks the chosen option up.
                require(section.answers.all { (id, chosen) -> chosen < (options[id] ?: Int.MAX_VALUE) })
            }
        }
    }
}
