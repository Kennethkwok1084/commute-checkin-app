package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guajunyanm.commutecheckin.domain.model.CommuteNodeUi
import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.domain.model.NodeStatus
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel

@Composable
fun TodayCommuteScreen(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    onStartCommute: () -> Unit,
    onCompleteCurrentNode: () -> Unit,
    onReportException: () -> Unit,
) {
    val isCompleted = uiModel.state == CommuteState.DONE
    val currentNode = uiModel.nodes.firstOrNull { node -> node.status == NodeStatus.CURRENT }

    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Text("早上好，李明", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
            Text(uiModel.dateLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CommuteColors.TextSecondary)
        }

        item {
            if (isCompleted) {
                CommuteCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF4CD964), Color(0xFF34C759))),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Text("恭喜，顺利到达", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("打卡时间：${uiModel.onDutyTime}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text("今日总耗时已闭环", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f))
                }
            } else {
                CommuteCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    CommuteStatusChip(text = "缓冲紧张", tone = CommuteChipTone.Warning)
                    Text("距打卡: ${uiModel.countdownMinutes} 分钟", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
                }

                Spacer(modifier = Modifier.height(6.dp))

                CommuteCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Text(currentNode?.title ?: "准备通勤", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
                    Text(
                        currentNode?.description ?: "点击按钮推进当前节点",
                        fontSize = 15.sp,
                        color = CommuteColors.TextSecondary,
                    )
                    TodayActionButton(
                        text = "记录并进入下一阶段",
                        onClick = onCompleteCurrentNode,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CommuteColors.Primary,
                        contentColor = Color.White,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TodayActionButton(
                            text = "开始通勤",
                            onClick = onStartCommute,
                            modifier = Modifier.weight(1f),
                            containerColor = CommuteColors.Primary.copy(alpha = 0.1f),
                            contentColor = CommuteColors.Primary,
                        )
                        TodayActionButton(
                            text = "上报异常",
                            onClick = onReportException,
                            modifier = Modifier.weight(1f),
                            containerColor = CommuteColors.Warning.copy(alpha = 0.18f),
                            contentColor = CommuteColors.Warning,
                        )
                    }
                }
            }
        }

        item {
            Text("通勤进度", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
        }

        item {
            CommuteCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(20.dp),
            ) {
                Column {
                    uiModel.nodes.forEachIndexed { index, node ->
                        TimelineRow(node = node, isLast = index == uiModel.nodes.lastIndex)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TimelineRow(node: CommuteNodeUi, isLast: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(30.dp),
        ) {
            when (node.status) {
                NodeStatus.DONE -> {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(CommuteColors.Success),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }

                NodeStatus.CURRENT -> {
                    val transition = rememberInfiniteTransition(label = "pulse")
                    val pulse = transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(1500), repeatMode = RepeatMode.Restart),
                        label = "pulseValue",
                    )
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size((12 + pulse.value * 12).dp)
                                .clip(CircleShape)
                                .background(CommuteColors.Primary.copy(alpha = 1f - pulse.value)),
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(CommuteColors.Primary),
                        )
                    }
                }

                NodeStatus.PENDING -> {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CommuteColors.TextMuted),
                    )
                }
            }

            if (!isLast) {
                Canvas(
                    modifier = Modifier
                        .width(3.dp)
                        .height(52.dp)
                        .padding(vertical = 4.dp),
                ) {
                    drawLine(
                        color = if (node.status == NodeStatus.DONE) CommuteColors.Success else CommuteColors.Line,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 3.dp.toPx(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.padding(top = if (node.status == NodeStatus.CURRENT) 2.dp else 0.dp, bottom = 10.dp)) {
            Text(
                text = node.title,
                fontSize = 16.sp,
                fontWeight = if (node.status == NodeStatus.CURRENT) FontWeight.SemiBold else FontWeight.Medium,
                color = if (node.status == NodeStatus.PENDING) CommuteColors.TextMuted else CommuteColors.TextMain,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (node.status == NodeStatus.DONE) "${node.planTime} (实际)" else "${node.planTime} (计划)",
                fontSize = 13.sp,
                color = CommuteColors.TextSecondary,
            )
        }
    }
}