package app.learnnihongo.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** At most one row, [id] 0: the running exam, as the JSON of core's ExamSession. */
@Entity(tableName = "exam_session")
data class ExamSessionRow(
    val json: String,
    @PrimaryKey val id: Int = 0,
)

/** A finished exam, as the JSON of core's ExamAttempt. */
@Serializable
@Entity(tableName = "exam_attempt")
data class ExamAttemptRow(
    val examId: String,
    val finishedAt: Long,
    val json: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

/** A set that was started once, also if that attempt was abandoned. */
@Serializable
@Entity(tableName = "exam_taken")
data class ExamTakenRow(@PrimaryKey val examId: String)

@Dao
interface ExamDao {
    @Query("SELECT * FROM exam_session WHERE id = 0")
    suspend fun session(): ExamSessionRow?

    @Query("SELECT * FROM exam_session WHERE id = 0")
    fun sessionChanges(): Flow<ExamSessionRow?>

    @Upsert
    suspend fun put(row: ExamSessionRow)

    @Query("DELETE FROM exam_session")
    suspend fun deleteSession()

    @Insert
    suspend fun insert(row: ExamAttemptRow): Long

    @Query("SELECT * FROM exam_attempt ORDER BY finishedAt DESC, id DESC")
    fun attemptChanges(): Flow<List<ExamAttemptRow>>

    @Query("SELECT * FROM exam_attempt WHERE id = :id")
    suspend fun attempt(id: Long): ExamAttemptRow?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: ExamTakenRow)

    @Query("SELECT examId FROM exam_taken")
    fun takenChanges(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM exam_taken WHERE examId = :examId")
    suspend fun timesTaken(examId: String): Int
}

/** Version 2 only adds the exam room's tables. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `exam_session` (`json` TEXT NOT NULL, `id` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `exam_attempt` (`examId` TEXT NOT NULL, `finishedAt` INTEGER NOT NULL, " +
                "`json` TEXT NOT NULL, `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)",
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS `exam_taken` (`examId` TEXT NOT NULL, PRIMARY KEY(`examId`))")
    }
}
