/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Фирменная тёмная схема MTime: лаймовый акцент, синий второй цвет, графитовые поверхности. */
val MTimeLime = Color(0xFFB6F23A)
val MTimeBlue = Color(0xFF3DB8F5)

val mtimeDark: ColorScheme = darkColorScheme(
    primary = MTimeLime, onPrimary = Color(0xFF1E2D00),
    primaryContainer = Color(0xFF2E4300), onPrimaryContainer = Color(0xFFCBFF5C),
    secondary = MTimeBlue, onSecondary = Color(0xFF00334A),
    secondaryContainer = Color(0xFF1B2A33), onSecondaryContainer = Color(0xFFBFE7FB),
    tertiary = Color(0xFFCBFF5C), onTertiary = Color(0xFF263500),
    tertiaryContainer = Color(0xFF3F5A00), onTertiaryContainer = Color(0xFFE2FF9E),
    error = Color(0xFFFF7A7A), onError = Color(0xFF3B0000),
    errorContainer = Color(0xFF5C1A1A), onErrorContainer = Color(0xFFFFD6D6),
    background = Color(0xFF0C0E13), onBackground = Color(0xFFEDEFF2),
    surface = Color(0xFF14171E), onSurface = Color(0xFFEDEFF2),
    surfaceVariant = Color(0xFF1D222C), onSurfaceVariant = Color(0xFF8A93A3),
    outline = Color(0xFF4A5262), outlineVariant = Color(0xFF2B313D),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFEDEFF2), inverseOnSurface = Color(0xFF14171E),
    inversePrimary = Color(0xFF5B7B00),
    surfaceDim = Color(0xFF0C0E13), surfaceBright = Color(0xFF1D222C),
    surfaceContainerLowest = Color(0xFF050608), surfaceContainerLow = Color(0xFF10131A),
    surfaceContainer = Color(0xFF14171E), surfaceContainerHigh = Color(0xFF1D222C),
    surfaceContainerHighest = Color(0xFF262C37),
)
