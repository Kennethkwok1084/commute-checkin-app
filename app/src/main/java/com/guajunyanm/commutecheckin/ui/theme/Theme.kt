package com.guajunyanm.commutecheckin.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = hyper_light_primary,
    onPrimary = hyper_light_onPrimary,
    primaryContainer = hyper_light_primary,
    onPrimaryContainer = hyper_light_onPrimary,
    background = hyper_light_background,
    onBackground = hyper_light_onBackground,
    surface = hyper_light_surface,
    onSurface = hyper_light_onSurface,
    surfaceVariant = hyper_light_surfaceVariant,
    onSurfaceVariant = hyper_light_onSurfaceVariant,
)

private val DarkColors = darkColorScheme(
    primary = hyper_dark_primary,
    onPrimary = hyper_dark_onPrimary,
    primaryContainer = hyper_dark_primary,
    onPrimaryContainer = hyper_dark_onPrimary,
    background = hyper_dark_background,
    onBackground = hyper_dark_onBackground,
    surface = hyper_dark_surface,
    onSurface = hyper_dark_onSurface,
    surfaceVariant = hyper_dark_surfaceVariant,
    onSurfaceVariant = hyper_dark_onSurfaceVariant,
)

@Composable
fun CommutecheckinappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // 恢复 Android 莫奈系统的动态取色 (Dynamic Color)
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

