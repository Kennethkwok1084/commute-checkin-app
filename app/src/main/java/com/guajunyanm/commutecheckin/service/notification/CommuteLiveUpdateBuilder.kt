package com.guajunyanm.commutecheckin.service.notification

import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel

class CommuteLiveUpdateBuilder {
    fun apply(
        builder: NotificationCompat.Builder,
        model: TodayCommuteUiModel,
    ): NotificationCompat.Builder {
        val title = titleFor(model)
        val detail = detailFor(model)
        val eta = etaLabel(model.countdownMinutes)

        return builder
            .setContentTitle(title)
            .setContentText(detail)
            .setSubText(eta)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$detail\n$eta",
                ),
            )
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setWhen(System.currentTimeMillis() + model.countdownMinutes * 60_000L)
            .setChronometerCountDown(true)
    }

    private fun titleFor(model: TodayCommuteUiModel): String {
        return when (model.state) {
            CommuteState.COMMUTING -> "正在通勤中"
            CommuteState.ARRIVING -> "即将到达公司"
            CommuteState.CHECKIN_READY -> "可立即打卡"
            CommuteState.EXCEPTION -> "通勤异常待处理"
            CommuteState.PENDING -> "今日待开始"
            CommuteState.REMINDING -> "提醒中"
            CommuteState.DONE -> "通勤已完成"
        }
    }

    private fun detailFor(model: TodayCommuteUiModel): String {
        return "路线 ${model.selectedRouteName} · 距打卡 ${model.countdownMinutes} 分钟"
    }

    private fun etaLabel(countdownMinutes: Int): String {
        val etaAt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(System.currentTimeMillis() + countdownMinutes * 60_000L))
        return "预计到达 $etaAt"
    }
}
