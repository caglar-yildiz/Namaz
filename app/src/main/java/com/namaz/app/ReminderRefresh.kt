package com.namaz.app

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** The saved city, plus the receiver that restores every reminder after a reboot, update or clock change. */
object ReminderRefresh {
    private const val PREFS = "prayer_reminder_preferences"
    private const val CITY = "city"

    fun saveCity(context: Context, city: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(CITY, city.trim()).apply()
    }

    fun city(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(CITY, null)?.takeIf { it.isNotBlank() }
}

class ReminderRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) {
            val pending = goAsync()
            try {
                // The worker waits for a network; cached times bring the alarms back right away.
                val city = ReminderRefresh.city(context)
                if (city != null && ReminderPreferences.enabled(context, "Namaz vakitleri")) {
                    PrayerTimesService.scheduleFromCache(context, city)
                }
                PrayerRefreshWork.refreshNow(context)
                WorshipReminder.reconcile(context)
                ReligiousDayReminders.reconcile(context)
                RoutineAlarm.refresh(context)
            } finally {
                pending.finish()
            }
        }
    }
}
