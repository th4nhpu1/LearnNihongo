package app.learnnihongo.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.exam.ExamNow
import app.learnnihongo.core.exam.ExamPhase
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.data.db.ProgressDatabase
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExamStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val catalog = ExamCatalog.fromAssets(context.assets)
    private var millis = 0L
    private val clock = ExamClock { ExamNow(1_800_000_000_000 + millis, 1_000 + millis, 1) }
    private val opened = mutableListOf<ProgressDatabase>()

    private fun memory() = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java)
        .allowMainThreadQueries()
        .build().also(opened::add)

    private fun file() = ProgressDatabase.open(context, NAME).also(opened::add)

    @After
    fun close() {
        opened.forEach { it.close() }
        context.deleteDatabase(NAME)
    }

    @Test
    fun aRunningExamSurvivesARestartAndItsTimeKeepsRunning() = runBlocking {
        var db = file()
        var store = ExamStore(db, catalog, clock)
        val exam = catalog.exam("n5-1")!!
        store.start(exam, null, timed = true, voice = true, begin = true)
        store.update { s, now -> s.answer("n5-1-s1-q01", 2, now) }
        db.close()
        db = file()
        store = ExamStore(db, catalog, clock)
        millis = 5 * 60_000
        val session = store.session.first()!!
        assertEquals(2, session.current.answers["n5-1-s1-q01"])
        assertEquals(15 * 60_000L, session.remainingMillis(clock.now()))
        millis = 25 * 60_000
        val change = store.update { s, now -> s.tick(now) }
        assertEquals(ExamPhase.BREAK, change.session!!.phase)
    }

    @Test
    fun theLastSectionMovesTheExamIntoTheHistory() = runBlocking {
        val store = ExamStore(file(), catalog, clock)
        val exam = catalog.exam("n5-1")!!
        assertTrue(store.taken.first().isEmpty())
        store.start(exam, SectionKind.VOCAB, timed = true, voice = true, begin = true)
        val id = store.update { s, now -> s.submit(now) }.finished
        assertNotNull(id)
        assertNull(store.session.first())
        assertEquals(id, store.attempts.first().single().id)
        assertEquals("n5-1", store.attempt(id!!)!!.attempt.examId)
        assertEquals(setOf("n5-1"), store.taken.first())
        // The next start of the same set is a repeat; an abandoned one leaves no history.
        assertTrue(store.start(exam, null, timed = true, voice = true, begin = true).repeat)
        store.abandon()
        assertNull(store.session.first())
        assertEquals(1, store.attempts.first().size)
    }

    @Test
    fun aListeningOnlyExamThatLosesItsVoiceIsDropped() = runBlocking {
        val store = ExamStore(file(), catalog, clock)
        store.start(catalog.exam("n5-1")!!, SectionKind.LISTENING, timed = true, voice = true, begin = true)
        val change = store.update { s, _ -> s.leaveOutListening() }
        assertNull(change.session)
        assertNull(change.finished)
        assertTrue(store.attempts.first().isEmpty())
    }

    /** Builds a version 1 file from the exported schema, with progress in it, and opens it with the app's code. */
    @Test
    fun version1KeepsItsDataWhenUpgraded() = runBlocking {
        val schema = JSONObject(File("schemas/app.learnnihongo.data.db.ProgressDatabase/1.json").readText())
            .getJSONObject("database")
        val path = context.getDatabasePath(NAME).apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) old.execSQL(setup.getString(i))
            old.execSQL("INSERT INTO lesson_progress VALUES ('l01', 1)")
            old.execSQL("INSERT INTO review_card VALUES ('v-gakusei', 'RECOGNITION', 'WORD', 2, 20000, NULL)")
            old.version = 1
        }
        val db = file()
        assertEquals("l01", db.dao().lessons().single().lessonId)
        assertEquals(2, db.dao().cards().single().step)
        assertNull(db.examDao().session())
        assertEquals(2, db.openHelper.readableDatabase.version)
    }

    private companion object {
        const val NAME = "exam-test.db"
    }
}
