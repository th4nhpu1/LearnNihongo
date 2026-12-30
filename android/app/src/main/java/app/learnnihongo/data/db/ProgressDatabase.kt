package app.learnnihongo.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Study progress. A change of any table needs a higher version and a migration: there is
 * deliberately no destructive fallback, so a missing migration fails instead of erasing progress.
 */
@Database(
    version = 2,
    exportSchema = true,
    entities = [
        LessonRow::class, PartRow::class,
        CardRow::class, SessionRow::class, QueueRow::class, LogRow::class, ReviewDayRow::class,
        ExerciseRow::class,
        ComprehensionRow::class, AnswerRow::class, TappedRow::class,
        WritingRow::class, PhraseRow::class, LastOpenedRow::class,
        ExamSessionRow::class, ExamAttemptRow::class, ExamTakenRow::class,
    ],
)
@TypeConverters(Converters::class)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun dao(): ProgressDao

    abstract fun examDao(): ExamDao

    abstract fun backupDao(): BackupDao

    companion object {
        const val NAME = "progress.db"

        /** Create once per process. */
        fun open(context: Context, name: String = NAME): ProgressDatabase =
            Room.databaseBuilder(context.applicationContext, ProgressDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
