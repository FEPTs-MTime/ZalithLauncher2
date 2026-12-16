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

/** Профиль сервера (аналог ServerProfile из Windows-лаунчера). Новый сервер = ещё одна запись. */
data class ServerProfile(
    val name: String, val mcVersion: String, val neoForgeVersion: String,
    val serverIp: String = "", val serverPort: Int = 25565
)

object MTimeConfig {
    const val AUTH_URL = "https://hm581677.webhm.cloud/api/auth.php"
    const val RAW_BASE = "https://raw.githubusercontent.com/FEPTs-MTime/MTime-serverfiles/main/"
    const val DEFAULT_RAM_MB = 3072 // на телефоне 6 ГБ из Windows-версии не подходят
    val servers = listOf(ServerProfile("StoneBlock", "1.21.1", "21.1.265"))
}
