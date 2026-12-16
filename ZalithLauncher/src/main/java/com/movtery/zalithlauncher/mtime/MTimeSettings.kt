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

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Настройки лаунчера (аналог LauncherSettings из Windows-версии). Токен хранит MTimeSession. */
data class MTimeSettingsData(
    val ramMb: Int = 3072,
    val debug: Boolean = false,
    /** Имена .jar модов, отключённых игроком. */
    val disabledMods: Set<String> = emptySet()
)

object MTimeSettings {
    /** Поднимите версию при изменении условий: окно согласия покажется всем снова. */
    const val CONSENT_VERSION = 3
    const val MIN_RAM_MB = 1024
    const val RAM_STEP_MB = 256

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("mtime_settings", Context.MODE_PRIVATE)

    fun load(c: Context): MTimeSettingsData {
        val p = prefs(c)
        return MTimeSettingsData(
            ramMb = p.getInt("ram_mb", 3072),
            debug = p.getBoolean("debug", false),
            disabledMods = p.getStringSet("disabled_mods", emptySet())?.toSet() ?: emptySet()
        )
    }

    fun save(c: Context, s: MTimeSettingsData) {
        prefs(c).edit()
            .putInt("ram_mb", s.ramMb)
            .putBoolean("debug", s.debug)
            .putStringSet("disabled_mods", HashSet(s.disabledMods))
            .apply()
    }

    fun isConsentAccepted(c: Context) = prefs(c).getInt("consent_version", 0) >= CONSENT_VERSION

    fun acceptConsent(c: Context) {
        prefs(c).edit()
            .putInt("consent_version", CONSENT_VERSION)
            .putLong("consent_at", System.currentTimeMillis())
            .apply()
    }

    /** Максимум ОЗУ для ползунка: вся память минус 2 ГБ системе, но не больше 16 ГБ. */
    fun maxRamMb(c: Context): Int {
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalMb = (info.totalMem / (1024 * 1024)).toInt()
        val max = minOf(totalMb - 2048, 16384) / RAM_STEP_MB * RAM_STEP_MB
        return maxOf(2048, max)
    }
}

/** Данные аккаунта, которые MTimeSession кладёт в свои prefs при входе. */
object MTimeAccount {
    fun nick(c: Context): String? =
        c.applicationContext.getSharedPreferences("mtime_session", Context.MODE_PRIVATE)
            .getString("nick", null)?.takeIf { it.isNotEmpty() }
}

/** Мод, который игрок может отключить в настройках. */
data class OptionalMod(
    val title: String,
    val fileName: String,
    /** Имя файла мода, без которого этот мод не запустится (или null). */
    val requires: String? = null
)

object MTimeMods {
    private const val EMBEDDIUM = "embeddium-1.0.15+mc1.21.1.jar"

    val optional = listOf(
        OptionalMod("Jei", "jei-1.21.1-neoforge-19.64.0.455.jar"),
        OptionalMod("Journey Map", "journeymap-neoforge-1.21.1-6.0.9.jar"),
        OptionalMod("Sodium (форк)", EMBEDDIUM),
        // NeOculus (форк Iris) не запускается без Embeddium, поэтому они связаны
        OptionalMod("NeOculus (шейдеры)", "neoculus-mc1.21.1-1.8.7.jar", requires = EMBEDDIUM),
        OptionalMod("Айтем скроллер", "inventoryessentials-neoforge-1.21.1-21.1.20.jar")
    )

    /** Шейдеры без Embeddium = краш, поэтому если Embeddium выключен, выключаем и их. */
    fun normalize(disabled: Set<String>): Set<String> =
        disabled + optional.filter { it.requires != null && it.requires in disabled }.map { it.fileName }

    /** Включил шейдеры - включился Embeddium; выключил Embeddium - выключились шейдеры. */
    fun setEnabled(disabled: Set<String>, mod: OptionalMod, enabled: Boolean): Set<String> =
        if (enabled) {
            disabled - mod.fileName - listOfNotNull(mod.requires).toSet()
        } else {
            disabled + mod.fileName + optional.filter { it.requires == mod.fileName }.map { it.fileName }
        }
}

/** Сервер в списке. Новый сервер = ещё одна строка в MTimeServers.list. */
data class MTimeServer(
    val name: String,
    val mcVersion: String,
    val neoForgeVersion: String,
    val logoAsset: String,
    val backgroundAsset: String,
    val serverIp: String,
    val serverPort: Int
) {
    val details get() = "Minecraft $mcVersion, NeoForge $neoForgeVersion"
}

object MTimeServers {
    val list = listOf(
        MTimeServer(
            name = "StoneBlock", mcVersion = "1.21.1", neoForgeVersion = "21.1.265",
            logoAsset = "mtime/stoneblock.png", backgroundAsset = "mtime/stoneblock-bg.png",
            serverIp = "", serverPort = 25565
        )
    )
}

/** Журнал запуска для окна отладки (шаги синхронизации, ошибки). */
object MTimeDebugLog {
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines

    fun append(line: String) = _lines.update { (it + line).takeLast(2000) }
    fun clear() { _lines.value = emptyList() }
}
