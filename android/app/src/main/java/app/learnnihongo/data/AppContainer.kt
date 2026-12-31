package app.learnnihongo.data

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.lessonpack.KanjiDataFile
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.core.srs.StudyStreak
import app.learnnihongo.data.backup.AndroidBackupFiles
import app.learnnihongo.data.backup.BackupStore
import app.learnnihongo.data.db.ProgressDatabase
import app.learnnihongo.data.db.RoomProgressRepository
import app.learnnihongo.data.lessonpack.LessonStore
import app.learnnihongo.device.AndroidAudioSession
import app.learnnihongo.device.AndroidMainThread
import app.learnnihongo.device.AndroidRecognitionPlatform
import app.learnnihongo.device.AndroidRecorderPlatform
import app.learnnihongo.device.AndroidSoundEffects
import app.learnnihongo.device.AndroidTtsFactory
import app.learnnihongo.device.Availability
import app.learnnihongo.device.DeviceAvailability
import app.learnnihongo.device.DeviceRecognizer
import app.learnnihongo.device.DeviceRecorder
import app.learnnihongo.device.DeviceSpeaker
import app.learnnihongo.device.Recognizer
import app.learnnihongo.device.Recorder
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import app.learnnihongo.reminder.Reminders
import app.learnnihongo.ui.today.todayState
import app.learnnihongo.widget.StudyWidgets
import app.learnnihongo.widget.WidgetState
import app.learnnihongo.widget.widgetState
import java.io.File
import java.io.FileNotFoundException
import java.time.Clock
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/** The app's few shared objects, created by hand. One per process. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class AppContainer(context: Context) {
    private val app = context.applicationContext as Application
    private val assets = app.assets

    /** The bundled mock exams. */
    val exams = ExamCatalog.fromAssets(assets)

    private fun readContent(name: String): String? =
        try {
            assets.open("content/$name").bufferedReader().use { it.readText() }
        } catch (_: FileNotFoundException) {
            null
        }

    /** Old exam word ids to the lesson ids that replaced them; written by tools/align_exam_ids.py. */
    private fun readAliases(): Map<String, String> =
        try {
            Json.decodeFromString(assets.open("exam-aliases.json").bufferedReader().use { it.readText() })
        } catch (_: FileNotFoundException) {
            emptyMap()
        }

    val content: ContentRepository =
        ContentRepository(::readContent, extraWords = exams::words, extend = { lessons.combine(it).content })

    /** Lessons added on the phone. The import screen uses it as a LessonImporter. */
    val lessons: LessonStore = LessonStore(
        folder = File(app.filesDir, "lessons"),
        bundled = { ContentLoader(::readContent).load() },
        kanjiData = KanjiDataFile { assets.open("kanjidata/jouyou.tsv") },
        onChanged = { content.invalidate() },
    )

    /** The study day, which starts at 04:00 local time. */
    val calendar = StudyCalendar(Clock.systemUTC()) { ZoneId.systemDefault() }

    private val database = ProgressDatabase.open(app)

    val settings = SettingsStore.open(app)

    /** Export and restore (UC13). */
    val backup = BackupStore(
        database, settings, AndroidBackupFiles(app.contentResolver), File(app.filesDir, "restore"), exams, calendar,
    )

    init {
        // A restore that was cut off is finished or forgotten before anything reads what is saved.
        if (backup.interrupted) runBlocking { backup.recover() }
    }

    /** Everything the app saves. */
    val study: StudyRepository = RoomProgressRepository(
        database,
        calendar,
        items = content.changes.map {
            content.content().getOrNull()?.let { loaded -> loaded.vocabById.keys + loaded.kanjiById.keys }
        },
        renamed = readAliases(),
    )

    /** The running exam and the finished ones. */
    val examStore = ExamStore(database, exams, AndroidExamClock(app))

    /** What the S02 to S04 screens read. The debug gallery swaps in sample data. */
    var progress: ProgressRepository = study

    private val main = AndroidMainThread()

    val speaker: Speaker = DeviceSpeaker(AndroidTtsFactory(app, main), AndroidAudioSession(app), main)

    val sfx: SoundEffects = AndroidSoundEffects(app)

    val availability: Availability = DeviceAvailability(
        speaker.voice,
        settings.settings.map { it.microphoneRefused },
    ) { DeviceAvailability.microphoneGranted(app) }

    /** One per S08; call release() on leaving. */
    fun newRecognizer(): Recognizer = DeviceRecognizer(AndroidRecognitionPlatform(app), main)

    /** One per S08; call release() on leaving. */
    fun newRecorder(): Recorder =
        DeviceRecorder(app.cacheDir, AndroidRecorderPlatform(app), AndroidAudioSession(app), main)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        DeviceRecorder.deleteLeftovers(app.cacheDir)
        app.registerActivityLifecycleCallbacks(Foreground())
        // Losing a part (no voice, microphone refused) may complete a lesson.
        scope.launch { study.keepLessonsSettled(content, availability.unavailable) }
    }

    private inner class Foreground : Application.ActivityLifecycleCallbacks {
        private var started = 0

        override fun onActivityStarted(activity: Activity) {
            started++
        }

        override fun onActivityResumed(activity: Activity) {
            study.refresh()
            availability.refresh()
            speaker.refreshVolume()
        }

        override fun onActivityStopped(activity: Activity) {
            if (--started <= 0 && !activity.isChangingConfigurations) {
                started = 0
                speaker.interrupt()
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    /** What S11 searches; read on first use. */
    val hanViet by lazy { HanVietRepository(content, { assets.open("kanjidata/jouyou.tsv") }) }

    init {
        // Settings that no screen reads for itself (UC14).
        (study as RoomProgressRepository).sessionLimit = { settings.settings.first().cardsPerSession }
        scope.launch {
            settings.settings.collect {
                speaker.preferredSpeed = it.speechSpeed
                sfx.enabled = it.soundEffects
            }
        }
    }

    /** The daily reminder (UC15). */
    val reminders = Reminders(app, settings, study, calendar)

    /** The home screen widget, drawn from the same state as Hôm nay. */
    val widgets = StudyWidgets(app, load = { widgetData() })

    private suspend fun widgetData(): WidgetState? {
        val loaded = content.content().getOrNull() ?: return null
        val today = calendar.today()
        val state = todayState(
            loaded, study.lessons.first(), study.review.first(), today,
            availability.unavailable.first(), study.lastOpened.first(),
        )
        // The days Cá nhân counts as "Ngày đã học" are the days that keep the streak.
        val days = backup.snapshot().studyDays(ZoneId.systemDefault())
        return widgetState(state, StudyStreak.of(days, today))
    }

    init {
        // While a widget is placed: drawn again after any saved change, a new study day or other content.
        scope.launch {
            widgets.placed.flatMapLatest { placed ->
                if (!placed) emptyFlow() else combine(content.changes, backup.data, study.today, availability.unavailable) { _, _, _, _ -> }
            }.debounce(WIDGET_DELAY_MILLIS).collect { widgets.update() }
        }
    }

    init {
        // Follows the switch and the time, also after a restore; setting it again on each start is harmless.
        scope.launch {
            settings.settings.map { it.reminderOn to it.reminderMinutes }.distinctUntilChanged()
                .collect { (on, minutes) -> reminders.apply(on, minutes) }
        }
    }

    private companion object {
        /** Quick changes, such as grading several cards, draw the widget once. */
        const val WIDGET_DELAY_MILLIS = 1_000L
    }
}
