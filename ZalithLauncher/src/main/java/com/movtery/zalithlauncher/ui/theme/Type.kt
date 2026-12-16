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

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.movtery.zalithlauncher.R

/** Пиксельный шрифт Monocraft для всего интерфейса */
val MonocraftFamily = FontFamily(Font(R.font.monocraft))

private val base = Typography()

val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = MonocraftFamily),
    displayMedium = base.displayMedium.copy(fontFamily = MonocraftFamily),
    displaySmall = base.displaySmall.copy(fontFamily = MonocraftFamily),
    headlineLarge = base.headlineLarge.copy(fontFamily = MonocraftFamily),
    headlineMedium = base.headlineMedium.copy(fontFamily = MonocraftFamily),
    headlineSmall = base.headlineSmall.copy(fontFamily = MonocraftFamily),
    titleLarge = base.titleLarge.copy(fontFamily = MonocraftFamily),
    titleMedium = base.titleMedium.copy(fontFamily = MonocraftFamily),
    titleSmall = base.titleSmall.copy(fontFamily = MonocraftFamily),
    bodyLarge = base.bodyLarge.copy(fontFamily = MonocraftFamily),
    bodyMedium = base.bodyMedium.copy(fontFamily = MonocraftFamily),
    bodySmall = base.bodySmall.copy(fontFamily = MonocraftFamily),
    labelLarge = base.labelLarge.copy(fontFamily = MonocraftFamily),
    labelMedium = base.labelMedium.copy(fontFamily = MonocraftFamily),
    labelSmall = base.labelSmall.copy(fontFamily = MonocraftFamily),
)
