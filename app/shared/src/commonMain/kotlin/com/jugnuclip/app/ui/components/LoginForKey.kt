package com.jugnuclip.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.state.LocalSession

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

    if (isPhone) return AccountCard(loggedIn, allowLogout, onLogin = {
        scope.launch { if (serverUrl.isNotBlank()) runCatching { engine.saveSettings(cloudUrl = serverUrl) }; session.asking = { onChange(true) } }
    }) { scope.launch { runCatching { engine.saveSettings(apiKey = "") }; onChange(false); session.loggedIn = false } }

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

/** Phone: khate ki ek patti. Login ki poori screen (`LoginScreen`) isi se khulti hai, khane yahan nahi. */
@Composable
private fun AccountCard(loggedIn: Boolean, allowLogout: Boolean, onLogin: () -> Unit, onLogout: () -> Unit) {
    val s = LocalStrings.current; var sure by remember { mutableStateOf(false) }
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = Brand.Card) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("Your account", "आपका खाता", "Aapka khata"), style = MaterialTheme.typography.titleMedium)
                Text(if (loggedIn) s.loggedIn else tr("For voice, clip matching and cloud projects", "आवाज़, clip मिलाने और cloud projects के लिए", "Aawaz, clip milane aur cloud projects ke liye"), style = MaterialTheme.typography.bodyMedium, color = if (loggedIn) Brand.Good else Brand.Muted)
            }
            if (!loggedIn) Button(onLogin) { Text(s.loginGet) } else if (allowLogout) OutlinedButton({ sure = true }) { Text(s.logoutBtn) }
        }
    }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; onLogout() }) { Text(s.logoutBtn, color = Brand.Bad) } }, dismissButton = { TextButton({ sure = false }) { Text(s.cancel) } },
        title = { Text(tr("Log out?", "लॉगआउट करें?", "Logout karein?")) }, text = { Text(tr("Projects on this phone stay. Voice and cloud projects need you to log in again.", "इस phone के projects बने रहेंगे। आवाज़ और cloud projects के लिए फिर login करना होगा।", "Is phone ke projects bane rahenge. Aawaz aur cloud projects ke liye phir login karna hoga.")) })
}
