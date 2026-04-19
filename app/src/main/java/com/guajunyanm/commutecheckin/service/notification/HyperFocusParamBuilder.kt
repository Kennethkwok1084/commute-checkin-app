package com.guajunyanm.commutecheckin.service.notification

import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel
import org.json.JSONObject

class HyperFocusParamBuilder {
    fun build(model: TodayCommuteUiModel): String? {
        if (!isFocusState(model.state)) {
            return null
        }

        val root = JSONObject()
        root.put("business", "commute")
        root.put("updatable", true)
        root.put("islandFirstFloat", true)
        root.put("enableFloat", false)
        root.put("islandProperty", 1)

        val baseInfo = JSONObject()
        baseInfo.put("title", titleFor(model.state))
        baseInfo.put("subTitle", "${model.selectedRouteName} · ${model.countdownMinutes} 分钟")
        root.put("baseInfo", baseInfo)

        val smallIslandArea = JSONObject()
        smallIslandArea.put("leftText", "通勤")
        smallIslandArea.put("rightText", "${model.countdownMinutes}m")
        root.put("smallIslandArea", smallIslandArea)

        val bigIslandArea = JSONObject()
        bigIslandArea.put("topText", "${titleFor(model.state)}")
        bigIslandArea.put("bottomText", "路线 ${model.selectedRouteName}")
        root.put("bigIslandArea", bigIslandArea)

        return root.toString()
    }

    private fun isFocusState(state: CommuteState): Boolean {
        return state == CommuteState.COMMUTING ||
            state == CommuteState.ARRIVING ||
            state == CommuteState.CHECKIN_READY ||
            state == CommuteState.EXCEPTION
    }

    private fun titleFor(state: CommuteState): String {
        return when (state) {
            CommuteState.COMMUTING -> "正在前往公司"
            CommuteState.ARRIVING -> "即将到达"
            CommuteState.CHECKIN_READY -> "已到打卡范围"
            CommuteState.EXCEPTION -> "异常待处理"
            CommuteState.PENDING -> "今日待开始"
            CommuteState.REMINDING -> "提醒中"
            CommuteState.DONE -> "通勤已完成"
        }
    }
}
