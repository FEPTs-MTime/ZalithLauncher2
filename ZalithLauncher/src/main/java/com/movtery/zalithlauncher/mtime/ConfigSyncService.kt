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

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Порт ConfigSyncService: качает только разрешённые файлы и правит fml.toml / options.txt. */
object ConfigSyncService {
    private const val BASE = MTimeConfig.RAW_BASE + "config/"
    private const val EARLY_PROVIDER = "SimpleCustomEarlyLoading"
    private const val FML = "fml.toml"
    private val allowed = setOf(FML, "simple-custom-early-loading.json").map { it.lowercase() }.toSet()

    suspend fun ensure(gameDir: File) = withContext(Dispatchers.IO) {
        val cfg = File(gameDir, "config").also { it.mkdirs() }
        syncList(cfg)
        ensureProvider(File(cfg, FML))
        ensureDarkBackground(File(gameDir, "options.txt"))
    }

    private fun syncList(cfg: File) {
        val text = runCatching { Net.text("${BASE}configlist.txt?t=${System.nanoTime()}") }
            .getOrNull() ?: return // нет сети/списка - запуск не блокируем
        for ((rel, sha) in ListFile.parse(text)) {
            val name = File(rel).name
            if (name.lowercase() !in allowed) continue
            val local = File(cfg, name)
            if (name.equals(FML, true)) { if (local.exists()) continue }
            else if (local.exists() && (sha == null || Net.sha256(local) == sha)) continue
            Net.download(BASE + rel.split('/').joinToString("/") { Uri.encode(it) }, local)
        }
    }

    private fun ensureProvider(f: File) {
        val line = "earlyWindowProvider = \"$EARLY_PROVIDER\""
        if (!f.exists()) { f.writeText(line + "\n"); return }
        val rx = Regex("^\\s*earlyWindowProvider\\s*=\\s*\"([^\"]*)\"", RegexOption.MULTILINE)
        val text = f.readText()
        val m = rx.find(text)
        if (m != null && m.groupValues[1] == EARLY_PROVIDER) return
        f.writeText(if (m != null) rx.replaceFirst(text, line) else text.trimEnd() + "\n" + line + "\n")
    }

    private fun ensureDarkBackground(f: File) {
        val line = "darkMojangStudiosBackground:true"
        if (!f.exists()) { f.writeText(line + "\n"); return }
        val rx = Regex("^darkMojangStudiosBackground:.*$", RegexOption.MULTILINE)
        val text = f.readText()
        f.writeText(if (rx.containsMatchIn(text)) rx.replaceFirst(text, line) else text.trimEnd() + "\n" + line + "\n")
    }
}
