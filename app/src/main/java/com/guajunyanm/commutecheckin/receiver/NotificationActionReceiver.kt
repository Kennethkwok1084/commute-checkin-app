package com.guajunyanm.commutecheckin.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.service.work.CommuteRefreshWorker

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val minutes = when (intent?.action) {
            ACTION_EXCEPTION_REMIND_LATER_10 -> 10L
            ACTION_EXCEPTION_REMIND_LATER_20 -> 20L
            ACTION_EXCEPTION_REMIND_LATER_30 -> 30L
            else -> null
        }
        if (minutes == null) {
            return
        }

        val triggerAtMillis = System.currentTimeMillis() + minutes * 60_000L
        CommuteSnapshotStore(context).saveExceptionSnoozeUntil(triggerAtMillis)
        CommuteRefreshWorker.enqueueExceptionReminder(context, minutes = minutes)
        CommuteNotificationManager(context).cancelException()
    }

    companion object {
        const val ACTION_EXCEPTION_REMIND_LATER_10 =
            "com.guajunyanm.commutecheckin.action.EXCEPTION_REMIND_LATER_10"
        const val ACTION_EXCEPTION_REMIND_LATER_20 =
            "com.guajunyanm.commutecheckin.action.EXCEPTION_REMIND_LATER_20"
        const val ACTION_EXCEPTION_REMIND_LATER_30 =
            "com.guajunyanm.commutecheckin.action.EXCEPTION_REMIND_LATER_30"
    }
}
