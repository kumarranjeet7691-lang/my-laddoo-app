package com.nova.aiassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

enum class LaddooThemeId(val id: String, val label: String, val swatch: Color) {
    NOCTRA_PURPLE("noctra", "Noctra Purple", Color(0xFFA855F7)),
    MIDNIGHT_CYAN("midnight", "Midnight Cyan", Color(0xFF22D3EE)),
    ROSE_PINK("rose", "Rose Aesthetic", Color(0xFFFB7185)),
    ROYAL_GOLD("gold", "Royal Gold", Color(0xFFFBBF24)),
    LIGHT_CLEAN("light", "Clean Light", Color(0xFF0284C7));

    companion object {
        fun fromId(id: String?): LaddooThemeId =
            entries.firstOrNull { it.id == id } ?: NOCTRA_PURPLE
    }
}

private val NoctraScheme = darkColorScheme(
    primary = Color(0xFFA855F7),
    onPrimary = Color.White,
    secondary = Color(0xFFC4A1FF),
    onSecondary = Color(0xFF080611),
    background = Color(0xFF080611),
    onBackground = Color(0xFFF6F3FF),
    surface = Color(0xFF100B1D),
    onSurface = Color(0xFFF6F3FF),
    surfaceVariant = Color(0xFF171126),
    onSurfaceVariant = Color(0xFFA398BF),
    outline = Color(0xFF2E224A),
    error = Color(0xFFFB7185)
)

private val MidnightScheme = darkColorScheme(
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

private val RoseScheme = darkColorScheme(
    primary = Color(0xFFFB7185),
    onPrimary = Color(0xFF2A0712),
    secondary = Color(0xFFF472B6),
    onSecondary = Color.White,
    background = Color(0xFF12080E),
    onBackground = Color(0xFFFDF2F8),
    surface = Color(0xFF1F0F18),
    onSurface = Color(0xFFFDF2F8),
    surfaceVariant = Color(0xFF2C1623),
    onSurfaceVariant = Color(0xFFE5B8CB),
    outline = Color(0xFF4B263B),
    error = Color(0xFFFF6B6B)
)

private val GoldScheme = darkColorScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = Color(0xFF1A1202),
    secondary = Color(0xFFF59E0B),
    onSecondary = Color.Black,
    background = Color(0xFF0B0A07),
    onBackground = Color(0xFFFEF9EC),
    surface = Color(0xFF17140E),
    onSurface = Color(0xFFFEF9EC),
    surfaceVariant = Color(0xFF241F16),
    onSurfaceVariant = Color(0xFFD6C8A5),
    outline = Color(0xFF423823),
    error = NovaRose
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48)
)

@Composable
fun NovaTheme(
    themeId: LaddooThemeId = LaddooThemeId.MIDNIGHT_CYAN,
    content: @Composable () -> Unit
) {
    val scheme = when (themeId) {
        LaddooThemeId.NOCTRA_PURPLE -> NoctraScheme
        LaddooThemeId.MIDNIGHT_CYAN -> MidnightScheme
        LaddooThemeId.ROSE_PINK -> RoseScheme
        LaddooThemeId.ROYAL_GOLD -> GoldScheme
        LaddooThemeId.LIGHT_CLEAN -> LightScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
