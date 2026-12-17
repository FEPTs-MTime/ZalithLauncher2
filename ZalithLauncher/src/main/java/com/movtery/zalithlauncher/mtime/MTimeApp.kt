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
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Мост между окнами MTime и запуском игры в Zalith.
 * Окна, вход, синхронизация модов и конфигов уже работают сами; здесь только то,
 * что зависит от внутренностей Zalith (установка версии и старт игры).
 */
interface MTimeGameBridge {
    /** Папка игры выбранной сборки: в ней лежат mods/ и config/. */
    fun gameHome(context: Context): File

    /** Установить NeoForge и файлы игры, если их ещё нет (этапы NeoForge и Game). */
    suspend fun ensureInstalled(
        context: Context,
        server: MTimeServer,
        report: (stage: MTimeStage, fraction: Double, status: String?) -> Unit
    )

    /** Запустить игру (внутри: подготовка файлов, этап Game, затем старт). */
    suspend fun launch(
        context: Context,
        server: MTimeServer,
        settings: MTimeSettingsData,
        report: (stage: MTimeStage, fraction: Double, status: String?) -> Unit
    )

    /** Заглушка: интерфейс и синхронизация работают, запуск игры ещё не подключён. */
    object Stub : MTimeGameBridge {
        override fun gameHome(context: Context): File =
            File(context.getExternalFilesDir(null) ?: context.filesDir, "mtime")

        override suspend fun ensureInstalled(
            context: Context,
            server: MTimeServer,
            report: (MTimeStage, Double, String?) -> Unit
        ) {
            report(MTimeStage.NeoForge, 1.0, null)
            report(MTimeStage.Game, 1.0, null)
        }

        override suspend fun launch(
            context: Context,
            server: MTimeServer,
            settings: MTimeSettingsData,
            report: (MTimeStage, Double, String?) -> Unit
        ) {
            throw UnsupportedOperationException(
                "Запуск игры ещё не подключён к Zalith: реализуйте MTimeGameBridge (gameHome, ensureInstalled, launch)."
            )
        }
    }
}

class MTimeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // То, что обычно делает MainActivity Zalith перед запуском игры
        com.movtery.zalithlauncher.game.renderer.Renderers.init()
        com.movtery.zalithlauncher.notification.NotificationManager.initManager(this)
        com.movtery.zalithlauncher.game.account.AccountsManager.reloadAccounts()
        com.movtery.zalithlauncher.game.version.installed.VersionsManager.refresh("MTimeActivity")
        setContent { MTimeApp(onExit = { finish() }) }
    }
}

private enum class MTimeScreenId { Boot, Consent, Login, Main, Settings }

/** Что удаляет «Перекачать файлы игры». versions/libraries/assets не трогаем: они могут быть общими с другими сборками. */
private val WipeDirs = listOf(
    "mods", "config", "defaultconfigs", "kubejs",
    "screenshots", "shaderpacks", "resourcepacks", "logs", "crash-reports"
)

@Composable
fun MTimeApp(bridge: MTimeGameBridge = MTimeZalithBridge, onExit: () -> Unit) {
    MTimeTheme {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        var screen by rememberSaveable {
            mutableStateOf(if (MTimeSettings.isConsentAccepted(context)) MTimeScreenId.Boot else MTimeScreenId.Consent)
        }
        var nick by rememberSaveable { mutableStateOf("") }
        var loginError by rememberSaveable { mutableStateOf<String?>(null) }
        var selected by rememberSaveable { mutableIntStateOf(0) }

        var settings by remember { mutableStateOf(MTimeSettings.load(context)) }
        var busy by remember { mutableStateOf(false) }
        var errorText by remember { mutableStateOf<String?>(null) }
        var showDebug by remember { mutableStateOf(false) }
        val progress = remember { MTimeProgress() }

        // Авто-вход по сохранённому токену
        LaunchedEffect(screen) {
            if (screen != MTimeScreenId.Boot) return@LaunchedEffect
            if (!MTimeSession.isLoggedIn(context)) {
                screen = MTimeScreenId.Login
                return@LaunchedEffect
            }
            val err = MTimeSession.verify(context)
            val savedNick = MTimeAccount.nick(context)
            if (err == null && savedNick != null) {
                nick = savedNick
                screen = MTimeScreenId.Main
            } else {
                MTimeSession.logout(context)
                loginError = "Сессия истекла, войдите заново"
                screen = MTimeScreenId.Login
            }
        }

        fun play() {
            val server = MTimeServers.list.getOrNull(selected) ?: return
            scope.launch {
                busy = true
                progress.reset()
                val s = MTimeSettings.load(context)
                settings = s
                MTimeDebugLog.clear()
                if (s.debug) showDebug = true
                fun log(line: String) = MTimeDebugLog.append(line)

                try {
                    // 0. Проверка сессии
                    MTimeSession.verify(context)?.let { error(it) }

                    // 1. Minecraft + NeoForge (если ещё не установлены)
                    progress.report(MTimeStage.NeoForge, 0.0, "Установка NeoForge...")
                    bridge.ensureInstalled(context, server) { stage, fraction, status ->
                        progress.report(stage, fraction, status)
                        status?.let { log(it) }
                    }

                    // 2. Моды
                    val home = bridge.gameHome(context)
                    withContext(Dispatchers.IO) { home.mkdirs() }
                    progress.report(MTimeStage.Mods, 0.0, "Проверка модов...")
                    withContext(Dispatchers.IO) {
                        ModSyncService.sync(File(home, "mods"), s.disabledMods) { d, t, m ->
                            progress.report(MTimeStage.Mods, if (t > 0) d.toDouble() / t else 0.0, m)
                            log("[$d/$t] $m")
                        }
                    }
                    progress.report(MTimeStage.Mods, 1.0)

                    // 3. Конфиги раннего окна
                    progress.report(MTimeStage.Config, 0.0, "Проверка конфигов...")
                    withContext(Dispatchers.IO) { ConfigSyncService.ensure(home) }
                    progress.report(MTimeStage.Config, 1.0)

                    // 4. Файлы игры и запуск
                    progress.report(MTimeStage.Launch, 0.0, "Запуск игры...")
                    bridge.launch(context, server, s) { stage, fraction, status ->
                        progress.report(stage, fraction, status)
                        status?.let { log(it) }
                    }
                    progress.report(MTimeStage.Launch, 1.0, "Игра запущена")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    progress.clear("Ошибка запуска")
                    log(e.stackTraceToString())
                    errorText = e.message ?: e.toString()
                } finally {
                    busy = false
                }
            }
        }

        when (screen) {
            MTimeScreenId.Consent -> MTimeConsentScreen(
                onAccept = {
                    MTimeSettings.acceptConsent(context)
                    screen = MTimeScreenId.Boot
                },
                onDecline = onExit
            )

            MTimeScreenId.Boot -> MTimeLoginScreen(
                initialNick = MTimeAccount.nick(context) ?: "",
                busyMessage = "Проверка сессии...",
                onLoggedIn = {}
            )

            MTimeScreenId.Login -> MTimeLoginScreen(
                initialNick = MTimeAccount.nick(context) ?: "",
                errorMessage = loginError,
                onLoggedIn = {
                    nick = it
                    loginError = null
                    screen = MTimeScreenId.Main
                }
            )

            MTimeScreenId.Main -> MTimeMainScreen(
                nick = nick,
                servers = MTimeServers.list,
                selected = selected,
                onSelect = { selected = it },
                progress = progress,
                busy = busy,
                onPlay = ::play,
                onSettings = { screen = MTimeScreenId.Settings },
                onLogout = {
                    MTimeSession.logout(context)
                    loginError = null
                    screen = MTimeScreenId.Login
                }
            )

            MTimeScreenId.Settings -> {
                BackHandler { screen = MTimeScreenId.Main }
                MTimeSettingsScreen(
                    initial = remember { MTimeSettings.load(context) },
                    maxRamMb = remember { MTimeSettings.maxRamMb(context) },
                    gamePath = remember { bridge.gameHome(context).absolutePath },
                    onCollectLogs = {
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { collectLogsZip(bridge.gameHome(context)) } }
                                .onSuccess {
                                    Toast.makeText(context, "Архив: ${it.absolutePath}", Toast.LENGTH_LONG).show()
                                }
                                .onFailure {
                                    errorText = "Не удалось собрать архив: ${it.message}"
                                }
                        }
                    },
                    onCancel = { screen = MTimeScreenId.Main },
                    onSave = { updated, reinstall ->
                        scope.launch {
                            if (reinstall) {
                                val failure = runCatching {
                                    withContext(Dispatchers.IO) { wipeGameFiles(bridge.gameHome(context)) }
                                }.exceptionOrNull()
                                if (failure != null) {
                                    errorText = "Не удалось удалить файлы (закройте игру и попробуйте снова): ${failure.message}"
                                    return@launch
                                }
                            }
                            MTimeSettings.save(context, updated)
                            settings = updated
                            screen = MTimeScreenId.Main
                        }
                    }
                )
            }
        }

        if (showDebug) MTimeDebugDialog(onDismiss = { showDebug = false })

        errorText?.let { text ->
            AlertDialog(
                onDismissRequest = { errorText = null },
                title = { Text("Ошибка") },
                text = { Text(text) },
                confirmButton = { TextButton(onClick = { errorText = null }) { Text("OK") } }
            )
        }
    }
}

private fun wipeGameFiles(home: File) {
    WipeDirs.forEach { name ->
        val dir = File(home, name)
        if (dir.exists() && !dir.deleteRecursively()) error("не удалось удалить $name")
    }
    File(home, "options.txt").delete()
}

private fun collectLogsZip(home: File): File {
    home.mkdirs()
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val zip = File(home, "minetime-logs-$stamp.zip")
    ZipOutputStream(zip.outputStream().buffered()).use { out ->
        for (dirName in listOf("logs", "crash-reports")) {
            val dir = File(home, dirName)
            if (!dir.isDirectory) continue
            dir.walkTopDown().filter { it.isFile }.forEach { addToZip(out, it, it.relativeTo(home).path) }
        }
        File(home, "options.txt").takeIf { it.isFile }?.let { addToZip(out, it, "options.txt") }

        out.putNextEntry(ZipEntry("mtime-launcher-log.txt"))
        out.write(MTimeDebugLog.lines.value.joinToString("\n").toByteArray())
        out.closeEntry()
    }
    return zip
}

private fun addToZip(out: ZipOutputStream, file: File, entryName: String) {
    out.putNextEntry(ZipEntry(entryName.replace('\\', '/')))
    file.inputStream().use { it.copyTo(out) }
    out.closeEntry()
}
