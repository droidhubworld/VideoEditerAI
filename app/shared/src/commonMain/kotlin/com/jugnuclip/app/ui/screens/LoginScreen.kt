package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.i18n.Lang
import com.jugnuclip.app.i18n.LocalLanguage
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr

/**
 * Login ki poori screen: login ke bina bhi editing chalti hai, isliye ye sirf tab khulti hai jab koi kaam khata maange. `onClose` = baad me.
 * Password sirf cloud tak jaata hai; chaabi device me chhupi rehti hai.
 */
@Composable
fun LoginScreen(engine: Engine, onClose: () -> Unit, onLoggedIn: () -> Unit) {
    val s = LocalStrings.current
    val language = LocalLanguage.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var fixed by remember { mutableStateOf(true) } // cloud ka pata ऐप me bandha ho to field dikhta hi nahi
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var fault by remember { mutableStateOf(LoginFault()) }   // phone: galti apne khane ke neeche
    LaunchedEffect(Unit) { runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; fixed = it.cloudUrlFixed } }

    val canSubmit = !busy && email.isNotBlank() && password.isNotEmpty()
    fun submit() {
        if (busy) return
        if (isPhone) {
            fault = LoginFault(when { email.isBlank() -> tr("Enter your email", "अपना ईमेल लिखें", "Apna email likhein"); !emailLooksRight(email.trim()) -> tr("This email does not look right. Example: name@gmail.com", "यह ईमेल सही नहीं लगता। जैसे: name@gmail.com", "Ye email sahi nahi lagta. Jaise: name@gmail.com"); else -> null },
                if (password.isEmpty()) tr("Enter your password", "अपना पासवर्ड लिखें", "Apna password likhein") else null, if (url.isBlank()) s.loginNeedServer else null)
            if (fault != LoginFault()) return
        }
        if (!canSubmit) return
        if (url.isBlank()) { msg = s.loginNeedServer; return }
        busy = true; msg = null
        scope.launch {
            if (!fixed) runCatching { engine.saveSettings(cloudUrl = url.trim()) }
            val r = runCatching { engine.loginForKey(email.trim(), password) }.getOrElse { it.message ?: s.errGeneric }
            busy = false
            when (r) {
                null -> { password = ""; onLoggedIn() }
                "badLogin" -> msg = s.loginBad
                "keyRevoked" -> msg = s.loginRevoked
                "tooMany" -> msg = s.loginTooMany
                else -> msg = r
            }
            if (r != null) fault = if (r == "badLogin") LoginFault(password = s.loginBad) else LoginFault(other = msg)
        }
    }
    fun open(path: String) { if (url.isNotBlank()) runCatching { uri.openUri(url.trim().trimEnd('/') + path) } }

    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onClose)
    if (isPhone) return PhoneLogin(email, { email = it; fault = LoginFault() }, password, { password = it; fault = LoginFault() },
        if (fixed) null else ({ OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(), label = { Text(s.loginServer) }, placeholder = { Text("https://…") }) }),
        fault, busy, url.isNotBlank(), ::submit, { open("/forgot") }, { open("/signup") }, onClose)
    AppBackground {
        DialogX(onClose, Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp))
        Row(Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lang.entries.forEach { l -> Chip3D(language.lang == l, { language.lang = l }, { Text(l.label) }) }
        }
        Column(
            Modifier.align(Alignment.Center).widthIn(max = 440.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(s.appName, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = Brand.Accent)
            Text(s.loginTagline, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted, textAlign = TextAlign.Center)
            Card3D {
                Text(s.loginHeadline, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(s.loginSub, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                if (!fixed) OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(),
                    label = { Text(s.loginServer) }, placeholder = { Text("https://…") })
                OutlinedTextField(
                    email, { email = it; msg = null }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(),
                    label = { Text(s.loginEmail) }, leadingIcon = { Text("✉️") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    password, { password = it; msg = null }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(),
                    label = { Text(s.loginPassword) }, leadingIcon = { Text("🔒") },
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = { TextButton(onClick = { showPw = !showPw }) { Text(if (showPw) s.loginHide else s.loginShow) } },
                )
                msg?.let {
                    Surface(shape = RoundedCornerShape(12.dp), color = Brand.Field) {
                        Text("⚠️  $it", Modifier.fillMaxWidth().padding(12.dp), color = Brand.Bad, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Button3D(enabled = canSubmit, busy = busy, onClick = ::submit) { Text(s.loginGet, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { open("/forgot") }, enabled = url.isNotBlank()) { Text(s.loginForgotLink) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.loginNew, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                TextButton(onClick = { open("/signup") }, enabled = url.isNotBlank()) {
                    Text(s.loginCreate, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        // poora parda: band karne ka button neeche (phone)
        Box(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)) { DialogCancel(onClose, LocalStrings.current.job.close) }
    }
}
