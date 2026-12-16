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
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest

@Serializable
data class AuthResponse(
    val ok: Boolean = false, val error: String? = null,
    val token: String? = null, val nick: String? = null, val uuid: String? = null
)

/** HWID на Android: хэши ANDROID_ID и данных устройства (WMI из Windows-версии тут нет). */
object HwidService {
    fun get(context: Context): List<String> {
        val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        return listOf("ai:$id", "hw:${android.os.Build.BOARD}|${android.os.Build.HARDWARE}|${android.os.Build.MODEL}")
            .map { sha(it) }
    }
    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
        .joinToString("") { "%02x".format(it) }
}

object AuthService {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun login(context: Context, nick: String, pass: String) = call(context, "launcher_login") {
        put("id", nick); put("pass", pass)
    }

    suspend fun verify(context: Context, token: String) = call(context, "launcher_verify") {
        put("token", token)
    }

    private suspend fun call(
        context: Context, action: String,
        fill: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit
    ): AuthResponse = withContext(Dispatchers.IO) {
        val hwids = HwidService.get(context)
        val body = buildJsonObject {
            fill()
            putJsonArray("hwids") { hwids.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
        }.toString().toRequestBody("application/json".toMediaType())
        runCatching {
            Net.http.newCall(Request.Builder().url("${MTimeConfig.AUTH_URL}?action=$action").post(body).build())
                .execute().use { json.decodeFromString<AuthResponse>(it.body!!.string()) }
        }.getOrElse { AuthResponse(false, "Ошибка сети: ${it.message}") }
    }
}
