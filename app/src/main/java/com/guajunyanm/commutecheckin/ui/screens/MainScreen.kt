package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.guajunyanm.commutecheckin.ui.viewmodel.MainViewModel

@Composable
fun MainScreen(
    autoStartCommute: Boolean,
    initialTab: Int,
    mainViewModel: MainViewModel = viewModel(),
) {
    var selectedItem by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val uiState by mainViewModel.uiState.collectAsState()
    val authState by mainViewModel.authState.collectAsState()
    val message by mainViewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(autoStartCommute, authState.isLoggedIn) {
        if (autoStartCommute && authState.isLoggedIn) {
            mainViewModel.startCommute()
            selectedItem = 0
        }
    }

    LaunchedEffect(initialTab, authState.isLoggedIn) {
        if (authState.isLoggedIn) {
            selectedItem = initialTab.coerceIn(0, 3)
        }
    }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            mainViewModel.consumeMessage()
        }
    }

    val items = listOf("首页", "路线", "历史", "设置")
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.Route, Icons.Rounded.History, Icons.Rounded.Settings)

    if (!authState.isLoggedIn) {
        AuthScreen(
            isLoading = authState.isLoading,
            snackbarHostState = snackbarHostState,
            onLogin = { username, password ->
                mainViewModel.login(
                    username = username,
                    password = password,
                    registerIfMissing = false,
                )
            },
            onRegisterAndLogin = { username, password ->
                mainViewModel.login(
                    username = username,
                    password = password,
                    registerIfMissing = true,
                )
            },
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CommuteColors.Background),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(CommuteColors.Background.copy(alpha = 0.94f)),
                ) {
                    HorizontalDivider(color = CommuteColors.Divider, thickness = 1.dp)
                    NavigationBar(
                        modifier = Modifier.height(78.dp),
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                    ) {
                        items.forEachIndexed { index, item ->
                            NavigationBarItem(
                                icon = { Icon(icons[index], contentDescription = item) },
                                label = { Text(item, fontWeight = FontWeight.SemiBold) },
                                selected = selectedItem == index,
                                onClick = { selectedItem = index },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CommuteColors.Primary,
                                    selectedTextColor = CommuteColors.Primary,
                                    unselectedIconColor = CommuteColors.TextSecondary,
                                    unselectedTextColor = CommuteColors.TextSecondary,
                                    indicatorColor = Color.Transparent,
                                ),
                            )
                        }
                    }
                }
            },
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedItem) {
                    0 -> TodayCommuteScreen(
                        paddingValues = paddingValues,
                        uiModel = uiState,
                        onStartCommute = mainViewModel::startCommute,
                        onCompleteCurrentNode = mainViewModel::completeCurrentNode,
                        onReportException = { mainViewModel.reportException(type = "通勤异常", note = "节点推进受阻") },
                    )

                    1 -> RouteConfigScreen(
                        paddingValues = paddingValues,
                        uiModel = uiState,
                        onCreateRouteProfile = mainViewModel::createRouteProfile,
                        onRenameRouteProfile = mainViewModel::renameRouteProfile,
                        onDeleteRouteProfile = mainViewModel::deleteRouteProfile,
                        onSwitchRouteProfile = mainViewModel::switchRouteProfile,
                        onAddRoute = mainViewModel::addRoute,
                        onUpdateRoute = mainViewModel::updateRoute,
                        onDeleteRoute = mainViewModel::deleteRoute,
                        onMoveUp = mainViewModel::moveRouteUp,
                        onMoveDown = mainViewModel::moveRouteDown,
                        onUpdateRouteLocation = mainViewModel::updateRouteLocation,
                        onUpdateOnDutyTime = mainViewModel::updateOnDutyTime,
                    )

                    2 -> ExceptionScreen(
                        paddingValues = paddingValues,
                        uiModel = uiState,
                        onReportException = mainViewModel::reportException,
                        onResolveException = mainViewModel::resolveException,
                    )

                    3 -> SettingsScreen(
                        paddingValues = paddingValues,
                        uiModel = uiState,
                        onScheduleReminder = { mainViewModel.scheduleReminderAfter(25) },
                        onLogout = mainViewModel::logout,
                    )
                }
            }
        }
    }
}
