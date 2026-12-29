package app.learnnihongo.ui.profile

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import app.learnnihongo.data.Settings
import app.learnnihongo.data.backup.BackupData
import app.learnnihongo.data.backup.BackupSummary
import app.learnnihongo.data.backup.BackupWorld
import app.learnnihongo.data.backup.TODAY
import app.learnnihongo.data.db.ExamAttemptRow
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.study.bundled
import app.learnnihongo.ui.theme.LearnNihongoTheme
import java.io.File
import java.time.ZoneOffset
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** [scroll] moves the screen by that many pixels; [at] brings the text with that wording to the top. */
private class Shot(val name: String, val ui: ProfileUi, val scroll: Float = 0f, val at: String? = null)

private const val END = 100_000f

/** Draws every state of S12 to build/screens/profile-<size>/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class ProfileScreenshotTest {
    private val compose = createAndroidComposeRule<ComponentActivity>()

    // The font scale has to be set before the activity starts.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(
        TestRule { base, description ->
            object : org.junit.runners.model.Statement() {
                override fun evaluate() {
                    RuntimeEnvironment.setFontScale(if (description.methodName.endsWith("150")) 1.5f else 1f)
                    base.evaluate()
                }
            }
        },
    ).around(compose)

    private val world = BackupWorld()

    @After
    fun close() = world.close()

    @Test
    @Config(qualifiers = "w384dp-h832dp-xhdpi")
    fun at384x832x100() = draw("384-100")

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun at360x740x150() = draw("360-150")

    private fun ui(data: BackupData, settings: Settings = Settings()) = ProfileUi(
        progress = progressUi(bundled, data, setOf("n5-1"), TODAY, ZoneOffset.UTC),
        settings = settings,
        lessonId = "l01",
        lastBackup = "04/03/2026",
        backupOld = false,
        undoDate = null,
        voice = VoiceState.READY,
        recognition = RecognizerStatus.READY,
        phone = PhoneStatus(microphone = true, notifications = true),
    )

    private fun shots(): List<Shot> {
        val none = ui(world.snapshot()).copy(lastBackup = null, phone = PhoneStatus())
        world.study()
        val saved = world.snapshot()
        // Large figures and a longer history, as after some months of study.
        val card = saved.cards.first()
        val attempt = saved.attempts.single()
        val many = saved.copy(
            cards = (1..142).map {
                card.copy(itemId = "w$it", step = it % 7, due = TODAY.minusDays((it % 8).toLong()), lastReviewed = TODAY.takeIf { _ -> it % 5 != 0 })
            },
            attempts = (1L..5L).map { ExamAttemptRow(attempt.examId, attempt.finishedAt, attempt.json, it) },
        )
        val full = ui(saved, Settings(reminderOn = true))
        val summary = BackupSummary(1, 12, 90, 2)
        return listOf(
            Shot("filled", full),
            Shot("mid", full, 560f),
            Shot("settings", full, at = "Cài đặt"),
            Shot("settings-lower", full, at = "Tốc độ đọc"),
            Shot("device", full, at = "Giọng nói và quyền"),
            Shot("history", full, at = "Bài thi thử đã làm"),
            Shot("end", full, END),
            Shot("many", ui(many)),
            Shot("many-history", ui(many).copy(allHistory = true), at = "Bài thi thử đã làm"),
            Shot("empty", none),
            Shot("empty-end", none, END),
            Shot("exported", full.copy(notice = Notice.EXPORTED), END),
            Shot("restored", full.copy(notice = Notice.RESTORED, undoDate = "10/03/2026"), END),
            Shot("rejected", full.copy(notice = Notice.NEWER_VERSION), END),
            Shot("export-failed", full.copy(notice = Notice.EXPORT_FAILED, backupOld = true, lastBackup = "01/01/2026"), END),
            Shot("restore-dialog", full.copy(dialog = ProfileDialog.Restore("04/03/2026", summary, saved.summary(ZoneOffset.UTC), true))),
            Shot("undo-dialog", full.copy(dialog = ProfileDialog.Undo("10/03/2026"))),
            Shot(
                "reminder-refused",
                full.copy(settings = Settings(), reminderRefused = true, phone = PhoneStatus()), at = "Cài đặt",
            ),
            Shot("reminder-blocked", full.copy(phone = PhoneStatus(microphone = true)), at = "Cài đặt"),
            Shot(
                "no-voice",
                full.copy(voice = VoiceState.NO_VOICE, recognition = RecognizerStatus.PACK_MISSING, phone = PhoneStatus()),
                at = "Giọng nói và quyền",
            ),
            Shot(
                "settings-changed",
                full.copy(settings = Settings(alwaysShowFurigana = true, speechSpeed = app.learnnihongo.device.Speed.SLOW, cardsPerSession = 200)),
                at = "Cài đặt",
            ),
        )
    }

    private fun draw(folder: String) {
        val shots = shots()
        // A folder of its own: the study screenshot test empties build/screens/<size>.
        val out = File("build/screens/profile-$folder").apply {
            deleteRecursively()
            mkdirs()
        }
        var current by mutableStateOf<Shot?>(null)
        compose.setContent {
            LearnNihongoTheme(reducedMotion = true) {
                current?.let { shot -> key(shot.name) { ProfileScreen(shot.ui, ProfileActions(), app.learnnihongo.ui.MainTabs, 4) } }
            }
        }
        for (shot in shots) {
            current = shot
            compose.waitForIdle()
            if (shot.scroll != 0f) {
                compose.onAllNodes(hasScrollAction())[0]
                    .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, shot.scroll) }
                compose.waitForIdle()
            }
            shot.at?.let { text ->
                val y = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y
                compose.onAllNodes(hasScrollAction())[0]
                    .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y - 80f) }
                compose.waitForIdle()
            }
            // Drawn by hand: captureToImage waits for a frame that an unchanged window never gets.
            val view = compose.runOnUiThread {
                if (shot.ui.dialog != null) ShadowDialog.getLatestDialog().window!!.decorView else compose.activity.window.decorView
            }
            compose.runOnUiThread {
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, "${shot.name}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
