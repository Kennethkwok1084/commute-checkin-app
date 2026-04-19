package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel

@Composable
fun SettingsScreen(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    onScheduleReminder: () -> Unit,
    onLogout: () -> Unit,
) {
    var autoStart by remember { mutableStateOf(true) }
    var skipHoliday by remember { mutableStateOf(true) }

    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Text("系统设置", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
        }

        item {
            CommuteSectionLabel("偏好")
            CommuteGroupCard {
                CommuteGroupRow(label = "上班打卡时间", valueText = uiModel.onDutyTime, showChevron = true)
                CommuteGroupDivider()
                CommuteGroupRow(
                    label = "到达地铁站自动启动",
                    trailing = { Switch(checked = autoStart, onCheckedChange = { autoStart = it }) },
                )
                CommuteGroupDivider()
                CommuteGroupRow(
                    label = "法定节假日智能跳过",
                    trailing = { Switch(checked = skipHoliday, onCheckedChange = { skipHoliday = it }) },
                )
            }
        }

        item {
            CommuteSectionLabel("提醒规则与系统")
            CommuteGroupCard {
                CommuteGroupRow(label = "迟到预警阈值", valueText = "提前 15 分钟", showChevron = true)
                CommuteGroupDivider()
                CommuteGroupRow(label = "地图与位置服务授权", valueText = "已授权")
                CommuteGroupDivider()
                CommuteGroupRow(label = "应用版本", valueText = "V 1.0.0")
            }
        }

        item {
            Button(
                onClick = onScheduleReminder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CommuteColors.Primary),
            ) {
                Text("设置 25 分钟后提醒", fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CommuteColors.Card,
                    contentColor = CommuteColors.Danger,
                ),
            ) {
                Text("退出登录", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
