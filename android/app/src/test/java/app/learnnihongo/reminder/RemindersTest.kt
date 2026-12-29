package app.learnnihongo.reminder

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.ui.study.StudyWorld
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RemindersTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val world = StudyWorld()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private var zone: ZoneId = ZoneOffset.UTC
    private val reminders = Reminders(
        context, world.settings, world.study, world.calendar, { world.clock.instant() }, { zone },
    )

    @After
    fun close() = world.close()

    private fun at(text: String): Instant = Instant.parse(text)

    private fun dueCards() = world.read {
        world.settings.setReminderOn(true)
        world.study.addToReview("v-gakusei", ItemKind.WORD)
        world.study.addToReview("v-sensei", ItemKind.WORD)
        world.clock.local = world.clock.local.plusDays(1)
    }

    @Test
    fun theNextTimeIsTodayOrTomorrowByTheLocalClock() {
        assertEquals(at("2026-03-10T20:00:00Z"), nextReminder(at("2026-03-10T12:00:00Z"), ZoneOffset.UTC, 1200))
        assertEquals(at("2026-03-11T20:00:00Z"), nextReminder(at("2026-03-10T20:00:00Z"), ZoneOffset.UTC, 1200))
        assertEquals(
            at("2026-03-10T13:00:00Z"),
            nextReminder(at("2026-03-10T12:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"), 1200),
        )
        // 02:30 does not exist on the night the clock jumps from 02:00 to 03:00.
        val berlin = ZoneId.of("Europe/Berlin")
        val before = ZonedDateTime.of(2026, 3, 29, 1, 0, 0, 0, berlin).toInstant()
        assertEquals(ZonedDateTime.of(2026, 3, 29, 3, 30, 0, 0, berlin).toInstant(), nextReminder(before, berlin, 150))
    }

    @Test
    fun itIsOffUntilTurnedOnAndTurningItOffRemovesTheAlarm() = world.read {
        reminders.schedule()
        assertTrue(alarms.scheduledAlarms.isEmpty())
        world.settings.setReminderOn(true)
        reminders.schedule()
        assertEquals(at("2026-03-10T20:00:00Z").toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
        world.settings.setReminderOn(false)
        reminders.schedule()
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test
    fun aNewTimeZoneMovesTheOneAlarm() = world.read {
        world.settings.setReminderOn(true)
        reminders.schedule()
        zone = ZoneId.of("Asia/Ho_Chi_Minh")
        reminders.schedule()
        assertEquals(at("2026-03-10T13:00:00Z").toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
    }

    @Test
    fun itShowsTheNumberOfDueCardsAndOpensTheApp() {
        dueCards()
        world.read { reminders.fire() }
        val shown = notifications.allNotifications.single()
        assertEquals("2 thẻ đến hạn", shown.extras.getString("android.text"))
        val opens = shadowOf(shown.contentIntent).savedIntent
        assertEquals("app.learnnihongo.MainActivity", opens.component!!.className)
        assertTrue(opens.flags and Intent.FLAG_ACTIVITY_CLEAR_TASK != 0)
    }

    @Test
    fun nothingDueShowsNothing() = world.read {
        world.settings.setReminderOn(true)
        world.study.addToReview("v-gakusei", ItemKind.WORD)
        reminders.fire()
        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun havingReviewedTodayShowsNothing() {
        dueCards()
        world.read {
            world.study.startReview()
            world.study.grade(Grade.DUOC)
            reminders.fire()
        }
        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun withoutPermissionOrSwitchedOffShowsNothing() {
        dueCards()
        notifications.setNotificationsEnabled(false)
        world.read { reminders.fire() }
        notifications.setNotificationsEnabled(true)
        world.read {
            world.settings.setReminderOn(false)
            reminders.fire()
        }
        assertTrue(notifications.allNotifications.isEmpty())
    }

    /** The merged manifest, libraries included. */
    @Test
    fun theAppAsksForNoNetworkAndNoExactAlarm() {
        val asked = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions!!.toSet()
        assertTrue("android.permission.POST_NOTIFICATIONS" in asked)
        assertTrue("android.permission.RECEIVE_BOOT_COMPLETED" in asked)
        assertFalse("android.permission.INTERNET" in asked)
        assertFalse("android.permission.SCHEDULE_EXACT_ALARM" in asked)
        assertFalse("android.permission.USE_EXACT_ALARM" in asked)
    }
}
