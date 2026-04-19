package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel

@Composable
fun ExceptionScreen(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    onReportException: (String, String) -> Unit,
    onResolveException: () -> Unit,
) {
    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Text("历史记录", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
            Text("本月出勤表现", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CommuteColors.TextSecondary)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CommuteMetricCard(
                    label = "准点次数",
                    value = (14 - uiModel.weekExceptionCount.coerceAtMost(5)).coerceAtLeast(0).toString(),
                    valueColor = CommuteColors.TextMain,
                    modifier = Modifier.weight(1f),
                )
                CommuteMetricCard(
                    label = "迟到/异常",
                    value = uiModel.weekExceptionCount.toString(),
                    valueColor = if (uiModel.weekExceptionCount > 0) CommuteColors.Warning else CommuteColors.TextMain,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text("最近记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
        }

        item {
            CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.foundation.layout.Column {
                        Text("4月16日 周四", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.TextMain)
                        Text("08:52 打卡", fontSize = 14.sp, color = CommuteColors.TextSecondary)
                    }
                    CommuteStatusChip(text = "准时", tone = CommuteChipTone.Success)
                }
            }
        }

        item {
            CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.foundation.layout.Column {
                        Text("4月15日 周三", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.TextMain)
                        Text("08:45 打卡", fontSize = 14.sp, color = CommuteColors.TextSecondary)
                    }
                    CommuteStatusChip(text = "准时", tone = CommuteChipTone.Success)
                }
            }
        }

        item {
            val statusChip = if (uiModel.activeException == null) {
                @Composable {
                    CommuteStatusChip(text = "准时", tone = CommuteChipTone.Success)
                }
            } else {
                @Composable {
                    CommuteStatusChip(text = "迟到", tone = CommuteChipTone.Warning)
                }
            }
            CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.foundation.layout.Column {
                        Text("4月14日 周二", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.TextMain)
                        Text(
                            text = if (uiModel.activeException == null) "09:05 打卡" else "${uiModel.activeException.reportedAt} 异常",
                            fontSize = 14.sp,
                            color = CommuteColors.TextSecondary,
                        )
                    }
                    statusChip()
                }
                if (uiModel.activeException != null) {
                    Text("类型：${uiModel.activeException.type}", fontSize = 13.sp, color = CommuteColors.TextSecondary)
                    Text("备注：${uiModel.activeException.note}", fontSize = 13.sp, color = CommuteColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onReportException("历史补录", "来自历史页补充") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Primary.copy(alpha = 0.12f),
                                contentColor = CommuteColors.Primary,
                            ),
                        ) {
                            Text("补录")
                        }
                        Button(
                            onClick = onResolveException,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CommuteColors.Success),
                        ) {
                            Text("已处理")
                        }
                    }
                }
            }
        }
    }
}