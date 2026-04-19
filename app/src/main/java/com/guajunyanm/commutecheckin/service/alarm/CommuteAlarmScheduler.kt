package com.guajunyanm.commutecheckin.service.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.guajunyanm.commutecheckin.receiver.CommuteAlarmReceiver

class CommuteAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val preferences = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun scheduleReminder(triggerAtMillis: Long): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return false
        }

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            reminderPendingIntent(),
        )
        preferences.edit().putLong(KEY_TRIGGER_AT, triggerAtMillis).apply()
        return true
    }

    fun recoverSavedReminder(): Boolean {
        val savedTriggerAt = preferences.getLong(KEY_TRIGGER_AT, -1L)
        if (savedTriggerAt <= System.currentTimeMillis()) {
            return false
        }
        return scheduleReminder(savedTriggerAt)
    }

    private fun reminderPendingIntent(): PendingIntent {
        val intent = Intent(appContext, CommuteAlarmReceiver::class.java).apply {
            action = CommuteAlarmReceiver.ACTION_REMINDER
        }
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        private const val PREF_NAME = "commute_alarm_scheduler"
        private const val KEY_TRIGGER_AT = "trigger_at"
        private const val REQUEST_CODE_REMINDER = 2001
    }
}
