package app.learnnihongo.ui.profile

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.IntervalLadder
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.SavedAttempt
import app.learnnihongo.data.Settings
import app.learnnihongo.data.backup.BackupData
import app.learnnihongo.data.backup.BackupSummary
import app.learnnihongo.data.backup.Rejection
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.exam.HistoryUi
import app.learnnihongo.ui.exam.historyUi
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.core.exam.ExamAttempt
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.serialization.json.Json

/** An interval this long counts as "đã thuộc" (UC12). */
const val WELL_KNOWN_DAYS = 30

/** A backup older than this gets the reminder to export (UC13). */
const val BACKUP_HINT_DAYS = 30L

/** What the phone allows, read again on every return to the app. */
data class PhoneStatus(
    val microphone: Boolean = false,
    val notifications: Boolean = false,
)

data class SkillStat(val skill: Skill, val name: String, val value: String, val note: String)

/** [opens] is false for a set this app no longer has. */
data class HistoryRow(val entry: HistoryUi, val opens: Boolean)

/** The figures of UC12. */
data class ProgressUi(
    val empty: Boolean,
    val due: Int,
    val days: Int,
    val cards: Int,
    val lessonsCompleted: Int,
    val lessons: Int,
    val fresh: Int,
    val learning: Int,
    val known: Int,
    val skills: List<SkillStat>,
    val history: List<HistoryRow>,
)

enum class Notice(val text: String, val good: Boolean = false) {
    EXPORTED("Đã xuất bản sao lưu.", true),
    EXPORT_FAILED("Chưa xuất được bản sao lưu. Kiểm tra chỗ lưu rồi thử lại."),
    RESTORED("Đã khôi phục bản sao lưu.", true),
    RESTORE_FAILED("Chưa khôi phục được. Tiến độ cũ giữ nguyên."),
    UNDONE("Đã trở về tiến độ trước khi khôi phục.", true),
    UNDO_FAILED("Chưa hoàn tác được. Tiến độ giữ nguyên."),
    NOT_A_BACKUP("Tệp này không phải bản sao lưu LearnNihongo. Tiến độ hiện tại giữ nguyên."),
    DAMAGED("Bản sao lưu bị hỏng hoặc thiếu nội dung. Tiến độ hiện tại giữ nguyên."),
    NEWER_VERSION("Bản sao lưu do phiên bản mới hơn tạo. Cập nhật ứng dụng rồi thử lại."),
    TOO_LARGE("Tệp quá lớn, không phải bản sao lưu LearnNihongo. Tiến độ hiện tại giữ nguyên."),
    UNREADABLE("Không đọc được tệp. Tiến độ hiện tại giữ nguyên."),
}

val Rejection.notice: Notice
    get() = when (this) {
        Rejection.NOT_A_BACKUP -> Notice.NOT_A_BACKUP
        Rejection.DAMAGED -> Notice.DAMAGED
        Rejection.NEWER_VERSION -> Notice.NEWER_VERSION
        Rejection.TOO_LARGE -> Notice.TOO_LARGE
        Rejection.UNREADABLE -> Notice.UNREADABLE
    }

sealed interface ProfileDialog {
    /** UC13 step 7: the backup next to what is on the phone. */
    data class Restore(
        val date: String,
        val backup: BackupSummary,
        val current: BackupSummary,
        val dropsExam: Boolean = false,
    ) : ProfileDialog

    data class Undo(val date: String) : ProfileDialog
}

data class ProfileUi(
    val progress: ProgressUi,
    val settings: Settings,
    /** The lesson that "Ôn ngay", "Vào bài 1" and the set-up screen are opened for. */
    val lessonId: String,
    val lastBackup: String?,
    val backupOld: Boolean,
    /** The day of the restore that can be undone. */
    val undoDate: String?,
    val voice: VoiceState,
    val recognition: RecognizerStatus,
    val phone: PhoneStatus,
    /** The learner just refused the notification permission. */
    val reminderRefused: Boolean = false,
    val notice: Notice? = null,
    val dialog: ProfileDialog? = null,
    val busy: Boolean = false,
    val allHistory: Boolean = false,
) {
    /** Switched on, but Android will not show it (UC15, permission revoked). */
    val reminderBlocked: Boolean get() = settings.reminderOn && !phone.notifications
}

fun dayText(day: LocalDate): String = day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

fun backupOld(last: LocalDate?, today: LocalDate): Boolean =
    last != null && ChronoUnit.DAYS.between(last, today) > BACKUP_HINT_DAYS

private val attemptJson = Json { ignoreUnknownKeys = true }

// A row that cannot be read is skipped, as in the exam room.
private fun decode(row: ExamAttemptRow): SavedAttempt? =
    runCatching { SavedAttempt(row.id, attemptJson.decodeFromString(ExamAttempt.serializer(), row.json)) }.getOrNull()

/** Saved rows of lessons or items this app does not have are left out of the counts. */
fun progressUi(content: Content, data: BackupData, exams: Set<String>, today: LocalDate, zone: ZoneId): ProgressUi {
    val lessons = content.lessons.sortedBy { it.number }
    val ids = lessons.map { it.id }.toSet()
    val parts = data.parts.filter { it.lessonId in ids }

    fun done(part: LessonPart) = parts.filter { it.part == part && it.done }.map { it.lessonId }.toSet()

    /** "3/5 gần nhất" of the score recorded last. */
    fun latest(part: LessonPart): String? = parts
        .filter { it.part == part && it.lastTotal != null }
        .maxByOrNull { it.scoredOn ?: LocalDate.MIN }
        ?.let { "Gần nhất ${it.lastCorrect}/${it.lastTotal}" }

    val points = lessons.sumOf { it.grammar.size }
    val understood = lessons.filter { it.id in done(LessonPart.GRAMMAR) }.sumOf { it.grammar.size }

    fun scored(skill: Skill, name: String, part: LessonPart, has: (app.learnnihongo.core.content.Lesson) -> Boolean, unit: String) =
        SkillStat(skill, name, "${done(part).size}/${lessons.count(has)}", latest(part) ?: unit)

    val phrases = lessons.flatMap { lesson -> lesson.speaking.map { lesson.id to it.id } }.toSet()
    val said = data.phrases.count { it.attempted && (it.lessonId to it.phraseId) in phrases }
    val characters = lessons.flatMap { it.kanji }.mapNotNull { content.kanjiById[it]?.char }.toSet()
    val written = data.writing.filter { it.character in characters }
    val clean = written.filter {
        it.mode == WritingMode.MEMORY && it.mistakes == 0 && it.hintsUsed == 0 && it.skippedStrokes == 0
    }.map { it.character }.toSet()

    // As in the review: a card of a removed lesson is kept but not shown.
    val cards = data.cards.filter { it.itemId in content.vocabById || it.itemId in content.kanjiById }
    val known = cards.count { it.lastReviewed != null && IntervalLadder.DAYS[it.step] >= WELL_KNOWN_DAYS }
    val fresh = cards.count { it.lastReviewed == null }

    return ProgressUi(
        empty = data.isEmpty,
        due = cards.count { it.due <= today },
        days = data.studyDays(zone).size,
        cards = cards.size,
        lessonsCompleted = data.lessons.count { it.completed && it.lessonId in ids },
        lessons = lessons.size,
        fresh = fresh,
        learning = cards.size - fresh - known,
        known = known,
        skills = listOf(
            SkillStat(Skill.GRAMMAR, "Ngữ pháp", "$understood/$points", "mẫu câu"),
            scored(Skill.EXERCISE, "Bài tập", LessonPart.EXERCISES, { it.exercises.isNotEmpty() }, "bài"),
            scored(Skill.READING, "Đọc", LessonPart.READING, { true }, "bài đọc"),
            scored(Skill.LISTENING, "Nghe", LessonPart.LISTENING, { true }, "bài nghe"),
            SkillStat(Skill.SPEAKING, "Nói", "$said/${phrases.size}", "câu đã luyện"),
            SkillStat(
                Skill.WRITING, "Viết", "${written.map { it.character }.toSet().size}/${characters.size}",
                "chữ, ${clean.size} viết sạch",
            ),
        ),
        history = data.attempts
            .sortedWith(compareByDescending<ExamAttemptRow> { it.finishedAt }.thenByDescending { it.id })
            .mapNotNull(::decode)
            .map { HistoryRow(historyUi(it, zone), it.attempt.examId in exams) },
    )
}
