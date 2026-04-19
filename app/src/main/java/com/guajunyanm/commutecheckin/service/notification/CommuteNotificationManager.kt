package com.guajunyanm.commutecheckin.service.notification

import android.app.NotificationChannel
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.guajunyanm.commutecheckin.MainActivity
import com.guajunyanm.commutecheckin.R
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel
import com.guajunyanm.commutecheckin.receiver.NotificationActionReceiver
import com.guajunyanm.commutecheckin.service.foreground.CommuteForegroundService

class CommuteNotificationManager(context: Context) {
    private val appContext = context.applicationContext
    private val liveUpdateBuilder = CommuteLiveUpdateBuilder()
    private val hyperFocusParamBuilder = HyperFocusParamBuilder()

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        val manager = appContext.getSystemService(NotificationManager::class.java)

        val existingOngoing = manager.getNotificationChannel(CHANNEL_ONGOING)
        if (existingOngoing != null && existingOngoing.importance < NotificationManager.IMPORTANCE_DEFAULT) {
            manager.deleteNotificationChannel(CHANNEL_ONGOING)
            Log.d(TAG, "Migrate ongoing channel importance to DEFAULT")
        }

        val reminder = NotificationChannel(
            CHANNEL_REMINDER,
            "通勤提醒",
            NotificationManager.IMPORTANCE_HIGH,
        )
        reminder.description = "上班前与出发前提醒"
        manager.createNotificationChannel(reminder)

        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            "通勤进度",
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        ongoing.description = "通勤过程持续通知"
        manager.createNotificationChannel(ongoing)

        val exception = NotificationChannel(
            CHANNEL_EXCEPTION,
            "通勤异常",
            NotificationManager.IMPORTANCE_HIGH,
        )
        exception.description = "异常状态与处理提醒"
        manager.createNotificationChannel(exception)
    }

    fun showReminder(countdownMinutes: Int) {
        val contentIntent = PendingIntent.getActivity(
            appContext,
            4001,
            Intent(Intent.ACTION_VIEW, Uri.parse("app://commute/today"), appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_REMINDER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("通勤提醒")
            .setContentText("距离打卡还有 ${countdownMinutes} 分钟，建议尽快出发")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(ID_REMINDER, notification)
    }

    fun buildOngoingNotification(model: TodayCommuteUiModel): Notification {
        val contentIntent = PendingIntent.getActivity(
            appContext,
            4101,
            Intent(Intent.ACTION_VIEW, Uri.parse("app://commute/today"), appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val endCommuteIntent = PendingIntent.getService(
            appContext,
            4102,
            Intent(appContext, CommuteForegroundService::class.java).apply {
                action = CommuteForegroundService.ACTION_END_COMMUTE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val reportExceptionIntent = PendingIntent.getActivity(
            appContext,
            4103,
            Intent(Intent.ACTION_VIEW, Uri.parse("app://commute/exception"), appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ONGOING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(contentIntent)
            .addAction(0, "标记异常", reportExceptionIntent)
            .addAction(0, "结束通勤", endCommuteIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        liveUpdateBuilder.apply(builder, model)

        val hyperFocusParam = hyperFocusParamBuilder.build(model)
        val notification = builder.build()
        val isHyperOs = isHyperOsDevice()
        if (hyperFocusParam != null) {
            notification.extras.putString("miui.focus.param", hyperFocusParam)
            notification.extras.putBoolean("android.requestPromotedOngoing", true)
            Log.d(
                TAG,
                "Attach focus param, state=${model.state}, isHyperOs=$isHyperOs, manufacturer=${Build.MANUFACTURER}",
            )
        } else {
            Log.d(
                TAG,
                "Skip focus param, state=${model.state}, isHyperOs=$isHyperOs, manufacturer=${Build.MANUFACTURER}",
            )
        }
        return notification
    }

    fun showOngoing(model: TodayCommuteUiModel) {
        NotificationManagerCompat.from(appContext).notify(ID_ONGOING, buildOngoingNotification(model))
    }

    fun cancelOngoing() {
        NotificationManagerCompat.from(appContext).cancel(ID_ONGOING)
    }

    fun showException(type: String, note: String, reportedAt: String) {
        val openExceptionIntent = PendingIntent.getActivity(
            appContext,
            4201,
            Intent(Intent.ACTION_VIEW, Uri.parse("app://commute/exception"), appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remindIn10Intent = PendingIntent.getBroadcast(
            appContext,
            4202,
            Intent(appContext, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_EXCEPTION_REMIND_LATER_10
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remindIn20Intent = PendingIntent.getBroadcast(
            appContext,
            4203,
            Intent(appContext, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_EXCEPTION_REMIND_LATER_20
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remindIn30Intent = PendingIntent.getBroadcast(
            appContext,
            4204,
            Intent(appContext, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_EXCEPTION_REMIND_LATER_30
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_EXCEPTION)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("通勤异常：$type")
            .setContentText("$reportedAt · $note（点击立即处理）")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openExceptionIntent)
            .addAction(0, "10 分钟后提醒", remindIn10Intent)
            .addAction(0, "20 分钟后提醒", remindIn20Intent)
            .addAction(0, "30 分钟后提醒", remindIn30Intent)
            .build()

        NotificationManagerCompat.from(appContext).notify(ID_EXCEPTION, notification)
    }

    fun cancelException() {
        NotificationManagerCompat.from(appContext).cancel(ID_EXCEPTION)
    }

    companion object {
        private const val TAG = "CommuteNotification"
        const val CHANNEL_REMINDER = "channel_commute_reminder"
        const val CHANNEL_ONGOING = "channel_commute_ongoing"
        const val CHANNEL_EXCEPTION = "channel_commute_exception"
        const val ACTION_OPEN_TODAY = "com.guajunyanm.commutecheckin.OPEN_TODAY"
        const val ACTION_OPEN_ROUTES = "com.guajunyanm.commutecheckin.OPEN_ROUTES"
        const val ACTION_OPEN_EXCEPTION = "com.guajunyanm.commutecheckin.OPEN_EXCEPTION"
        const val ACTION_START_COMMUTE = "com.guajunyanm.commutecheckin.START_COMMUTE"
        const val ACTION_START_OFF_DUTY = "com.guajunyanm.commutecheckin.START_OFF_DUTY"
        private const val ID_REMINDER = 9001
        const val ID_ONGOING = 9002
        private const val ID_EXCEPTION = 9003
    }

    private fun isHyperOsDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase(java.util.Locale.ROOT)
        if (manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco")) {
            return true
        }
        return readSystemProperty("ro.miui.ui.version.name").isNotBlank() ||
            readSystemProperty("ro.mi.os.version.incremental").isNotBlank()
    }

    private fun readSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java)
            (method.invoke(null, key) as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }
}
