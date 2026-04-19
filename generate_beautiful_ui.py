import os

pkg_path = r"app/src/main/java/com/guajunyanm/commutecheckin/ui/screens"
os.makedirs(pkg_path, exist_ok=True)

main_screen_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

@Composable
fun MainScreen() {
    var selectedItem by remember { mutableIntStateOf(0) }
    val hazeState = remember { HazeState() }
    
    val items = listOf("今日通勤", "路线", "设置")
    val icons = listOf(Icons.Rounded.DirectionsTransit, Icons.Rounded.Timeline, Icons.Rounded.Settings)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F7)) // iOS light background
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    modifier = Modifier.hazeChild(
                        state = hazeState,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    containerColor = Color.White.copy(alpha = 0.5f), // Glassmorphism Look
                    tonalElevation = 0.dp
                ) {
                    items.forEachIndexed { index, item ->
                        NavigationBarItem(
                            icon = { Icon(icons[index], contentDescription = item) },
                            label = { Text(item, fontWeight = FontWeight.Medium) },
                            selected = selectedItem == index,
                            onClick = { selectedItem = index },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF007AFF),
                                selectedTextColor = Color(0xFF007AFF),
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = Color.Transparent
                            )
                        )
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
                    1 -> Spacer(Modifier.fillMaxSize()) // RouteConfigScreen placeholder
                    2 -> Spacer(Modifier.fillMaxSize()) // SettingsScreen placeholder
                }
            }
        }
    }
}
'''

today_commute_code = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class CommuteNode(
    val title: String,
    val time: String,
    val icon: ImageVector,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)

@Composable
fun TodayCommuteScreen(paddingValues: PaddingValues) {
    val nodes = listOf(
        CommuteNode("准备出门", "08:00", Icons.Rounded.DirectionsRun, isCompleted = true, isCurrent = false),
        CommuteNode("到达地铁站", "08:15", Icons.Rounded.DirectionsSubway, isCompleted = true, isCurrent = false),
        CommuteNode("上 3 号线", "08:20", Icons.Rounded.DirectionsSubway, isCompleted = false, isCurrent = true),
        CommuteNode("换乘 5 号线", "08:45", Icons.Rounded.DirectionsSubway, isCompleted = false, isCurrent = false),
        CommuteNode("前往公司", "09:10", Icons.Rounded.Work, isCompleted = false, isCurrent = false)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(top = 48.dp, bottom = 48.dp, start = 24.dp, end = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeaderSection()
        }

        itemsIndexed(nodes) { index, node ->
            CommuteNodeCard(
                node = node,
                isLast = index == nodes.size - 1
            )
        }
    }
}

@Composable
fun HeaderSection() {
    Column(modifier = Modifier.padding(bottom = 32.dp)) {
        Text(
            text = "距离打卡仅剩",
            fontSize = 17.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "35",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Text(
                text = "分钟",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp, start = 8.dp)
            )
        }
        Text(
            text = "进度良好，预计 09:15 到达",
            fontSize = 15.sp,
            color = Color(0xFF34C759), // iOS style green
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
fun CommuteNodeCard(node: CommuteNode, isLast: Boolean) {
    val cardBg = if (node.isCurrent) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.6f)
    val textColor = if (node.isCompleted) Color(0xFF8E8E93) else Color.Black
    val iconColor = if (node.isCompleted) Color(0xFF34C759) else if (node.isCurrent) Color(0xFF007AFF) else Color(0xFF8E8E93)
    val trackColor = if (node.isCompleted) Color(0xFF34C759) else Color(0xFFE5E5EA)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (!isLast) {
                    val strokeWidth = 2.dp.toPx()
                    val startX = 14.dp.toPx()
                    val startY = 32.dp.toPx()
                    val endY = size.height + 16.dp.toPx()
                    
                    if (node.isCompleted) {
                        drawLine(
                            color = trackColor,
                            start = Offset(startX, startY),
                            end = Offset(startX, endY),
                            strokeWidth = strokeWidth
                        )
                    } else {
                        drawLine(
                            color = trackColor,
                            start = Offset(startX, startY),
                            end = Offset(startX, endY),
                            strokeWidth = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    }
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (node.isCurrent) Color(0xFF007AFF).copy(alpha = 0.15f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (node.isCompleted) Icons.Rounded.Check else node.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(if (node.isCurrent || node.isCompleted) 18.dp else 16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(cardBg)
                .clickable { /* TBD */ }
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = node.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "预计 " + node.time,
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93),
                        fontWeight = FontWeight.Medium
                    )
                }

                if (node.isCurrent) {
                    Button(
                        onClick = { /* Check */ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text("完成", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
