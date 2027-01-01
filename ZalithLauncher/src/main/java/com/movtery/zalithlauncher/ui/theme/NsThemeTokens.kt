/*
 * NS Launcher
 * Copyright (C) 2027 Nova-Slayer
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

object NsPalette {
    val Canvas = Color(0xFF000000)
    val NavBar = Color(0xFF090C10)
    val Card = Color(0xFF0E1116)
    val Pill = Color(0xFF161B22)
    val Border = Color(0xFF1E242D)
    val BorderStrong = Color(0xFF2B3442)
    val Cyan = Color(0xFF22D3EE)
    val OnCyan = Color(0xFF041014)
    val CyanContainer = Color(0xFF0B3A44)
    val OnCyanContainer = Color(0xFFA5F3FC)
    val Emerald = Color(0xFF34D399)
    val OnEmerald = Color(0xFF042117)
    val EmeraldContainer = Color(0xFF064E3B)
    val OnEmeraldContainer = Color(0xFFA7F3D0)
    val Error = Color(0xFFF87171)
    val Warning = Color(0xFFFBBF24)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF8B949E)
}

val NsDarkColorScheme = darkColorScheme(
    primary = NsPalette.Cyan,
    onPrimary = NsPalette.OnCyan,
    primaryContainer = NsPalette.CyanContainer,
    onPrimaryContainer = NsPalette.OnCyanContainer,
    secondary = NsPalette.Emerald,
    onSecondary = NsPalette.OnEmerald,
    secondaryContainer = NsPalette.EmeraldContainer,
    onSecondaryContainer = NsPalette.OnEmeraldContainer,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFBAE6FD),
    error = NsPalette.Error,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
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
    inverseOnSurface = NsPalette.Card,
    inversePrimary = Color(0xFF0891B2),
    surfaceDim = NsPalette.Canvas,
    surfaceBright = NsPalette.Card,
    surfaceContainerLowest = NsPalette.Canvas,
    surfaceContainerLow = NsPalette.NavBar,
    surfaceContainer = NsPalette.Canvas,
    surfaceContainerHigh = NsPalette.Pill,
    surfaceContainerHighest = NsPalette.Border,
)

val NsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)
