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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val NickRegex = Regex("^[A-Za-z0-9_]{3,16}$")

/**
 * Окно входа.
 * @param busyMessage если не null, форма заблокирована и показывается это сообщение (например «Проверка сессии...»)
 * @param errorMessage сообщение об ошибке сверху (например «Сессия истекла, войдите заново»)
 */
@Composable
fun MTimeLoginScreen(
    initialNick: String,
    busyMessage: String? = null,
    errorMessage: String? = null,
    onLoggedIn: (nick: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nick by rememberSaveable { mutableStateOf(initialNick) }
    var pass by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var loginBusy by remember { mutableStateOf(false) }
    val busy = loginBusy || busyMessage != null

    val shift by rememberInfiniteTransition(label = "icon").animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "iconShift"
    )
    val icon = rememberAssetImage("mtime/icon.png")

    fun submit() {
        val n = nick.trim()
        if (!NickRegex.matches(n)) {
            localError = "Ник: 3–16 символов, латиница, цифры и _"
            return
        }
        if (pass.isEmpty()) {
            localError = "Введите пароль"
            return
        }
        localError = null
        loginBusy = true
        scope.launch {
            val err = MTimeSession.login(context, n, pass)
            loginBusy = false
            if (err == null) onLoggedIn(MTimeAccount.nick(context) ?: n) else localError = err
        }
    }

    val message = localError ?: (if (loginBusy) "Авторизация..." else null) ?: busyMessage ?: errorMessage

    MTimeScreen {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                icon?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(110.dp).offset(y = shift.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                }
                MTimeLogo(fontSize = 40.sp)
                Text("Вход в аккаунт", fontSize = 13.sp, color = MTimeColors.Muted, modifier = Modifier.padding(top = 6.dp))
            }

            Column(
                Modifier
                    .weight(1f)
                    .widthIn(max = 420.dp)
                    .pixelPanel()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                PixelField(
                    value = nick, onValueChange = { nick = it }, label = "Ник",
                    modifier = Modifier.fillMaxWidth(), enabled = !busy, maxLength = 16
                )
                Spacer(Modifier.height(10.dp))
                PixelField(
                    value = pass, onValueChange = { pass = it }, label = "Пароль",
                    modifier = Modifier.fillMaxWidth(), enabled = !busy, password = true
                )
                Text(
                    message ?: "",
                    fontSize = 12.sp,
                    color = if (message != null && !busy) MTimeColors.Danger else MTimeColors.Muted,
                    modifier = Modifier.fillMaxWidth().height(34.dp).padding(start = 2.dp, top = 8.dp)
                )
                PixelButton(
                    text = "Войти",
                    onClick = ::submit,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                )
            }
        }
    }
}
