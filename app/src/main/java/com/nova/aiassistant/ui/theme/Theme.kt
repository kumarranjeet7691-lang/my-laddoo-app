package com.nova.aiassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NovaBg = Color(0xFF080B14)
val NovaSurface = Color(0xFF101626)
val NovaSurfaceHigh = Color(0xFF18223A)
val NovaCyan = Color(0xFF22D3EE)
val NovaViolet = Color(0xFF8B5CF6)
val NovaEmerald = Color(0xFF34D399)
val NovaAmber = Color(0xFFFBBF24)
val NovaRose = Color(0xFFFB7185)
val NovaTextPrimary = Color(0xFFF1F5F9)
val NovaTextSecondary = Color(0xFF94A3B8)
val NovaBorder = Color(0xFF243252)

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaCyan,
    onPrimary = Color(0xFF041118),
    secondary = NovaViolet,
    onSecondary = Color.White,
    background = NovaBg,
    onBackground = NovaTextPrimary,
    surface = NovaSurface,
    onSurface = NovaTextPrimary,
    surfaceVariant = NovaSurfaceHigh,
    onSurfaceVariant = NovaTextSecondary,
    outline = NovaBorder,
    error = NovaRose
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        content = content
    )
}
