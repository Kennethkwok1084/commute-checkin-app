import os
import io

MAIN_KT = '''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

enum class AppScreen(val label: String, val icon: ImageVector) {
    Today("今日通勤", Icons.Default.DirectionsTransit),
    Route("打卡路线", Icons.Default.Timeline),
    History("历史通勤", Icons.Default.History),
    Settings("偏好设置", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    var currentScreen by remember { mutableStateOf(AppScreen.Today) }
    val hazeState = remember { HazeState() }

    // 使用渐变背景来凸显高级毛玻璃的漫反射质感
    val appBackground = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent, // 让底层背景透出来
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(currentScreen.label, fontWeight = FontWeight.Medium) },
                modifier = Modifier
                    .hazeChild(
                        state = hazeState, 
                        style = HazeStyle(
                            blurRadius = 25.dp, 
                            tint = MaterialTheme.colorScheme.background.copy(alpha = 0.5f)
                        )
                    )
                    .fillMaxWidth(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent, // 交给 Haze 渲染毛玻璃
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .hazeChild(
                        state = hazeState, 
                        style = HazeStyle(
                            blurRadius = 25.dp, 
                            tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        )
                    )
                    .fillMaxWidth(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp // 纯平处理，移除阴影
            ) {
                AppScreen.values().forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label, style = MaterialTheme.typography.labelSmall) },
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = Color.Transparent, // 移除安卓原生的圆点底色块，走向流线型
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentScreen == AppScreen.Route) {
                FloatingActionButton(
                    onClick = { /* TODO */ },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(0.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Node")
                }
            }
        }
    ) { innerPadding ->
        // 在这里使用 haze 包裹整个可滑动区域。
        // 这意味着里面的列表在滑动到 topBar/bottomBar 区域下面时，会被 haze 捕获并进行毛玻璃模糊计算！
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appBackground) // 美化底层背景
                .haze(state = hazeState)
        ) {
            when (currentScreen) {
                AppScreen.Today -> TodayCommuteScreen(innerPadding)
                AppScreen.Route -> RouteConfigScreen(innerPadding)
                AppScreen.History -> HistoryScreen(innerPadding)
                AppScreen.Settings -> SettingsScreen(innerPadding)
            }
        }
    }
}
'''

path = "app/src/main/java/com/guajunyanm/commutecheckin/ui/screens/MainScreen.kt"
with io.open(path, "w", encoding="utf-8") as f:
    f.write(MAIN_KT)

print("MainScreen updated with true Haze Glassmorphism")
