package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guajunyanm.commutecheckin.domain.model.CommuteType
import com.guajunyanm.commutecheckin.domain.model.RouteUiModel
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel

private enum class RouteUiStep {
    LIST,
    DETAIL,
    NODE,
}

@Composable
fun RouteConfigScreen(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    onCreateRouteProfile: (String) -> Unit,
    onRenameRouteProfile: (String, String) -> Unit,
    onDeleteRouteProfile: (String) -> Unit,
    onSwitchRouteProfile: (String) -> Unit,
    onAddRoute: (String, Int, CommuteType) -> Unit,
    onUpdateRoute: (String, String, Int, CommuteType) -> Unit,
    onDeleteRoute: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onUpdateRouteLocation: (String, String, Double?, Double?) -> Unit,
    onUpdateOnDutyTime: (String) -> Unit,
) {
    var step by remember { mutableStateOf(RouteUiStep.LIST) }
    var selectedProfileId by remember { mutableStateOf(uiModel.activeRouteProfileId) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    when (step) {
        RouteUiStep.LIST -> RouteListPage(
            paddingValues = paddingValues,
            uiModel = uiModel,
            onUpdateOnDutyTime = onUpdateOnDutyTime,
            onCreateRouteProfile = onCreateRouteProfile,
            onOpenProfile = { profileId ->
                onSwitchRouteProfile(profileId)
                selectedProfileId = profileId
                step = RouteUiStep.DETAIL
            },
        )

        RouteUiStep.DETAIL -> RouteDetailPage(
            paddingValues = paddingValues,
            uiModel = uiModel,
            selectedProfileId = selectedProfileId,
            onBack = { step = RouteUiStep.LIST },
            onRenameProfile = onRenameRouteProfile,
            onDeleteProfile = {
                onDeleteRouteProfile(it)
                step = RouteUiStep.LIST
            },
            onOpenNode = { nodeId ->
                selectedNodeId = nodeId
                step = RouteUiStep.NODE
            },
            onAddNode = { onAddRoute("新节点阶段", 8, CommuteType.SUBWAY) },
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onDeleteNode = onDeleteRoute,
        )

        RouteUiStep.NODE -> {
            val node = uiModel.routes.firstOrNull { route -> route.id == selectedNodeId }
            if (node == null) {
                step = RouteUiStep.DETAIL
                return
            }
            NodeEditPage(
                paddingValues = paddingValues,
                node = node,
                onBack = { step = RouteUiStep.DETAIL },
                onSave = { name, duration, type, location, lat, lng ->
                    onUpdateRoute(node.id, name, duration, type)
                    onUpdateRouteLocation(node.id, location, lat, lng)
                    step = RouteUiStep.DETAIL
                },
                onDelete = {
                    onDeleteRoute(node.id)
                    step = RouteUiStep.DETAIL
                },
            )
        }
    }
}

@Composable
private fun RouteListPage(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    onUpdateOnDutyTime: (String) -> Unit,
    onCreateRouteProfile: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    var onDutyInput by remember(uiModel.onDutyTime) { mutableStateOf(uiModel.onDutyTime) }
    val onDutyDirty = onDutyInput.trim() != uiModel.onDutyTime.trim()

    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Text("我的路线", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
        }

        item {
            CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Text("上班打卡时间", fontSize = 14.sp, color = CommuteColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CommuteTextInput(
                        value = onDutyInput,
                        onValueChange = { onDutyInput = it },
                        placeholder = "HH:mm",
                        modifier = if (onDutyDirty) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                    )
                    if (onDutyDirty) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onUpdateOnDutyTime(onDutyInput.trim()) },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("保存")
                        }
                    }
                }
            }
        }

        uiModel.routeProfiles.forEach { profile ->
            item {
                CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Text(profile.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.TextMain)
                    Text(
                        "预计耗时 ${profile.totalDurationMinutes} 分钟 · 共 ${profile.waypointCount} 个阶段",
                        fontSize = 14.sp,
                        color = CommuteColors.TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (profile.isActive) {
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .background(CommuteColors.Success.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("当前启用", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.Success)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .background(CommuteColors.Primary.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                                .clickable { onOpenProfile(profile.id) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("进入管理", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.Primary)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { onCreateRouteProfile("新备用路线") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CommuteColors.Primary.copy(alpha = 0.08f),
                    contentColor = CommuteColors.Primary,
                ),
            ) {
                Text("+ 新增备用路线", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RouteDetailPage(
    paddingValues: PaddingValues,
    uiModel: TodayCommuteUiModel,
    selectedProfileId: String?,
    onBack: () -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenNode: (String) -> Unit,
    onAddNode: () -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDeleteNode: (String) -> Unit,
) {
    val profile = uiModel.routeProfiles.firstOrNull { item -> item.id == selectedProfileId }
    var renameInput by remember(profile?.name) { mutableStateOf(profile?.name ?: "") }

    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CommuteColors.Line,
                        contentColor = CommuteColors.TextSecondary,
                    ),
                ) {
                    Text("返回")
                }
                Column {
                    Text("路线阶段", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
                    Text("点击阶段可进行详细配置", fontSize = 14.sp, color = CommuteColors.TextSecondary)
                }
            }
        }

        if (profile != null) {
            item {
                CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    CommuteTextInput(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        placeholder = "路线名称",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onRenameProfile(profile.id, renameInput.trim()) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Text("重命名")
                        }
                        Button(
                            onClick = { onDeleteProfile(profile.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Danger.copy(alpha = 0.12f),
                                contentColor = CommuteColors.Danger,
                            ),
                        ) {
                            Text("删除路线")
                        }
                    }
                }
            }
        }

        uiModel.routes.forEach { node ->
            item {
                val index = uiModel.routes.indexOfFirst { item -> item.id == node.id }
                CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(node.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CommuteColors.TextMain)
                            Text("${node.commuteType.label} · 耗时 ${node.durationMinutes} 分钟", fontSize = 14.sp, color = CommuteColors.TextSecondary)
                            Text(node.locationLabel.ifBlank { "未配置地点" }, fontSize = 12.sp, color = CommuteColors.TextSecondary)
                        }
                        Button(
                            onClick = { onOpenNode(node.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Primary.copy(alpha = 0.1f),
                                contentColor = CommuteColors.Primary,
                            ),
                        ) {
                            Text("配置")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onMoveUp(node.id) },
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Line,
                                contentColor = CommuteColors.TextSecondary,
                            ),
                        ) {
                            Text("上移")
                        }
                        Button(
                            onClick = { onMoveDown(node.id) },
                            enabled = index < uiModel.routes.lastIndex,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Line,
                                contentColor = CommuteColors.TextSecondary,
                            ),
                        ) {
                            Text("下移")
                        }
                        Button(
                            onClick = { onDeleteNode(node.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommuteColors.Danger.copy(alpha = 0.12f),
                                contentColor = CommuteColors.Danger,
                            ),
                        ) {
                            Text("删除")
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onAddNode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CommuteColors.Primary.copy(alpha = 0.08f),
                    contentColor = CommuteColors.Primary,
                ),
            ) {
                Text("+ 添加新阶段", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun NodeEditPage(
    paddingValues: PaddingValues,
    node: RouteUiModel,
    onBack: () -> Unit,
    onSave: (String, Int, CommuteType, String, Double?, Double?) -> Unit,
    onDelete: () -> Unit,
) {
    val commuteTypes = remember { listOf(CommuteType.SUBWAY, CommuteType.WALK, CommuteType.BIKE, CommuteType.MIXED) }
    var name by remember(node.id) { mutableStateOf(node.name) }
    var duration by remember(node.id) { mutableStateOf(node.durationMinutes.toString()) }
    var location by remember(node.id) { mutableStateOf(node.locationLabel) }
    var latitude by remember(node.id) { mutableStateOf(formatCoordinate(node.latitude)) }
    var longitude by remember(node.id) { mutableStateOf(formatCoordinate(node.longitude)) }
    var type by remember(node.id) { mutableStateOf(node.commuteType) }
    var transferSwitch by remember { mutableStateOf(false) }
    var confirmSwitch by remember { mutableStateOf(true) }

    CommutePage(
        paddingValues = paddingValues,
        contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp, start = 20.dp, end = 20.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CommuteColors.Line,
                        contentColor = CommuteColors.TextSecondary,
                    ),
                ) {
                    Text("返回")
                }
                Text("阶段配置", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CommuteColors.TextMain)
            }
        }

        item {
            CommuteSectionLabel("地点与围栏")
            CommuteGroupCard {
                CommuteGroupRow(label = "是否为换乘节点", trailing = { Switch(checked = transferSwitch, onCheckedChange = { transferSwitch = it }) })
                CommuteGroupDivider()
                CommuteGroupRow(label = "需手动确认", trailing = { Switch(checked = confirmSwitch, onCheckedChange = { confirmSwitch = it }) })
            }
        }

        item {
            CommuteCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                CommuteTextInput(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "阶段名称",
                    modifier = Modifier.fillMaxWidth(),
                )
                CommuteTextInput(
                    value = duration,
                    onValueChange = { duration = it.filter(Char::isDigit) },
                    placeholder = "预计分钟",
                    modifier = Modifier.fillMaxWidth(),
                )
                CommuteTextInput(
                    value = location,
                    onValueChange = { location = it },
                    placeholder = "目标地点",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommuteTextInput(
                        value = latitude,
                        onValueChange = { latitude = it },
                        placeholder = "纬度",
                        modifier = Modifier.weight(1f),
                    )
                    CommuteTextInput(
                        value = longitude,
                        onValueChange = { longitude = it },
                        placeholder = "经度",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    commuteTypes.forEach { commuteType ->
                        FilterChip(selected = type == commuteType, onClick = { type = commuteType }, label = { Text(commuteType.label) })
                    }
                }
            }
        }

        item {
            val durationInt = duration.toIntOrNull()
            val canSave = name.isNotBlank() && durationInt != null && durationInt > 0
            Button(
                onClick = {
                    onSave(name.trim(), durationInt!!, type, location.trim(), latitude.toDoubleOrNull(), longitude.toDoubleOrNull())
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text("保存阶段配置", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onDelete,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CommuteColors.Danger.copy(alpha = 0.12f),
                    contentColor = CommuteColors.Danger,
                ),
            ) {
                Text("删除此阶段", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun formatCoordinate(value: Double?): String {
    return if (value == null) "" else String.format(java.util.Locale.US, "%.6f", value)
}
