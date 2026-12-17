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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().pixelPanel().padding(16.dp),
        content = content
    )
}

@Composable
private fun CheckRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MTimeColors.Lime,
                checkmarkColor = MTimeColors.Field,
                uncheckedColor = MTimeColors.Line
            )
        )
        Column(Modifier.padding(top = 12.dp)) {
            Text(title, fontSize = 16.sp)
            Text(hint, fontSize = 12.sp, color = MTimeColors.Muted, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/**
 * Настройки лаунчера.
 * @param gamePath папка игры (только для показа: на Android её выбирает Zalith)
 * @param onSave вызывается с новыми настройками; reinstall=true, если игрок подтвердил «Перекачать файлы игры»
 */
@Composable
fun MTimeSettingsScreen(
    initial: MTimeSettingsData,
    maxRamMb: Int,
    gamePath: String,
    onCollectLogs: () -> Unit,
    onCancel: () -> Unit,
    onSave: (settings: MTimeSettingsData, reinstall: Boolean) -> Unit
) {
    val minRam = MTimeSettings.MIN_RAM_MB
    val step = MTimeSettings.RAM_STEP_MB

    var ram by remember { mutableStateOf(initial.ramMb.coerceIn(minRam, maxRamMb).toFloat()) }
    var debug by remember { mutableStateOf(initial.debug) }
    var reinstall by remember { mutableStateOf(false) }
    var disabled by remember { mutableStateOf(MTimeMods.normalize(initial.disabledMods)) }
    var confirmReinstall by remember { mutableStateOf(false) }

    fun current() = MTimeSettingsData(
        ramMb = (ram / step).roundToInt() * step,
        debug = debug,
        disabledMods = disabled
    )

    val saveClick = { if (reinstall) confirmReinstall = true else onSave(current(), false) }

    MTimeScreen {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Настройки", fontSize = 22.sp, modifier = Modifier.weight(1f))
                PixelButton("Отменить", onCancel, Modifier.width(150.dp).height(44.dp), primary = false)
                Spacer(Modifier.width(10.dp))
                PixelButton("Сохранить", saveClick, Modifier.width(150.dp).height(44.dp))
            }
            Spacer(Modifier.height(10.dp))

            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Левая колонка: память, папка, логи
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Section {
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                append("Оперативная память: ")
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = MTimeColors.Lime))
                                append("${current().ramMb} МБ")
                                pop()
                            },
                            fontSize = 16.sp
                        )
                        Slider(
                            value = ram,
                            onValueChange = { ram = it },
                            valueRange = minRam.toFloat()..maxRamMb.toFloat(),
                            steps = ((maxRamMb - minRam) / step - 1).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MTimeColors.Lime,
                                activeTrackColor = MTimeColors.Lime,
                                inactiveTrackColor = MTimeColors.Line,
                                activeTickColor = MTimeColors.Lime,
                                inactiveTickColor = MTimeColors.Line
                            )
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${minRam / 1024} ГБ", fontSize = 12.sp, color = MTimeColors.Muted)
                            Text("${maxRamMb / 1024} ГБ", fontSize = 12.sp, color = MTimeColors.Muted)
                        }
                    }

                    Section {
                        Text("Папка игры", fontSize = 17.sp)
                        Text(
                            "Здесь лежат файлы игры, моды, скриншоты, шейдеры и конфиги.",
                            fontSize = 12.sp, color = MTimeColors.Muted,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )
                        Text(
                            gamePath, fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().pixelPanel(MTimeColors.Field).padding(10.dp)
                        )
                    }

                    Section {
                        Text("Логи для поддержки", fontSize = 17.sp)
                        Text(
                            "Соберём логи, краш-репорты и настройки игры в один архив. " +
                                "Отправьте архив в поддержку вместе с описанием проблемы.",
                            fontSize = 12.sp, color = MTimeColors.Muted,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                        PixelButton("Собрать архив", onCollectLogs, Modifier.height(44.dp), primary = false)
                    }
                }

                // Правая колонка: переключатели и моды
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Section {
                        CheckRow(
                            "Режим отладки",
                            "Лаунчер покажет журнал запуска (синхронизация модов, ошибки) в отдельном окне",
                            debug
                        ) { debug = it }
                        Spacer(Modifier.height(8.dp))
                        CheckRow(
                            "Перекачать файлы игры",
                            "Удалит моды, конфиги, скриншоты, шейдеры и настройки игры, скачает заново при следующем запуске",
                            reinstall
                        ) { reinstall = it }
                    }

                    Section {
                        Text("Включаемые jar модификации", fontSize = 17.sp)
                        Text(
                            "Отключённые моды не скачиваются и убираются из папки mods при следующем запуске. " +
                                "Шейдеры (NeOculus) работают только вместе с Sodium (форк): они включаются и выключаются вместе.",
                            fontSize = 12.sp, color = MTimeColors.Muted,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                        MTimeMods.optional.forEach { mod ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(mod.title, fontSize = 16.sp)
                                    Text(
                                        mod.fileName, fontSize = 11.sp, color = MTimeColors.Muted,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                                Switch(
                                    checked = mod.fileName !in disabled,
                                    onCheckedChange = { disabled = MTimeMods.setEnabled(disabled, mod, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = MTimeColors.Lime,
                                        checkedThumbColor = MTimeColors.Field,
                                        uncheckedTrackColor = MTimeColors.Field,
                                        uncheckedThumbColor = MTimeColors.Muted,
                                        uncheckedBorderColor = MTimeColors.Line
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReinstall) {
        AlertDialog(
            onDismissRequest = { confirmReinstall = false },
            title = { Text("Перекачать файлы игры") },
            text = {
                Text("Удалить файлы игры и моды? Скриншоты, шейдеры и настройки игры будут очищены.")
            },
            confirmButton = {
                TextButton(onClick = { confirmReinstall = false; onSave(current(), true) }) { Text("Да") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReinstall = false }) { Text("Нет") }
            }
        )
    }
}
