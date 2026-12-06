package com.example.chatspromoclone.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ChatspromoDarkColorScheme = darkColorScheme(
    primary = WhatsAppEmerald,
    onPrimary = Color(0xFF002019),
    primaryContainer = WhatsAppDeepForest,
    onPrimaryContainer = Color.White,
    secondary = WhatsAppTealGreen,
    onSecondary = Color.White,
    tertiary = WhatsAppBrightGreen,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DarkOutline,
    error = DangerRed,
    onError = Color.White
)

@Composable
fun ChatspromoTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = WhatsAppDeepForest.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = ChatspromoDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
