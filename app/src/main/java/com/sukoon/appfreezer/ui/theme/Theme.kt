package com.sukoon.appfreezer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SukoonColors {
    val Background = Color(0xFF0A0F14)
    val Surface = Color(0xFF111922)
    val SurfaceElevated = Color(0xFF18222F)
    val SurfaceBorder = Color(0xFF243244)

    val Emerald = Color(0xFF10B981)
    val EmeraldBright = Color(0xFF34D399)
    val EmeraldContainer = Color(0xFF0D2E25)

    val Amber = Color(0xFFF59E0B)
    val AmberContainer = Color(0xFF2E220D)

    val Danger = Color(0xFFEF4444)
    val DangerContainer = Color(0xFF331416)

    val Sky = Color(0xFF38BDF8)
    val SkyContainer = Color(0xFF0F2536)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val SukoonDarkScheme = darkColorScheme(
    primary = SukoonColors.Emerald,
    onPrimary = Color(0xFF021A12),
    primaryContainer = SukoonColors.EmeraldContainer,
    onPrimaryContainer = SukoonColors.EmeraldBright,
    secondary = SukoonColors.Sky,
    onSecondary = Color(0xFF031926),
    secondaryContainer = SukoonColors.SkyContainer,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = SukoonColors.Amber,
    background = SukoonColors.Background,
    onBackground = SukoonColors.TextPrimary,
    surface = SukoonColors.Surface,
    onSurface = SukoonColors.TextPrimary,
    surfaceVariant = SukoonColors.SurfaceElevated,
    onSurfaceVariant = SukoonColors.TextSecondary,
    outline = SukoonColors.SurfaceBorder,
    error = SukoonColors.Danger,
    errorContainer = SukoonColors.DangerContainer,
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun SukoonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SukoonDarkScheme,
        content = content
    )
}
