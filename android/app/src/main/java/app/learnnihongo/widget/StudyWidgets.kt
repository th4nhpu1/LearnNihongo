package app.learnnihongo.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import app.learnnihongo.LearnNihongoApp
import app.learnnihongo.MainActivity
import app.learnnihongo.R
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.reminder.nextReminder
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Where a tap on the widget opens the app. */
enum class WidgetTarget {
    TODAY,
    REVIEW,
    LESSON,
    ;

    companion object {
        const val EXTRA = "app.learnnihongo.widget.OPEN"

        fun from(intent: Intent?): WidgetTarget? =
            intent?.getStringExtra(EXTRA)?.let { name -> entries.firstOrNull { it.name == name } }
    }
}

/**
 * The 2x2 home screen widget. It is drawn again when progress changes while the app runs (AppContainer),
 * when a study day starts at 04:00, after a change of clock or time zone, and when the launcher asks.
 */
class StudyWidgets(
    private val context: Context,
    /** Null when the content cannot be read. */
    private val load: suspend () -> WidgetState?,
    private val now: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    private val component = ComponentName(context, StudyWidgetReceiver::class.java)
    private val mutex = Mutex()
    private val placedState = MutableStateFlow(ids().isNotEmpty())

    /** True while at least one widget is on a home screen; nothing is read for it otherwise. */
    val placed: StateFlow<Boolean> = placedState

    private fun manager(): AppWidgetManager = AppWidgetManager.getInstance(context)

    private fun ids(): IntArray = runCatching { manager().getAppWidgetIds(component) }.getOrDefault(IntArray(0))

    /** Reads the state and draws every placed widget, then sets the alarm for the next study day. */
    suspend fun update() = mutex.withLock {
        val ids = ids()
        placedState.value = ids.isNotEmpty()
        if (ids.isEmpty()) {
            cancelDayAlarm()
            return@withLock
        }
        val state = runCatching { load() }.getOrNull()
        val manager = manager()
        ids.forEach { id ->
            val views = withContext(Dispatchers.Default) { views(state, sizePx(manager.getAppWidgetOptions(id))) }
            manager.updateAppWidget(id, views)
        }
        scheduleDayAlarm()
    }

    private fun sizePx(options: Bundle?): Int {
        val width = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
        val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0
        val dp = listOf(width, height).filter { it > 0 }.minOrNull() ?: WidgetPainter.BOX.toInt()
        // A widget's bitmaps count against a memory limit; this size stays sharp on a 2x2 cell.
        return (dp * context.resources.displayMetrics.density).roundToInt().coerceIn(MIN_PX, MAX_PX)
    }

    private fun views(state: WidgetState?, sizePx: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_study).apply {
            setImageViewBitmap(R.id.widget_image, WidgetPainter.paint(context, state, sizePx))
            setContentDescription(R.id.widget_image, state?.description ?: "LearnNihongo")
            val due = state?.card == WidgetCard.DUE
            setOnClickPendingIntent(R.id.widget_top, open(WidgetTarget.TODAY))
            setContentDescription(R.id.widget_top, "Mở Hôm nay")
            setOnClickPendingIntent(R.id.widget_card, open(if (due) WidgetTarget.REVIEW else WidgetTarget.TODAY))
            setContentDescription(R.id.widget_card, if (due) "Ôn ${state?.dueCount} thẻ" else "Mở Hôm nay")
            setOnClickPendingIntent(R.id.widget_lesson, open(if (state == null) WidgetTarget.TODAY else WidgetTarget.LESSON))
            setContentDescription(R.id.widget_lesson, state?.lessonLine ?: "Mở Hôm nay")
        }

    // A fresh task, as the reminder does, so that the screen asked for is what shows.
    private fun open(target: WidgetTarget): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_OPEN + target.ordinal,
        Intent(context, MainActivity::class.java)
            .putExtra(WidgetTarget.EXTRA, target.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun dayAlarm(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_DAY,
        Intent(context, StudyWidgetReceiver::class.java).setAction(StudyWidgetReceiver.NEW_DAY),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Inexact and not waking the phone: the widget only has to be right once the screen is on. */
    private fun scheduleDayAlarm() {
        val at = nextReminder(now(), zone(), DAY_START_MINUTES).toEpochMilli()
        context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, at, dayAlarm())
    }

    fun cancelDayAlarm() = context.getSystemService(AlarmManager::class.java).cancel(dayAlarm())

    companion object {
        /** A minute after the study day starts, so that the calendar has already turned. */
        val DAY_START_MINUTES = StudyCalendar.DAY_START_HOUR.toInt() * 60 + 1
        private const val MIN_PX = 170
        private const val MAX_PX = 720
        private const val REQUEST_OPEN = 10
        private const val REQUEST_DAY = 20
    }
}

/** Receives the launcher's requests, the 04:00 alarm, and changes of clock and time zone. */
class StudyWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        // AppWidgetProvider sends the launcher's own actions on to the methods below.
        if (intent.action in REFRESH) refresh(context) else super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        refresh(context)

    override fun onDeleted(context: Context, ids: IntArray) = refresh(context)

    private fun refresh(context: Context) {
        val widgets = (context.applicationContext as LearnNihongoApp).container.widgets
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                widgets.update()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val NEW_DAY = "app.learnnihongo.widget.NEW_DAY"

        private val REFRESH = setOf(
            NEW_DAY,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
