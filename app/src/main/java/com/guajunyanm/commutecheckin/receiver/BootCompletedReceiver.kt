package com.guajunyanm.commutecheckin.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.guajunyanm.commutecheckin.service.alarm.CommuteAlarmScheduler
import com.guajunyanm.commutecheckin.service.work.CommuteRefreshWorker

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }
        CommuteAlarmScheduler(context).recoverSavedReminder()
        CommuteRefreshWorker.syncPolicyFromState(context)
        CommuteRefreshWorker.enqueueImmediateRefresh(context)
    }
}
