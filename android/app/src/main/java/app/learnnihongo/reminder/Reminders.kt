package app.learnnihongo.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.learnnihongo.MainActivity
import app.learnnihongo.R
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.StudyRepository
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/** The next time it is [minutes] after midnight on the phone's clock, strictly after [now]. */
fun nextReminder(now: Instant, zone: ZoneId, minutes: Int): Instant {
    val time = java.time.LocalTime.of(minutes / 60, minutes % 60)
    var day = now.atZone(zone).toLocalDate()
    // atZone moves a time that daylight saving skips to just after the gap.
    var next = day.atTime(time).atZone(zone).toInstant()
    while (next <= now) {
        day = day.plusDays(1)
        next = day.atTime(time).atZone(zone).toInstant()
    }
    return next
}

/**
 * The daily reminder (UC15). One inexact alarm at a time: Android may deliver it late, and no exact-alarm
 * permission is needed. Alarms are lost on restart and fixed in absolute time, so [ReminderReceiver] sets
 * it again after a restart and after a change of clock or time zone.
 */
class Reminders(
    private val context: Context,
    private val settings: SettingsStore,
    private val study: StudyRepository,
    private val calendar: StudyCalendar,
    private val now: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    /** Sets or removes the alarm according to the saved settings. */
    suspend fun schedule() {
        val saved = settings.settings.first()
        apply(saved.reminderOn, saved.reminderMinutes)
    }

    fun apply(on: Boolean, minutes: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val alarm = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (on) {
            val at = nextReminder(now(), zone(), minutes).toEpochMilli()
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
        } else {
            alarms.cancel(alarm)
        }
    }

    /** The time has come: shows the notification only if there is something to do today. */
    suspend fun fire() {
        if (!settings.settings.first().reminderOn) return
        val due = study.review.first().dueCount
        val reviewed = (study.reviewDays.first()[calendar.today()] ?: 0) > 0
        if (due > 0 && !reviewed) show(due)
    }

    private fun show(due: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Nhắc học", NotificationManager.IMPORTANCE_DEFAULT),
        )
        // A fresh task, so that Hôm nay is what shows whatever was open before.
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Đến giờ ôn tập")
            .setContentText("$due thẻ đến hạn")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(ID, notification)
    }

    private companion object {
        const val CHANNEL = "reminder"
        const val ID = 1
    }
}
