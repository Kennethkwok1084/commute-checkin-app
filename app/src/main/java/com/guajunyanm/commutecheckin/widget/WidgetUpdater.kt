package com.guajunyanm.commutecheckin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.guajunyanm.commutecheckin.MainActivity
import com.guajunyanm.commutecheckin.R
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.receiver.WidgetActionReceiver

object WidgetUpdater {
    fun updateAllWidgets(context: Context) {
        updateTodayWidget(context)
        updateCountdownWidget(context)
    }

    fun updateTodayWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, TodayCommuteWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) {
            return
        }
        updateTodayWidget(context, manager, ids)
    }

    fun updateTodayWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = CommuteSnapshotStore(context).read()
        val views = RemoteViews(context.packageName, R.layout.widget_today_commute)

        views.setTextViewText(R.id.widget_state_title, stateText(snapshot.state))
        views.setTextViewText(R.id.widget_route_name, "路线：${snapshot.routeName}")
        views.setTextViewText(R.id.widget_countdown, "距打卡 ${snapshot.countdownMinutes} 分钟")

        views.setOnClickPendingIntent(R.id.widget_root, openTodayIntent(context))
        views.setOnClickPendingIntent(R.id.widget_start_button, startCommuteIntent(context))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    fun updateCountdownWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, CountdownWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) {
            return
        }
        updateCountdownWidget(context, manager, ids)
    }

    fun updateCountdownWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = CommuteSnapshotStore(context).read()
        val views = RemoteViews(context.packageName, R.layout.widget_countdown)

        views.setTextViewText(R.id.widget_countdown_title, stateText(snapshot.state))
        views.setTextViewText(R.id.widget_countdown_minutes, "${snapshot.countdownMinutes}")
        views.setTextViewText(R.id.widget_countdown_hint, "分钟后到关键节点")

        views.setOnClickPendingIntent(R.id.widget_countdown_root, openTodayIntent(context))
        views.setOnClickPendingIntent(R.id.widget_countdown_action, startCommuteIntent(context))

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    private fun stateText(state: CommuteState): String {
        return when (state) {
            CommuteState.PENDING -> "今日待开始"
            CommuteState.REMINDING -> "提醒中"
            CommuteState.COMMUTING -> "通勤中"
            CommuteState.ARRIVING -> "即将到达"
            CommuteState.CHECKIN_READY -> "可打卡"
            CommuteState.DONE -> "已完成"
            CommuteState.EXCEPTION -> "异常待处理"
        }
    }

    private fun openTodayIntent(context: Context): PendingIntent {
        return PendingIntent.getActivity(
            context,
            5001,
            Intent(Intent.ACTION_VIEW, Uri.parse("app://commute/today"), context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun startCommuteIntent(context: Context): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            5002,
            Intent(context, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_START_COMMUTE_FROM_WIDGET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
