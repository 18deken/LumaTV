package com.atvluma.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LumaColors = darkColorScheme(
    primary = LumaGold,
    onPrimary = LumaBackground,
    primaryContainer = LumaGoldLight,
    onPrimaryContainer = LumaBackground,
    secondary = LumaGoldLight,
    onSecondary = LumaBackground,
    background = LumaBackground,
    onBackground = LumaText,
    surface = LumaSurface,
    onSurface = LumaText,
    surfaceVariant = LumaSurfaceVariant,
    onSurfaceVariant = LumaMuted,
    outline = LumaBorder,
    outlineVariant = LumaDivider,
    inverseSurface = LumaText,
    inverseOnSurface = LumaBackground
)

@Composable
fun LumaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LumaColors, content = content)
}
