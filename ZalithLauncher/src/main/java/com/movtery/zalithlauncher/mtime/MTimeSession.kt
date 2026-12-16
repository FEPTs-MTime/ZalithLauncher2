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
import com.movtery.zalithlauncher.game.account.accountUUID
import com.movtery.zalithlauncher.game.account.localLogin

/** Хранит токен MTime и выполняет вход: после успеха создаётся локальный аккаунт с ником и uuid с сервера. */
object MTimeSession {
    private const val PREFS = "mtime_session"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun token(c: Context): String? = prefs(c).getString("token", null)
    fun isLoggedIn(c: Context) = !token(c).isNullOrEmpty()
    fun logout(c: Context) = prefs(c).edit().clear().apply()

    /** @return null при успехе, иначе текст ошибки */
    suspend fun login(c: Context, nick: String, pass: String): String? {
        val r = AuthService.login(c, nick.trim(), pass)
        if (!r.ok || r.token.isNullOrEmpty()) return r.error ?: "Не удалось войти"
        val name = r.nick ?: nick.trim()
        prefs(c).edit().putString("token", r.token).putString("nick", name).apply()
        val uuid = r.uuid?.let { runCatching { accountUUID(it).toString() }.getOrNull() }
        localLogin(name, uuid)
        return null
    }

    /** Проверка токена перед запуском. null = всё хорошо, иначе причина отказа. */
    suspend fun verify(c: Context): String? {
        val t = token(c) ?: return "Войдите в аккаунт MTime"
        val r = AuthService.verify(c, t)
        return if (r.ok) null else (r.error ?: "Сессия недействительна, войдите заново")
    }
}
