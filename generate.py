import os

pkg_path = r"app/src/main/java/com/guajunyanm/commutecheckin/ui/screens"

with open(f"{pkg_path}/MainScreen.kt", "r", encoding="utf-8") as f:
    code = f.read()

code = code.replace("1 -> Spacer(Modifier.fillMaxSize()) // RouteConfigScreen placeholder", "1 -> RouteConfigScreen(paddingValues)")
code = code.replace("2 -> Spacer(Modifier.fillMaxSize()) // SettingsScreen placeholder", "2 -> SettingsScreen(paddingValues)")

with open(f"{pkg_path}/MainScreen.kt", "w", encoding="utf-8") as f:
    f.write(code)

with open(f"{pkg_path}/RouteConfigScreen.kt", "w", encoding="utf-8") as f:
    f.write('''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun RouteConfigScreen(paddingValues: PaddingValues) {
    Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
        Text("路线规划 - 敬请期待")
    }
}
''')

with open(f"{pkg_path}/SettingsScreen.kt", "w", encoding="utf-8") as f:
    f.write('''package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun SettingsScreen(paddingValues: PaddingValues) {
    Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
        Text("系统级参数配置 - 敬请期待")
    }
}
''')
