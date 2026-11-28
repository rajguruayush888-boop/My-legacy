package com.mylegacy.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LegacyGold = Color(0xFFD6B35A)
private val LegacyBlack = Color(0xFF0B0B0D)
private val Panel = Color(0xFF19191D)
private val SoftWhite = Color(0xFFF4F0E7)

private val LegacyColors = darkColorScheme(
    primary = LegacyGold,
    onPrimary = Color(0xFF17130A),
    background = LegacyBlack,
    onBackground = SoftWhite,
    surface = Panel,
    onSurface = SoftWhite,
    secondary = Color(0xFFB99A50),
    outline = Color(0xFF49443A)
)

@Composable
fun MyLegacyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LegacyColors, typography = Typography(), content = content)
}
