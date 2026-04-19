package com.guajunyanm.commutecheckin.service.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.service.foreground.CommuteForegroundService
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

class CommuteRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val snapshot = CommuteSnapshotStore(context).read()
        val notificationManager = CommuteNotificationManager(context)

        notificationManager.createChannels()
        WidgetUpdater.updateAllWidgets(context)
        CommuteForegroundService.syncFromState(context)

        if (
            snapshot.exceptionPendingCount > 0 &&
            snapshot.exceptionType != null &&
            snapshot.exceptionNote != null &&
            snapshot.exceptionReportedAt != null
        ) {
            val snoozeUntil = CommuteSnapshotStore(context).readExceptionSnoozeUntil()
            if (System.currentTimeMillis() >= snoozeUntil) {
                notificationManager.showException(
                    type = snapshot.exceptionType,
                    note = snapshot.exceptionNote,
                    reportedAt = snapshot.exceptionReportedAt,
                )
            } else {
                notificationManager.cancelException()
            }
        } else {
            notificationManager.cancelException()
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "commute_periodic_refresh"
        private const val UNIQUE_EXCEPTION_REMIND_WORK = "commute_exception_remind_once"

        fun syncPolicyFromState(context: Context) {
            val snapshot = CommuteSnapshotStore(context).read()
            val manager = WorkManager.getInstance(context)
            if (shouldEnablePeriodicRefresh(snapshot.state, snapshot.exceptionPendingCount)) {
                val periodic = PeriodicWorkRequestBuilder<CommuteRefreshWorker>(15, TimeUnit.MINUTES)
                    .build()
                manager.enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_WORK,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    periodic,
                )
            } else {
                manager.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
                manager.cancelUniqueWork(UNIQUE_EXCEPTION_REMIND_WORK)
            }
        }

        fun enqueueImmediateRefresh(context: Context) {
            val request = OneTimeWorkRequestBuilder<CommuteRefreshWorker>().build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("commute_immediate_refresh", ExistingWorkPolicy.REPLACE, request)
        }

        fun enqueueExceptionReminder(context: Context, minutes: Long) {
            val request = OneTimeWorkRequestBuilder<CommuteRefreshWorker>()
                .setInitialDelay(minutes, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_EXCEPTION_REMIND_WORK,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun cancelExceptionReminder(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_EXCEPTION_REMIND_WORK)
        }

        private fun shouldEnablePeriodicRefresh(state: CommuteState, exceptionPendingCount: Int): Boolean {
            return state == CommuteState.COMMUTING ||
                state == CommuteState.ARRIVING ||
                state == CommuteState.CHECKIN_READY ||
                state == CommuteState.EXCEPTION ||
                exceptionPendingCount > 0
        }
    }
}
