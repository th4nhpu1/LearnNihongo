@file:UseSerializers(DaySerializer::class)

package app.learnnihongo.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.SelfAssessment
import java.time.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** A day as in the database; also how a backup file writes it. */
object DaySerializer : KSerializer<LocalDate> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Day", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeLong(value.toEpochDay())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.ofEpochDay(decoder.decodeLong())
}

/** Days are stored as days since 1970-01-01. Enums are stored by name, so never rename a constant. */
class Converters {
    @TypeConverter
    fun fromDay(day: LocalDate?): Long? = day?.toEpochDay()

    @TypeConverter
    fun toDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)
}

/**
 * The rows are also what a backup file holds (data/backup): renaming a field needs a new backup version.
 * A row exists once the lesson was touched.
 */
@Serializable
@Entity(tableName = "lesson_progress")
data class LessonRow(
    @PrimaryKey val lessonId: String,
    val completed: Boolean,
)

@Serializable
@Entity(tableName = "part_progress", primaryKeys = ["lessonId", "part"])
data class PartRow(
    val lessonId: String,
    val part: LessonPart,
    val done: Boolean,
    val lastCorrect: Int?,
    val lastTotal: Int?,
    val bestCorrect: Int?,
    val bestTotal: Int?,
    /** Study day of the last score. */
    val scoredOn: LocalDate?,
)

@Serializable
@Entity(tableName = "review_card", primaryKeys = ["itemId", "direction"])
data class CardRow(
    val itemId: String,
    val direction: Direction,
    val kind: ItemKind,
    val step: Int,
    val due: LocalDate,
    val lastReviewed: LocalDate?,
)

/** At most one row, [id] 0: the current or just finished review session. */
@Serializable
@Entity(tableName = "review_session")
data class SessionRow(
    val day: LocalDate,
    @PrimaryKey val id: Int = 0,
)

@Serializable
@Entity(tableName = "review_queue")
data class QueueRow(
    @PrimaryKey val position: Int,
    val itemId: String,
    val direction: Direction,
    val relearn: Boolean,
)

/** One grade, with the card as it was before it. */
@Serializable
@Entity(tableName = "review_log")
data class LogRow(
    @PrimaryKey val seq: Int,
    val itemId: String,
    val direction: Direction,
    val relearn: Boolean,
    val grade: Grade,
    val beforeKind: ItemKind,
    val beforeStep: Int,
    val beforeDue: LocalDate,
    val beforeLastReviewed: LocalDate?,
    val startedRecallItemId: String?,
    val startedRecallDirection: Direction?,
)

/** How many cards were graded on a study day. Outlives the session log. */
@Serializable
@Entity(tableName = "review_day")
data class ReviewDayRow(
    @PrimaryKey val day: LocalDate,
    val grades: Int,
)

/** One question of a lesson's exercise session. [firstCorrect] is null until first answered. */
@Serializable
@Entity(tableName = "exercise_question", primaryKeys = ["lessonId", "position"])
data class ExerciseRow(
    val lessonId: String,
    val position: Int,
    val questionId: String,
    val grammarId: String,
    val firstCorrect: Boolean?,
    val retried: Boolean,
)

/** The current attempt at a reading or listening; [part] is READING or LISTENING. */
@Serializable
@Entity(tableName = "comprehension", primaryKeys = ["lessonId", "part"])
data class ComprehensionRow(
    val lessonId: String,
    val part: LessonPart,
    val checked: Boolean,
    val sawTranslationEarly: Boolean,
    val position: Int,
)

@Serializable
@Entity(tableName = "comprehension_answer", primaryKeys = ["lessonId", "part", "questionId"])
data class AnswerRow(
    val lessonId: String,
    val part: LessonPart,
    val questionId: String,
    val chosen: Int,
)

@Serializable
@Entity(tableName = "tapped_word", primaryKeys = ["lessonId", "part", "vocabId"])
data class TappedRow(
    val lessonId: String,
    val part: LessonPart,
    val vocabId: String,
    /** Order of first tap. */
    val position: Int,
)

/** One character written to its last stroke. */
@Serializable
@Entity(tableName = "writing_result")
data class WritingRow(
    val character: String,
    val mode: WritingMode,
    val mistakes: Int,
    val hintsUsed: Int,
    val skippedStrokes: Int,
    val day: LocalDate,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

@Serializable
@Entity(tableName = "speaking_phrase", primaryKeys = ["lessonId", "phraseId"])
data class PhraseRow(
    val lessonId: String,
    val phraseId: String,
    val attempted: Boolean,
    val mismatches: Int,
    val hasUnrecognized: Boolean,
    val assessment: SelfAssessment?,
    val day: LocalDate,
)

/** At most one row, [id] 0. */
@Serializable
@Entity(tableName = "last_opened")
data class LastOpenedRow(
    val lessonId: String,
    val part: LessonPart?,
    val position: Int,
    @PrimaryKey val id: Int = 0,
)
