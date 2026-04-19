package com.guajunyanm.commutecheckin

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.guajunyanm.commutecheckin.ui.screens.MainScreen
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.ui.theme.CommutecheckinappTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CommuteNotificationManager(this).createChannels()
        requestNotificationPermissionIfNeeded()

        val deepLinkPath = intent?.data?.path?.trim('/')
        val action = intent?.action
        val autoStartCommute =
            action == CommuteNotificationManager.ACTION_START_COMMUTE ||
                action == CommuteNotificationManager.ACTION_START_OFF_DUTY ||
                deepLinkPath == "start" ||
                deepLinkPath == "start-off-duty"

        val initialTab = when {
            action == CommuteNotificationManager.ACTION_OPEN_TODAY || deepLinkPath == "today" -> 0
            action == CommuteNotificationManager.ACTION_OPEN_ROUTES || deepLinkPath == "routes" -> 1
            action == CommuteNotificationManager.ACTION_OPEN_EXCEPTION || deepLinkPath == "exception" -> 2
            else -> 0
        }

        enableEdgeToEdge()
        setContent {
            CommutecheckinappTheme {
                MainScreen(
                    autoStartCommute = autoStartCommute,
                    initialTab = initialTab,
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val granted = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(permission)
        }
    }
}

