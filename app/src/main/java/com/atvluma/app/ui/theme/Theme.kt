package com.atvluma.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LumaColors = darkColorScheme(
    primary = LumaGold,
    onPrimary = LumaBackground,
    secondary = LumaGoldLight,
    background = LumaBackground,
    onBackground = LumaText,
    surface = LumaSurface,
    onSurface = LumaText,
    surfaceVariant = LumaSurfaceVariant,
    onSurfaceVariant = LumaMuted
)

@Composable
fun LumaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LumaColors, content = content)
}
