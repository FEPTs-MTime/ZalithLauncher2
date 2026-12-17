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

package com.movtery.zalithlauncher.mtime

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** Палитра лаунчера MTime (та же, что в Windows-версии). */
object MTimeColors {
    val Outline = Color(0xFF050608)
    val Field = Color(0xFF0C0E13)
    val Surface = Color(0xFF14171E)
    val SurfaceHi = Color(0xFF1D222C)
    val Line = Color(0xFF2B313D)
    val Blue = Color(0xFF3DB8F5)
    val Lime = Color(0xFFB6F23A)
    val LimePressed = Color(0xFF93C928)
    val ChipChecked = Color(0xFF1B2A33)
    val Text = Color(0xFFEDEFF2)
    val Muted = Color(0xFF8A93A3)
    val Danger = Color(0xFFFF7A7A)

    val WindowBg = Brush.verticalGradient(listOf(Color(0xFF171A22), Color(0xFF0C0E13), Color(0xFF07080B)))
}

/** Прямоугольник со «ступенчатыми» углами (пиксельная рамка). */
class PixelShape(private val step: Dp = 3.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = with(density) { step.toPx() }.coerceAtMost(min(size.width, size.height) / 2f)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(s, 0f); lineTo(w - s, 0f); lineTo(w - s, s); lineTo(w, s)
            lineTo(w, h - s); lineTo(w - s, h - s); lineTo(w - s, h); lineTo(s, h)
            lineTo(s, h - s); lineTo(0f, h - s); lineTo(0f, s); lineTo(s, s)
            close()
        }
        return Outline.Generic(path)
    }
}

fun Modifier.pixelPanel(
    fill: Color = MTimeColors.Surface,
    stroke: Color = MTimeColors.Line,
    step: Dp = 3.dp
): Modifier {
    val shape = PixelShape(step)
    return this.clip(shape).background(fill, shape).border(2.dp, stroke, shape)
}

private fun Typography.withFont(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f)
)

@Composable
fun MTimeTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val font = remember {
        runCatching { FontFamily(Font("mtime/Monocraft.ttf", context.assets)) }.getOrDefault(FontFamily.Monospace)
    }
    val scheme = darkColorScheme(
        primary = MTimeColors.Lime, onPrimary = MTimeColors.Field,
        secondary = MTimeColors.Blue, onSecondary = MTimeColors.Field,
        background = MTimeColors.Field, onBackground = MTimeColors.Text,
        surface = MTimeColors.Surface, onSurface = MTimeColors.Text,
        surfaceVariant = MTimeColors.SurfaceHi, onSurfaceVariant = MTimeColors.Muted,
        outline = MTimeColors.Line,
        error = MTimeColors.Danger, onError = MTimeColors.Field
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography().withFont(font)
    ) {
        // Без Surface цвет текста по умолчанию чёрный: задаём белый для всех окон и диалогов
        CompositionLocalProvider(LocalContentColor provides MTimeColors.Text, content = content)
    }
}

/** Фон окна с учётом системных панелей. */
@Composable
fun MTimeScreen(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MTimeColors.WindowBg)
            .systemBarsPadding()
    ) { content() }
}

/** Картинка из assets (например "mtime/icon.png"); null, если файла нет. */
@Composable
fun rememberAssetImage(path: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(path) {
        runCatching {
            context.assets.open(path).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()
    }
}

/** Логотип «MineTime» (или любая пара слов: синее + салатовое). */
@Composable
fun MTimeLogo(fontSize: TextUnit, left: String = "Mine", right: String = "Time") {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = MTimeColors.Blue)) { append(left) }
            withStyle(SpanStyle(color = MTimeColors.Lime)) { append(right) }
        },
        fontSize = fontSize
    )
}

@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = PixelShape(3.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 6.dp, vertical = 4.dp) else ButtonDefaults.ContentPadding,
        colors = if (primary) ButtonDefaults.buttonColors(
            containerColor = MTimeColors.Lime, contentColor = MTimeColors.Field,
            disabledContainerColor = MTimeColors.SurfaceHi, disabledContentColor = MTimeColors.Muted
        ) else ButtonDefaults.buttonColors(
            containerColor = MTimeColors.SurfaceHi, contentColor = MTimeColors.Text,
            disabledContainerColor = MTimeColors.Surface, disabledContentColor = MTimeColors.Muted
        ),
        border = BorderStroke(2.dp, if (primary && enabled) MTimeColors.LimePressed else MTimeColors.Line)
    ) { Text(text, fontSize = if (compact) 12.sp else 14.sp, maxLines = 1) }
}

@Composable
fun PixelField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    password: Boolean = false,
    maxLength: Int = Int.MAX_VALUE
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onValueChange(it) },
        singleLine = true,
        enabled = enabled,
        label = { Text(label) },
        modifier = modifier,
        shape = PixelShape(3.dp),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MTimeColors.Blue,
            unfocusedBorderColor = MTimeColors.Line,
            focusedContainerColor = MTimeColors.Field,
            unfocusedContainerColor = MTimeColors.Field,
            disabledContainerColor = MTimeColors.Field
        )
    )
}
