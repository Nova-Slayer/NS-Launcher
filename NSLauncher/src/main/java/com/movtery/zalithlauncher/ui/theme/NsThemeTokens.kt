/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Matte Obsidian & Chalk palette — zero cyber/neon accents, high readability,
 * low OLED pixel draw for battery savings.
 */
object NsPalette {
    val Canvas = Color(0xFF09090B)
    val NavBar = Color(0xFF101013)
    val Card = Color(0xFF17171A)
    val Pill = Color(0xFF222226)
    val Elevated = Color(0xFF2C2C32)
    val Border = Color(0xFF2A2A30)
    val BorderStrong = Color(0xFF3F3F46)

    // Neutral chalk accent (zero neon/cyber hue)
    val Accent = Color(0xFFF4F4F5)
    val OnAccent = Color(0xFF09090B)
    val AccentContainer = Color(0xFF2A2A30)
    val OnAccentContainer = Color(0xFFFAFAFA)

    // Calm muted status tones
    val Ready = Color(0xFFA3B18A)
    val Error = Color(0xFFDF6C6C)
    val Warning = Color(0xFFD6A85E)

    val TextPrimary = Color(0xFFF4F4F5)
    val TextSecondary = Color(0xFFB4B4BC)
    val TextMuted = Color(0xFF8C8C96)
}

val NsDarkColorScheme = darkColorScheme(
    primary = NsPalette.Accent,
    onPrimary = NsPalette.OnAccent,
    primaryContainer = NsPalette.AccentContainer,
    onPrimaryContainer = NsPalette.OnAccentContainer,
    secondary = Color(0xFFD4D4D8),
    onSecondary = NsPalette.OnAccent,
    secondaryContainer = NsPalette.Pill,
    onSecondaryContainer = NsPalette.TextPrimary,
    tertiary = Color(0xFFA1A1AA),
    onTertiary = NsPalette.OnAccent,
    tertiaryContainer = NsPalette.Pill,
    onTertiaryContainer = NsPalette.TextPrimary,
    error = NsPalette.Error,
    onError = Color(0xFF1C0707),
    errorContainer = Color(0xFF3E1818),
    onErrorContainer = Color(0xFFFAD1D1),
    background = NsPalette.Canvas,
    onBackground = NsPalette.TextPrimary,
    surface = NsPalette.Card,
    onSurface = NsPalette.TextPrimary,
    surfaceVariant = NsPalette.Pill,
    onSurfaceVariant = NsPalette.TextSecondary,
    outline = NsPalette.Border,
    outlineVariant = NsPalette.BorderStrong,
    scrim = Color(0xFF000000),
    inverseSurface = NsPalette.TextPrimary,
    inverseOnSurface = NsPalette.Canvas,
    inversePrimary = Color(0xFF3F3F46),
    surfaceDim = NsPalette.Canvas,
    surfaceBright = NsPalette.Card,
    surfaceContainerLowest = NsPalette.Canvas,
    surfaceContainerLow = NsPalette.NavBar,
    surfaceContainer = NsPalette.Canvas,
    surfaceContainerHigh = NsPalette.Pill,
    surfaceContainerHighest = NsPalette.Elevated,
)

val NsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)
