package com.guajunyanm.commutecheckin.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.guajunyanm.commutecheckin.data.repository.CommuteRepository
import com.guajunyanm.commutecheckin.service.foreground.CommuteForegroundService
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.widget.WidgetUpdater

class CommuteAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REMINDER) {
            return
        }

        val repository = CommuteRepository(context)
        repository.setReminderState()

        val model = repository.uiState.value
        val notificationManager = CommuteNotificationManager(context)
        notificationManager.createChannels()
        notificationManager.showReminder(model.countdownMinutes)

        WidgetUpdater.updateAllWidgets(context)
        CommuteForegroundService.syncFromState(context)
    }

    companion object {
        const val ACTION_REMINDER = "com.guajunyanm.commutecheckin.ALARM_REMINDER"
    }
}
