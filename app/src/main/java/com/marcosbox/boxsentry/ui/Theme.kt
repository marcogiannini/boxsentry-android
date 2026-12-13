package com.marcosbox.boxsentry.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.marcosbox.boxsentry.checks.Severity

/** Colori di Marco's Box, gli stessi della versione desktop. */
object Brand {
    val Orange = Color(0xFFFF8A1F)
    val OrangeDark = Color(0xFFC2410C)
    val Ok = Color(0xFF3FC15E)
    val Warn = Color(0xFFF5A524)
    val Crit = Color(0xFFF2554F)
    val Info = Color(0xFF5B9BF5)
}

fun Severity.color(): Color = when (this) {
    Severity.OK -> Brand.Ok
    Severity.INFO -> Brand.Info
    Severity.WARNING -> Brand.Warn
    Severity.CRITICAL -> Brand.Crit
}

fun scoreColor(score: Int): Color = when {
    score >= 85 -> Brand.Ok
    score >= 60 -> Brand.Warn
    else -> Brand.Crit
}

private val Dark = darkColorScheme(
    primary = Brand.Orange,
    onPrimary = Color(0xFF1A0E02),
    secondary = Brand.Orange,
    background = Color(0xFF131519),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF131519),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF1C1F25),
    onSurfaceVariant = Color(0xFFA9AFB8),
    surfaceContainer = Color(0xFF1C1F25),
    surfaceContainerHigh = Color(0xFF242830),
    surfaceContainerLow = Color(0xFF181B20),
    outline = Color(0xFF3A3F48),
    outlineVariant = Color(0xFF2C3038),
    error = Brand.Crit,
)

private val Light = lightColorScheme(
    primary = Brand.OrangeDark,
    onPrimary = Color.White,
    secondary = Brand.OrangeDark,
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF16181C),
    surface = Color(0xFFF6F7F9),
    onSurface = Color(0xFF16181C),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF5A606A),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDEFF2),
    surfaceContainerLow = Color(0xFFF0F1F4),
    outline = Color(0xFFCDD1D7),
    outlineVariant = Color(0xFFE1E4E8),
    error = Color(0xFFC62828),
)

@Composable
fun BoxSentryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
