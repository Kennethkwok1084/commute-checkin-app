package com.guajunyanm.commutecheckin.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.guajunyanm.commutecheckin.data.repository.CommuteRepository
import com.guajunyanm.commutecheckin.service.foreground.CommuteForegroundService
import com.guajunyanm.commutecheckin.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_START_COMMUTE_FROM_WIDGET) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = CommuteRepository(context)
                repository.startCommute()
                WidgetUpdater.updateAllWidgets(context)
                CommuteForegroundService.syncFromState(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_START_COMMUTE_FROM_WIDGET = "com.guajunyanm.commutecheckin.WIDGET_START_COMMUTE"
    }
}
