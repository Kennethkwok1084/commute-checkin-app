package com.guajunyanm.commutecheckin.service.foreground

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.data.repository.CommuteRepository
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.service.work.CommuteRefreshWorker
import com.guajunyanm.commutecheckin.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CommuteForegroundService : Service() {
    private lateinit var repository: CommuteRepository
    private lateinit var notificationManager: CommuteNotificationManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repository = CommuteRepository(applicationContext)
        notificationManager = CommuteNotificationManager(applicationContext)
        notificationManager.createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_END_COMMUTE -> {
                serviceScope.launch {
                    repository.endCommute()
                    WidgetUpdater.updateAllWidgets(applicationContext)
                    CommuteSnapshotStore(applicationContext).saveExceptionSnoozeUntil(0L)
                    notificationManager.cancelException()
                    CommuteRefreshWorker.cancelExceptionReminder(applicationContext)
                    CommuteRefreshWorker.syncPolicyFromState(applicationContext)
                    stopAndRemoveNotification()
                }
            }

            ACTION_STOP -> {
                stopAndRemoveNotification()
            }

            else -> {
                syncNotificationByState()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun syncNotificationByState() {
        val model = repository.uiState.value
        if (!shouldKeepForeground(model.state)) {
            stopAndRemoveNotification()
            return
        }

        val ongoingNotification = notificationManager.buildOngoingNotification(model)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                CommuteNotificationManager.ID_ONGOING,
                ongoingNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(CommuteNotificationManager.ID_ONGOING, ongoingNotification)
        }
    }

    private fun shouldKeepForeground(state: CommuteState): Boolean {
        return state == CommuteState.COMMUTING ||
            state == CommuteState.ARRIVING ||
            state == CommuteState.CHECKIN_READY ||
            state == CommuteState.EXCEPTION
    }

    private fun stopAndRemoveNotification() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancelOngoing()
        stopSelf()
    }

    companion object {
        const val ACTION_SYNC_FROM_STATE = "com.guajunyanm.commutecheckin.service.SYNC_FOREGROUND"
        const val ACTION_STOP = "com.guajunyanm.commutecheckin.service.STOP_FOREGROUND"
        const val ACTION_END_COMMUTE = "com.guajunyanm.commutecheckin.service.END_COMMUTE"

        fun syncFromState(context: Context) {
            val latestState = CommuteSnapshotStore(context).read().state
            if (!shouldKeepForeground(latestState)) {
                CommuteNotificationManager(context).cancelOngoing()
                context.stopService(Intent(context, CommuteForegroundService::class.java))
                return
            }

            val intent = Intent(context, CommuteForegroundService::class.java).apply {
                action = ACTION_SYNC_FROM_STATE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            CommuteNotificationManager(context).cancelOngoing()
            context.stopService(Intent(context, CommuteForegroundService::class.java))
        }

        private fun shouldKeepForeground(state: CommuteState): Boolean {
            return state == CommuteState.COMMUTING ||
                state == CommuteState.ARRIVING ||
                state == CommuteState.CHECKIN_READY ||
                state == CommuteState.EXCEPTION
        }
    }
}
