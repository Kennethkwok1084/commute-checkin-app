package com.guajunyanm.commutecheckin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AuthScreen(
    isLoading: Boolean,
    snackbarHostState: SnackbarHostState,
    onLogin: (String, String) -> Unit,
    onRegisterAndLogin: (String, String) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localHint by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = CommuteColors.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFE0EAFC), Color(0xFFCFDEF3))))
                .padding(paddingValues),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
            ) {
                Text(
                    text = "通勤打卡",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = CommuteColors.TextMain,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    text = "让每天早晨从容不迫",
                    fontSize = 16.sp,
                    color = CommuteColors.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Spacer(modifier = Modifier.height(44.dp))

                CommuteTextInput(
                    value = username,
                    onValueChange = {
                        username = it
                        localHint = null
                    },
                    placeholder = "账号 / 手机号",
                    modifier = Modifier
                        .fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(14.dp))

                CommuteTextInput(
                    value = password,
                    onValueChange = {
                        password = it
                        localHint = null
                    },
                    placeholder = "密码 / 验证码",
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth(),
                )

                if (!localHint.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(localHint!!, fontSize = 12.sp, color = CommuteColors.Danger)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        when {
                            username.isBlank() -> localHint = "请输入用户名"
                            password.length < 6 -> localHint = "密码至少 6 位"
                            else -> onRegisterAndLogin(username.trim(), password)
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CommuteColors.Primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("登录 / 注册", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "点击即代表同意《用户协议》",
                    fontSize = 13.sp,
                    color = CommuteColors.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "已有账号时如登录失败，可重试使用登录接口",
                    fontSize = 12.sp,
                    color = CommuteColors.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Button(
                    onClick = {
                        when {
                            username.isBlank() -> localHint = "请输入用户名"
                            password.length < 6 -> localHint = "密码至少 6 位"
                            else -> onLogin(username.trim(), password)
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0x12007AFF),
                        contentColor = CommuteColors.Primary,
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp),
                ) {
                    Text("仅登录", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}