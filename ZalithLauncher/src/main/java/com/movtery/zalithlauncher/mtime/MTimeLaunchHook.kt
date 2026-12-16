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

import android.content.Context
import com.movtery.zalithlauncher.game.version.installed.Version
import java.io.File

/** Выполняется перед стартом игры: проверка токена, синхронизация модов и конфигов. */
object MTimeLaunchHook {
    /** Синхронизируем только NeoForge-версии, чтобы не трогать обычные сборки игрока. */
    fun applies(version: Version) = version.getVersionName().contains("neoforge", ignoreCase = true)

    suspend fun beforeLaunch(
        context: Context, version: Version,
        disabledMods: Set<String> = emptySet(),
        onProgress: (String) -> Unit = {}
    ) {
        if (!applies(version)) return
        MTimeSession.verify(context)?.let { error(it) }
        val home = File(version.getGameHome())
        ModSyncService.sync(File(home, "mods"), disabledMods) { d, t, m -> onProgress("[$d/$t] $m") }
        ConfigSyncService.ensure(home)
    }
}
