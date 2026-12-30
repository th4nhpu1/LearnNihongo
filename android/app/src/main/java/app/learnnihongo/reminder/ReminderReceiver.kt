package app.learnnihongo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.learnnihongo.LearnNihongoApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The alarm, and the events after which the alarm has to be set again. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val fired = intent.action == FIRE
        if (!fired && intent.action !in RESET) return
        val reminders = (context.applicationContext as LearnNihongoApp).container.reminders
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                if (fired) reminders.fire()
                reminders.schedule()
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        const val FIRE = "app.learnnihongo.REMIND"

        private val RESET = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
