package app.learnnihongo.reminder

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.LearnNihongoApp
import app.learnnihongo.ui.study.until
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** With the real application, as the system starts it. */
@RunWith(RobolectricTestRunner::class)
class ReminderReceiverTest {
    @Test
    fun afterARestartTheAlarmIsSetAgain() {
        val app = ApplicationProvider.getApplicationContext<LearnNihongoApp>()
        val alarms = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runBlocking { app.container.settings.setReminderOn(true) }
        until("the alarm") { shadowOf(alarms).scheduledAlarms.size == 1 }
        // A restart drops every alarm.
        app.container.reminders.apply(false, 0)
        assertEquals(0, shadowOf(alarms).scheduledAlarms.size)

        ReminderReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        until("the alarm after boot") { shadowOf(alarms).scheduledAlarms.size == 1 }
        runBlocking { app.container.settings.setReminderOn(false) }
        until("no alarm") { shadowOf(alarms).scheduledAlarms.isEmpty() }
    }
}
