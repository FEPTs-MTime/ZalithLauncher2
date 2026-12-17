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

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Color

/** Этапы общей полоски прогресса (доли как в Windows-версии, в сумме 100). */
enum class MTimeStage(val weight: Double) {
    Mods(15.0), Config(2.0), NeoForge(25.0), Game(55.0), Launch(3.0)
}

/** Состояние прогресса: внутри этапа и в целом значение только растёт. */
class MTimeProgress {
    var value by mutableFloatStateOf(0f)      // 0..100
        private set
    var status by mutableStateOf("Готов к запуску")
    var percent by mutableStateOf("")

    private val done = DoubleArray(MTimeStage.values().size)

    fun reset() {
        done.fill(0.0)
        value = 0f
        percent = "0%"
    }

    fun clear(status: String) {
        value = 0f
        percent = ""
        this.status = status
    }

    fun report(stage: MTimeStage, fraction: Double, status: String? = null) {
        val i = stage.ordinal
        done[i] = maxOf(done[i], fraction.coerceIn(0.0, 1.0))
        var total = 0.0
        MTimeStage.values().forEachIndexed { k, s -> total += s.weight * done[k] }
        value = maxOf(value, total.toFloat())
        percent = "${value.toInt()}%"
        if (status != null) this.status = status
    }
}

@Composable
private fun ServerCard(s: MTimeServer, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val logo = rememberAssetImage(s.logoAsset)
    Row(
        Modifier
            .fillMaxWidth()
            .pixelPanel(
                fill = if (selected) MTimeColors.ChipChecked else MTimeColors.Surface,
                stroke = if (selected) MTimeColors.Lime else MTimeColors.Line
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        logo?.let {
            Image(it, null, Modifier.size(38.dp), filterQuality = FilterQuality.None)
            Spacer(Modifier.width(10.dp))
        }
        Column {
            Text(s.name, fontSize = 15.sp, maxLines = 1)
            Text("Minecraft ${s.mcVersion}", fontSize = 11.sp, color = MTimeColors.Muted, maxLines = 1)
        }
    }
}

@Composable
fun MTimeMainScreen(
    nick: String,
    servers: List<MTimeServer>,
    selected: Int,
    onSelect: (Int) -> Unit,
    progress: MTimeProgress,
    busy: Boolean,
    onPlay: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val server = servers.getOrNull(selected)

    MTimeScreen {
        Row(
            Modifier.fillMaxSize().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Левая панель: логотип, серверы, игрок
            Column(Modifier.width(250.dp).fillMaxHeight()) {
                MTimeLogo(fontSize = 26.sp)
                Spacer(Modifier.height(12.dp))
                Text("СЕРВЕРЫ", fontSize = 11.sp, color = MTimeColors.Muted)
                Spacer(Modifier.height(6.dp))
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    servers.forEachIndexed { i, s ->
                        ServerCard(s, selected = i == selected, enabled = !busy) { onSelect(i) }
                    }
                    Text(
                        "Новые серверы скоро появятся", fontSize = 11.sp, color = MTimeColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().pixelPanel().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(34.dp).pixelPanel(MTimeColors.Lime, MTimeColors.LimePressed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(nick.take(1).uppercase(), color = MTimeColors.Field, fontSize = 16.sp)
                    }
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(nick, fontSize = 14.sp, maxLines = 1)
                        Text("ИГРОК", fontSize = 10.sp, color = MTimeColors.Blue)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelButton("Настройки", onSettings, Modifier.weight(1f).height(40.dp), primary = false, enabled = !busy, compact = true)
                    PixelButton("Выйти", onLogout, Modifier.weight(1f).height(40.dp), primary = false, enabled = !busy, compact = true)
                }
            }

            // Правая часть: карточка сервера, прогресс, «Играть»
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().pixelPanel(MTimeColors.Field),
                    contentAlignment = Alignment.Center
                ) {
                    if (server != null) {
                        val bg = rememberAssetImage(server.backgroundAsset)
                        val logo = rememberAssetImage(server.logoAsset)
                        bg?.let {
                            Image(
                                it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                alpha = 0.45f, filterQuality = FilterQuality.None
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            logo?.let {
                                Image(it, null, Modifier.size(84.dp), filterQuality = FilterQuality.None)
                            }
                            Text(server.name, fontSize = 26.sp, modifier = Modifier.padding(top = 6.dp))
                            Text(
                                server.details, fontSize = 12.sp, color = MTimeColors.Muted,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    } else {
                        Text("Новые серверы скоро появятся", fontSize = 14.sp, color = MTimeColors.Muted)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        progress.status, fontSize = 12.sp, color = MTimeColors.Muted,
                        maxLines = 1, modifier = Modifier.weight(1f)
                    )
                    Text(progress.percent, fontSize = 12.sp, color = MTimeColors.Lime)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress.value / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = MTimeColors.Lime,
                    trackColor = MTimeColors.Field
                )
                Spacer(Modifier.height(10.dp))
                PixelButton(
                    text = "Играть",
                    onClick = onPlay,
                    enabled = !busy && server != null,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                )
            }
        }
    }
}

/** Окно отладки: журнал запуска. */
@Composable
fun MTimeDebugDialog(onDismiss: () -> Unit) {
    val lines by MTimeDebugLog.lines.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.scrollToItem(lines.lastIndex)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth(0.96f)
                .fillMaxSize(0.8f)
                .pixelPanel(MTimeColors.Field)
                .padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("MineTime: отладка", fontSize = 16.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) {
                items(lines) { line ->
                    Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFC8CCD4))
                }
            }
        }
    }
}
