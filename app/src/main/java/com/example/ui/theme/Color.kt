package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val CoralPrimary = Color(0xFFFF2D55)
val SunsetOrange = Color(0xFFFF8A3D)
val AmberGold = Color(0xFFFFC145)
val ElectricViolet = Color(0xFF8A3FFC)
val MagentaBloom = Color(0xFFD62976)

val LightBackground = Color(0xFFFAFAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F2F6)
val LightOutline = Color(0xFFE3E5EC)
val LightTextPrimary = Color(0xFF121318)
val LightTextSecondary = Color(0xFF636878)

val DarkBackground = Color(0xFF0C0C10)
val DarkSurface = Color(0xFF15151C)
val DarkSurfaceVariant = Color(0xFF21222C)
val DarkOutline = Color(0xFF2E303D)
val DarkTextPrimary = Color(0xFFF6F7FB)
val DarkTextSecondary = Color(0xFFA0A5B5)

val StoryRingBrush: Brush = Brush.linearGradient(
    colors = listOf(
        AmberGold,
        SunsetOrange,
        CoralPrimary,
        MagentaBloom,
        ElectricViolet,
    )
)

val AccentButtonBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        CoralPrimary,
        MagentaBloom,
        ElectricViolet,
    )
)
