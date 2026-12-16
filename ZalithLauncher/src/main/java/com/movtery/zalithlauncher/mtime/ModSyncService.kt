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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

/** Синхронизация модов по modlist.txt (порт ModSyncService из Windows-лаунчера). */
object ModSyncService {
    suspend fun sync(
        modsDir: File,
        disabled: Set<String> = emptySet(),
        onProgress: (done: Int, total: Int, msg: String) -> Unit = { _, _, _ -> }
    ) = withContext(Dispatchers.IO) {
        modsDir.mkdirs()
        val off = disabled.map { it.lowercase() }.toSet()
        val text = Net.text("${MTimeConfig.RAW_BASE}mods/modlist.txt?t=${System.nanoTime()}")
        val remote = ListFile.parse(text)
            .map { File(it.first).name to it.second }
            .filter { it.first.endsWith(".jar", true) && it.first.lowercase() !in off }
        check(remote.isNotEmpty()) { "modlist.txt пуст, синхронизация отменена" }

        val names = remote.map { it.first.lowercase() }.toSet()
        modsDir.listFiles { f -> f.extension.equals("jar", true) }
            ?.filter { it.name.lowercase() !in names }?.forEach { it.delete() }

        var done = 0
        for ((name, sha) in remote) {
            coroutineContext.ensureActive()
            val local = File(modsDir, name)
            if (local.exists() && (sha == null || Net.sha256(local) == sha)) {
                onProgress(++done, remote.size, "OK: $name"); continue
            }
            onProgress(done, remote.size, "Скачивание: $name")
            Net.download(MTimeConfig.RAW_BASE + "mods/" + Uri.encode(name), local)
            onProgress(++done, remote.size, "Готово: $name")
        }
    }
}
