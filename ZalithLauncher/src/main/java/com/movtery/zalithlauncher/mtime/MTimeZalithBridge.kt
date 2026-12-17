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
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountType
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.neoforge.NeoForgeVersions
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.launch.GameLaunchFlow
import com.movtery.zalithlauncher.game.path.getGameHome
import com.movtery.zalithlauncher.game.path.getVersionsHome
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Подключает окна MTime к запуску игры в Zalith, как в ПК-лаунчере:
 * 1) ставит Minecraft + NeoForge в отдельную версию Zalith,
 * 2) кладёт токен MTime в игровой аккаунт (на ПК: session.AccessToken = token),
 * 3) запускает игру штатным GameLaunchFlow.
 */
object MTimeZalithBridge : MTimeGameBridge {

    /**
     * Имя версии в Zalith. В нём НЕ должно быть слова «neoforge»:
     * иначе сработает старый MTimeLaunchHook и синхронизирует моды второй раз, не в ту папку.
     */
    private fun versionName(server: MTimeServer) = "MTime-${server.name}"

    private fun loadInstalled(server: MTimeServer): Version? =
        VersionsManager.loadVersion(getGameHome(), versionName(server))?.takeIf { it.isValid() }

    override fun gameHome(context: Context): File {
        val server = MTimeServers.list.first()
        // у установленной версии игровая папка (mods, config...) бывает изолированной, спрашиваем у самой версии
        return loadInstalled(server)?.getGameDir()
            ?: File(getVersionsHome(), versionName(server))
    }

    override suspend fun ensureInstalled(
        context: Context,
        server: MTimeServer,
        report: (MTimeStage, Double, String?) -> Unit
    ) {
        val installed = withContext(Dispatchers.IO) { loadInstalled(server) }
        if (installed != null) {
            report(MTimeStage.NeoForge, 1.0, "NeoForge ${server.neoForgeVersion} установлен")
            return
        }

        report(MTimeStage.NeoForge, 0.02, "Поиск NeoForge ${server.neoForgeVersion}...")
        val neoForge = NeoForgeVersions.fetchNeoForgeList(gameVersion = server.mcVersion)
            ?.find { it.versionName == server.neoForgeVersion }
            ?: error("Не удалось найти NeoForge ${server.neoForgeVersion} для Minecraft ${server.mcVersion}. Проверьте интернет.")

        val info = GameDownloadInfo(
            gameVersion = server.mcVersion,
            customVersionName = versionName(server),
            neoforge = neoForge
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            suspendCancellableCoroutine<Unit> { cont ->
                val installer = GameInstaller(context, info, scope)
                val watcher = scope.launch {
                    installer.tasksFlow.collect { tasks ->
                        val step = tasks.size
                        report(
                            MTimeStage.NeoForge,
                            (0.05 + step * 0.08).coerceAtMost(0.95),
                            "Установка NeoForge: шаг $step"
                        )
                    }
                }
                installer.installGame(
                    onInstalled = {
                        watcher.cancel()
                        if (cont.isActive) cont.resume(Unit)
                    },
                    onError = { th ->
                        watcher.cancel()
                        if (cont.isActive) cont.resumeWithException(th)
                    },
                    onGameAlreadyInstalled = {
                        watcher.cancel()
                        if (cont.isActive) cont.resume(Unit)
                    }
                )
            }
        } finally {
            scope.cancel()
        }

        report(MTimeStage.NeoForge, 1.0, "NeoForge установлен")
        VersionsManager.refresh("MTime install", trySetVersion = versionName(server))
    }

    override suspend fun launch(
        context: Context,
        server: MTimeServer,
        settings: MTimeSettingsData,
        report: (MTimeStage, Double, String?) -> Unit
    ) {
        val version = withContext(Dispatchers.IO) { loadInstalled(server) }
            ?: error("Версия ${versionName(server)} не найдена: установка NeoForge не завершилась.")

        // Память и (если задан) адрес сервера для автоподключения
        withContext(Dispatchers.IO) {
            version.getVersionConfig().apply {
                ramAllocation = settings.ramMb
                serverIp = if (server.serverIp.isBlank()) "" else "${server.serverIp}:${server.serverPort}"
                save()
            }
        }

        // Токен MTime уходит в игру как AccessToken: по нему сервер проверяет игрока (как на ПК)
        val token = MTimeSession.token(context) ?: error("Войдите в аккаунт MTime")
        val nick = MTimeAccount.nick(context) ?: error("Не найден ник игрока, войдите заново")
        val account = AccountsManager.accountsFlow.value
            .firstOrNull { it.isLocalAccount() && it.username == nick }
            ?: Account(username = nick, accountType = AccountType.LOCAL.tag)
        account.accessToken = token
        AccountsManager.suspendSaveAccount(account) // сохраняет и делает аккаунт текущим

        val result = CompletableDeferred<Unit>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val flow = GameLaunchFlow(scope)
        val watcher = scope.launch {
            flow.tasksFlow.collect { tasks ->
                val step = tasks.size
                report(MTimeStage.Game, (step * 0.25).coerceAtMost(0.95), "Подготовка игры: шаг $step")
            }
        }
        try {
            flow.launch(
                context = context,
                version = version,
                exitActivity = {},
                onComplete = { result.complete(Unit) },
                onError = {
                    MTimeDebugLog.append("Ошибка запуска: $it")
                    result.completeExceptionally(
                        RuntimeException("Не удалось запустить игру. Подробности в журнале (включите режим отладки).")
                    )
                },
                onReloginRequired = {
                    result.completeExceptionally(RuntimeException("Нужно войти в аккаунт заново"))
                },
                onRefreshFailed = { _, th -> result.completeExceptionally(th) },
                isRunning = { result.completeExceptionally(RuntimeException("Игра уже запускается")) }
            )
            result.await()
        } finally {
            watcher.cancel()
            scope.cancel()
        }
        report(MTimeStage.Game, 1.0, null)
    }
}
