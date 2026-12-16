package org.droidhubworld.videomaker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.ui.state.LocalSession

/**
 * Khate se login. Password sirf cloud tak jaata hai; cloud ki di hui chhupi chaabi device me (Keychain) rehti hai, yahan kabhi dikhti nahi.
 * Login ho chuka ho (`loggedIn`) to bas "login hai" aur Logout dikhta hai.
 */
@Composable
fun LoginForKey(engine: Engine, serverUrl: String, loggedIn: Boolean, allowLogout: Boolean = true, onChange: (Boolean) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val session = LocalSession.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    if (loggedIn) {
        Text(s.loggedIn, style = MaterialTheme.typography.titleSmall)
        if (allowLogout) OutlinedButton(onClick = { scope.launch { runCatching { engine.saveSettings(apiKey = "") }; onChange(false); session.loggedIn = false } }) { Text(s.logoutBtn) }
        return
    }

    Text(s.loginTitle, style = MaterialTheme.typography.titleSmall)
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.loginEmail) })
    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.loginPassword) },
        visualTransformation = PasswordVisualTransformation())
    Button(enabled = !busy && email.isNotBlank() && password.isNotEmpty(), onClick = {
        if (serverUrl.isBlank()) { msg = s.loginNeedServer; return@Button }
        busy = true; msg = null
        scope.launch {
            runCatching { engine.saveSettings(cloudUrl = serverUrl) }
            val r = runCatching { engine.loginForKey(email.trim(), password) }.getOrElse { it.message ?: s.errGeneric }
            busy = false
            when (r) {
                null -> { password = ""; onChange(true) }
                "badLogin" -> msg = s.loginBad
                "keyRevoked" -> msg = s.loginRevoked
                "tooMany" -> msg = s.loginTooMany
                else -> msg = r
            }
        }
    }) { Text(s.loginGet) }
    msg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    if (serverUrl.isNotBlank()) Text("${s.loginSignup} $serverUrl", style = MaterialTheme.typography.bodySmall)
    Text(s.loginForgot, style = MaterialTheme.typography.bodySmall)
}
