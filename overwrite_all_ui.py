import os

pkg_path = r"app/src/main/java/com/guajunyanm/commutecheckin/ui/screens"
os.makedirs(pkg_path, exist_ok=True)

main_screen_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

@Composable
fun MainScreen() {
    var selectedItem by remember { mutableIntStateOf(0) }
    val hazeState = remember { HazeState() }
    
    val items = listOf("今日", "路线", "记录")
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.FormatListBulleted, Icons.Rounded.History)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F9))
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                Column {
                    HorizontalDivider(color = Color(0x143C3C43), thickness = 1.dp)
                    NavigationBar(
                        modifier = Modifier
                            .hazeChild(state = hazeState)
                            .background(Color(0xFFF5F5F9).copy(alpha = 0.92f)),
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        items.forEachIndexed { index, item ->
                            NavigationBarItem(
                                icon = { Icon(icons[index], contentDescription = item) },
                                label = { Text(item, fontWeight = FontWeight.SemiBold) },
                                selected = selectedItem == index,
                                onClick = { selectedItem = index },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF007AFF),
                                    selectedTextColor = Color(0xFF007AFF),
                                    unselectedIconColor = Color(0xFFA1A1A6),
                                    unselectedTextColor = Color(0xFFA1A1A6),
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState)
            ) {
                when (selectedItem) {
                    0 -> TodayCommuteScreen(paddingValues)
                    1 -> RouteConfigScreen(paddingValues)
                    2 -> HistoryScreen(paddingValues)
                }
            }
        }
    }
}
'''

today_commute_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val BgColor = Color(0xFFF5F5F9)
val CardColor = Color(0xFFFFFFFF)
val PrimaryColor = Color(0xFF007AFF)
val PrimaryGrad = listOf(Color(0xFF2E93FF), Color(0xFF007AFF))
val SuccessColor = Color(0xFF34C759)
val WarningTextColor = Color(0xFFFF9500)
val WarningBgColor = Color(0x1FFF9500)
val TextMain = Color(0xFF111111)
val TextSec = Color(0xFF8A8A8E)
val TextTertiary = Color(0xFFC7C7CC)
val LineBgColor = Color(0xFFE5E5EA)

data class NodeInfo(
    val title: String, val plan: String, val actual: String, val desc: String, 
    var status: String // "done", "current", "pending"
)

@Composable
fun TodayCommuteScreen(paddingValues: PaddingValues) {
    val nodes = remember { mutableStateListOf(
        NodeInfo("到达地铁站", "08:12", "08:12", "已进入地铁站范围", "done"),
        NodeInfo("准备上 3 号线", "08:20", "", "从 A 口进站，预计耗时 8 分钟。", "current"),
        NodeInfo("准备换乘 5 号线", "08:28", "", "按导向标识前往 5 号线站台，预计 6 分钟。", "pending"),
        NodeInfo("准备下地铁", "08:40", "", "在珠江新城站下车，从 B 口出站。", "pending"),
        NodeInfo("前往公司", "08:45", "", "步行前往公司大楼，预计耗时 5 分钟。", "pending")
    )}

    val isCompleted = nodes.all { it.status == "done" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp)
    ) {
        item {
            Text("早上好，李明", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text("4月17日 星期五 · 气温 24°C", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSec, modifier = Modifier.padding(bottom = 24.dp))
            
            if (isCompleted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(24.dp), spotColor = Color(0x0D000000))
                        .background(Brush.verticalGradient(listOf(Color(0xFF4CD964), Color(0xFF34C759))), RoundedCornerShape(24.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎉 恭喜，顺利到达！", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("打卡时间：08:48", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("今日总耗时 48 分钟，提前 12 分钟", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(24.dp), spotColor = Color(0x0D000000))
                        .background(CardColor, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column {
                        Box(modifier = Modifier.background(WarningBgColor, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("缓冲紧张", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WarningTextColor)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("距打卡: 25 分钟", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val currentIdx = nodes.indexOfFirst { it.status == "current" }
                if (currentIdx != -1) {
                    val currNode = nodes[currentIdx]
                    var btnText by remember { mutableStateOf("已完成") }
                    var isDisabled by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .shadow(16.dp, RoundedCornerShape(24.dp), spotColor = Color(0x0D000000))
                            .background(CardColor, RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(currNode.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextMain)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(currNode.desc, fontSize = 15.sp, color = TextSec)
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            Button(
                                onClick = {
                                    isDisabled = true
                                    btnText = "记录中..."
                                    // Trigger mocked network update
                                },
                                enabled = !isDisabled,
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor, disabledContainerColor = PrimaryColor.copy(alpha = 0.5f))
                            ) {
                                Text(btnText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text("通勤进度", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        item {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(24.dp), spotColor = Color(0x0D000000))
                    .background(CardColor, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    nodes.forEachIndexed { index, node ->
                        val isLast = index == nodes.size - 1
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(30.dp)) {
                                if (node.status == "done") {
                                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(SuccessColor), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                } else if (node.status == "current") {
                                    val infiniteTransition = rememberInfiniteTransition()
                                    val pulse by infiniteTransition.animateFloat(
                                        initialValue = 0f, targetValue = 1f,
                                        animationSpec = infiniteRepeatable(animation = tween(1500), repeatMode = RepeatMode.Restart)
                                    )
                                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                        Box(modifier = Modifier.size((12 + pulse * 12).dp).clip(CircleShape).background(PrimaryColor.copy(alpha = 1f - pulse)))
                                        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(PrimaryColor))
                                    }
                                } else {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(TextTertiary))
                                }
                                
                                if (!isLast) {
                                    val trackColor = if (node.status == "done") SuccessColor else LineBgColor
                                    Canvas(modifier = Modifier.width(3.dp).height(52.dp).padding(vertical = 4.dp)) {
                                        drawLine(color = trackColor, start = Offset(size.width/2, 0f), end = Offset(size.width/2, size.height), strokeWidth = 3.dp.toPx())
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.padding(top = if (node.status == "current") 2.dp else 0.dp)) {
                                Text(node.title, fontSize = 16.sp, fontWeight = if (node.status == "current") FontWeight.SemiBold else FontWeight.Medium, color = if (node.status == "pending") TextTertiary else TextMain)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(if (node.status == "done") " (实际)" else " (计划)", fontSize = 13.sp, color = TextSec)
                            }
                        }
                    }
                }
            }
        }
    }
}
'''

route_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RouteConfigScreen(paddingValues: PaddingValues) {
    val nodes = listOf(
        Pair("到达地铁站", "已进入地铁站范围..."),
        Pair("准备上 3 号线", "从 A 口进站，预计耗时..."),
        Pair("准备换乘 5 号线", "按导向标识前往 5 号线..."),
        Pair("准备下地铁", "在珠江新城站下车..."),
        Pair("前往公司", "步行前往公司大楼...")
    )
    
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp)
    ) {
        item {
            Text("路线配置", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text("共 5 个节点 · 预计 45 分钟", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSec, modifier = Modifier.padding(bottom = 24.dp))
        }

        items(nodes.size) { i ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .shadow(16.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0D000000))
                    .background(CardColor, RoundedCornerShape(18.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.padding(start = 24.dp)) { // Placeholder for drag handle
                    Text(nodes[i].first, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(nodes[i].second, fontSize = 14.sp, color = TextSec)
                }
            }
        }

        item {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor.copy(alpha = 0.08f), contentColor = PrimaryColor)
            ) {
                Text("+ 添加新节点", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
'''

history_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HistoryScreen(paddingValues: PaddingValues) {
    val historyData = listOf(
        Triple("4月16日 周四", "08:52 打卡", "准时" to SuccessColor),
        Triple("4月15日 周三", "08:45 打卡", "准时" to SuccessColor),
        Triple("4月14日 周二", "09:05 打卡", "迟到" to WarningTextColor)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp, start = 20.dp, end = 20.dp)
    ) {
        item {
            Text("历史记录", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text("本月出勤表现", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSec, modifier = Modifier.padding(bottom = 24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f).shadow(16.dp, RoundedCornerShape(20.dp), spotColor = Color(0x0D000000)).background(CardColor, RoundedCornerShape(20.dp)).padding(20.dp)) {
                    Column {
                        Text("准点次数", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSec)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("14", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    }
                }
                Box(modifier = Modifier.weight(1f).shadow(16.dp, RoundedCornerShape(20.dp), spotColor = Color(0x0D000000)).background(CardColor, RoundedCornerShape(20.dp)).padding(20.dp)) {
                    Column {
                        Text("迟到/异常", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSec)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("1", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = WarningTextColor)
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text("最近记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Spacer(modifier = Modifier.height(16.dp))
        }

        items(historyData.size) { i ->
            val data = historyData[i]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .shadow(12.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0D000000))
                    .background(CardColor, RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, alignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column {
                        Text(data.first, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(data.second, fontSize = 14.sp, color = TextSec)
                    }
                    Box(modifier = Modifier.background(if(data.third.first == "迟到") WarningBgColor else SuccessColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(data.third.first, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = data.third.second)
                    }
                }
            }
        }
    }
}
'''

with open(f"{pkg_path}/MainScreen.kt", "w", encoding="utf-8") as f:
    f.write(main_screen_code)

with open(f"{pkg_path}/TodayCommuteScreen.kt", "w", encoding="utf-8") as f:
    f.write(today_commute_code)

with open(f"{pkg_path}/RouteConfigScreen.kt", "w", encoding="utf-8") as f:
    f.write(route_code)

with open(f"{pkg_path}/HistoryScreen.kt", "w", encoding="utf-8") as f:
    f.write(history_code)

