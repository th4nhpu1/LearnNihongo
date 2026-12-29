package app.learnnihongo.ui.profile

import android.net.Uri
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.data.Settings
import app.learnnihongo.data.db.CardRow
import app.learnnihongo.data.backup.BackupFormat
import app.learnnihongo.data.backup.BackupWorld
import app.learnnihongo.data.backup.TODAY
import app.learnnihongo.data.db.ExamSessionRow
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Speed
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.study.bundled
import app.learnnihongo.ui.study.bundledJson
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.ui.theme.Skill
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ProfileViewModelTest {
    private val world = BackupWorld()
    private val collectors = CoroutineScope(Dispatchers.Main)
    private val file: Uri = Uri.parse("content://test/backup.json")
    private var phone = PhoneStatus()

    @After
    fun close() {
        collectors.cancel()
        app.learnnihongo.ui.study.settle()
        world.close()
    }

    private fun model() = ProfileViewModel(
        ContentRepository(::bundledJson, extraWords = world.exams::words), world.backup, world.settings, world.exams,
        FakeSpeaker(), FakeRecognizer(), world.calendar, flowOf(TODAY), { phone },
        { world.db.examDao().session() != null },
    ) { ZoneOffset.UTC }.also { model -> collectors.launch { model.state.collect {} } }

    @Test
    fun nothingStudiedYetIsAnEmptyState() {
        val ui = model().state.await()
        assertTrue(ui.progress.empty)
        assertEquals(bundled.lessons.minBy { it.number }.id, ui.lessonId)
        assertNull(ui.lastBackup)
        assertTrue(ui.progress.history.isEmpty())
    }

    @Test
    fun theFiguresComeFromWhatIsSaved() {
        world.study()
        val progress = model().state.await().progress
        assertEquals(1, progress.due)
        assertEquals(3, progress.cards)
        // Never reviewed; reviewed with 3 days; reviewed with 30 days.
        assertEquals(Triple(1, 1, 1), Triple(progress.fresh, progress.learning, progress.known))
        val skills = progress.skills.associateBy { it.skill }
        assertEquals("Gần nhất 1/2", skills.getValue(Skill.READING).note)
        assertTrue(skills.getValue(Skill.SPEAKING).value.startsWith("1/"))
        assertTrue(skills.getValue(Skill.WRITING).value.startsWith("1/"))
        assertEquals("chữ, 1 viết sạch", skills.getValue(Skill.WRITING).note)
        assertEquals(1, progress.history.size)
        assertTrue(progress.history.single().opens)
    }

    @Test
    fun cardsOfALessonNoLongerThereAreNotCounted() {
        world.study()
        runBlocking { world.db.dao().putCards(listOf(CardRow("v-removed", Direction.RECOGNITION, ItemKind.WORD, 0, TODAY, null))) }
        val progress = model().state.await().progress
        assertEquals(1, progress.due)
        assertEquals(3, progress.cards)
        assertEquals(1, progress.fresh)
    }

    @Test
    fun aCancelledPickerChangesNothing() {
        world.study()
        val model = model()
        val before = world.snapshot()
        model.state.await()
        model.export(null)
        model.pick(null)
        app.learnnihongo.ui.study.settle()
        val ui = model.state.await()
        assertNull(ui.notice)
        assertNull(ui.dialog)
        assertNull(ui.lastBackup)
        assertEquals(before, world.snapshot())
    }

    @Test
    fun exportSuggestsADatedNameAndShowsTheBackupDate() {
        world.study()
        val model = model()
        model.state.await()
        assertEquals("LearnNihongo-sao-luu-2026-03-10.json", model.fileName())

        world.files.failWrite = true
        model.export(file)
        val failed = model.state.await { it.notice == Notice.EXPORT_FAILED }
        assertNull(failed.lastBackup)

        world.files.failWrite = false
        model.export(file)
        val done = model.state.await { it.notice == Notice.EXPORTED && it.lastBackup != null }
        assertEquals("10/03/2026", done.lastBackup)
        assertTrue(!done.backupOld)
    }

    @Test
    fun theReminderToExportComesAfterThirtyDays() {
        runBlocking { world.settings.setLastBackup(TODAY.minusDays(30)) }
        assertTrue(!model().state.await().backupOld)
        runBlocking { world.settings.setLastBackup(TODAY.minusDays(31)) }
        assertTrue(model().state.await().backupOld)
    }

    @Test
    fun aRestoreComparesAsksAndCanBeUndone() {
        world.study()
        val bytes = BackupFormat.encode(world.snapshot(), world.clock.millis())
        world.files.saved[file] = bytes
        runBlocking {
            world.dao.deleteCards()
            world.dao.deleteQueue()
            world.dao.deleteLog()
            world.db.examDao().put(ExamSessionRow("{}"))
        }
        val before = world.snapshot()
        val model = model()
        model.state.await()

        model.pick(file)
        val asked = model.state.await { it.dialog != null }.dialog as ProfileDialog.Restore
        assertEquals("10/03/2026", asked.date)
        assertEquals(3, asked.backup.cards)
        assertEquals(0, asked.current.cards)
        assertTrue(asked.dropsExam)

        // Not confirmed: nothing changes.
        model.dismiss()
        model.confirmRestore()
        app.learnnihongo.ui.study.settle()
        assertEquals(before, world.snapshot())

        model.pick(file)
        model.state.await { it.dialog != null }
        model.confirmRestore()
        model.state.await { it.notice == Notice.RESTORED && it.undoDate != null && it.progress.cards == 3 }

        model.askUndo()
        model.state.await { it.dialog is ProfileDialog.Undo }
        model.confirmUndo()
        model.state.await { it.notice == Notice.UNDONE && it.undoDate == null && it.progress.cards == 0 }
    }

    @Test
    fun aRejectedFileSaysWhy() {
        val model = model()
        model.state.await()
        world.files.saved[file] = "hello".toByteArray()
        model.pick(file)
        model.state.await { it.notice == Notice.NOT_A_BACKUP && it.dialog == null }
        world.files.saved[file] = """{"format":"learnnihongo-backup","version":7}""".toByteArray()
        model.pick(file)
        model.state.await { it.notice == Notice.NEWER_VERSION }
    }

    @Test
    fun settingsAreSavedAndShownAtOnce() {
        val model = model()
        model.state.await()
        model.setFurigana(true)
        model.setSpeed(Speed.SLOW)
        model.setReminderTime(6, 45)
        model.stepCards(-1)
        val ui = model.state.await { it.settings.cardsPerSession == 40 }
        assertEquals(true, ui.settings.alwaysShowFurigana)
        assertEquals(Speed.SLOW, ui.settings.speechSpeed)
        assertEquals(405, ui.settings.reminderMinutes)
        repeat(10) { model.stepCards(-1) }
        model.state.await { it.settings.cardsPerSession == Settings.CARDS.first }
    }

    @Test
    fun aRefusedPermissionLeavesTheReminderOffAndSaysWhy() {
        val model = model()
        model.state.await()
        model.reminderRefused()
        val ui = model.state.await { it.reminderRefused }
        assertTrue(!ui.settings.reminderOn)
        assertTrue(!runBlocking { world.settings.settings.first().reminderOn })
    }

    @Test
    fun aPermissionTakenAwayShowsTheReminderAsNotWorking() {
        val model = model()
        model.state.await()
        phone = PhoneStatus(notifications = true)
        model.setReminder(true)
        assertTrue(!model.state.await { it.settings.reminderOn }.reminderBlocked)
        phone = PhoneStatus(notifications = false)
        model.resumed()
        assertTrue(model.state.await { it.reminderBlocked }.reminderBlocked)
    }
}
