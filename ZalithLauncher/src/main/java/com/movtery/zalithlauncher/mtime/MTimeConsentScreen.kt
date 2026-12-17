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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Условия античита. Пункты про сбор данных об оборудовании (HWID) убраны:
 * в Android-версии HWID не собирается. Если вернёте HWID, верните и эти пункты.
 */
private const val TERMS =
    "1. Как работает античит\n" +
    "Античит работает в фоновом режиме, пока запущена игра. Он нужен, чтобы выявлять нарушения правил проекта и поддерживать честную игру.\n\n" +

    "2. Какие данные он может собирать\n" +
    "• данные об игре: скриншоты только окна игры (не экрана), список загруженных модов, игровая активность;\n" +
    "• список запущенных фоновых процессов: только название и PID.\n\n" +

    "3. Чего он не собирает\n" +
    "Античит не собирает личную и конфиденциальную информацию и работает только в рамках честной игры на проекте.\n\n" +

    "4. Передача данных\n" +
    "Данные отправляются только по запросу администрации проекта (обычная модерация к этому не относится). " +
    "Для связи с античитом в игру может быть загружен служебный файл .jar (как мод), например, для обнаружения обхода блокировки. " +
    "Сведения об игре могут использоваться для сбора статистики, например, чтобы определить минимальные требования к ПК для игры на проекте.\n\n" +

    "5. Нарушения и обжалование\n" +
    "При явной подмене файлов, попытке загрузить сторонние файлы и подобных действиях античит может отправить данные на рассмотрение администрации. " +
    "При обходе блокировки античит выносит решение сразу, автоматически. " +
    "Любое решение можно оспорить, обратившись к администрации.\n\n" +

    "6. Срок хранения\n" +
    "Данные хранятся 3 месяца. Срок продлевается при каждом запуске лаунчера. " +
    "Для игроков, получивших блокировку на проекте, данные хранятся бессрочно, чтобы блокировку нельзя было обойти.\n\n" +

    "7. Удаление данных\n" +
    "В любой момент вы можете обратиться к администрации с просьбой удалить ваши данные, если вы не получали блокировку на проекте. " +
    "Связаться с администрацией: [контакт будет добавлен позже]."

@Composable
fun MTimeConsentScreen(onAccept: () -> Unit, onDecline: () -> Unit) {
    var agree by rememberSaveable { mutableStateOf(false) }

    MTimeScreen {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MTimeLogo(fontSize = 28.sp, left = "Анти", right = "чит")
                Spacer(Modifier.width(18.dp))
                Text(
                    "Программа следит за честной игрой на сервере. " +
                        "Условия ниже действуют, пока вы играете через лаунчер.",
                    fontSize = 12.sp,
                    color = MTimeColors.Muted,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pixelPanel(MTimeColors.Field)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(TERMS, fontSize = 13.sp, lineHeight = 21.sp, color = MTimeColors.Text)
            }
            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = agree,
                    onCheckedChange = { agree = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MTimeColors.Lime,
                        checkmarkColor = MTimeColors.Field,
                        uncheckedColor = MTimeColors.Line
                    )
                )
                Text("Я прочитал(а) условия и согласен(на)", fontSize = 14.sp, modifier = Modifier.weight(1f))
                PixelButton("Отказаться", onDecline, Modifier.width(160.dp).height(46.dp), primary = false)
                Spacer(Modifier.width(12.dp))
                PixelButton("Принять", onAccept, Modifier.width(160.dp).height(46.dp), enabled = agree)
            }
        }
    }
}
