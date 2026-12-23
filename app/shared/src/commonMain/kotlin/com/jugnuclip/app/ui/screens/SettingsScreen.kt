package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.OutlinedTextField
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.*
import com.jugnuclip.app.ui.screens.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.Project
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.model.CheckResult
import com.jugnuclip.app.model.allRequiredOk

@Composable
fun SettingsScreen(engine: Engine, serverUrl: String, onOpen: (Screen) -> Unit) {
    val s = LocalStrings.current
    val language = LocalLanguage.current
    ScreenScaffold(s.settingsTitle, icon = "⚙️") {
        Text(s.settingsLanguage, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lang.entries.forEach { l ->
                Chip3D(selected = language.lang == l, onClick = { language.lang = l }, label = { Text(l.label) })
            }
        }
        Text(s.settingsServer, style = MaterialTheme.typography.titleMedium)
        Text(serverUrl)

        // Cloud server: pata, chaabi, aur keywords bhejne ki ijazat (kabhi bhi badal sakte hain)
        val scope = rememberCoroutineScope()
        var url by remember { mutableStateOf("") }
        var keySaved by remember { mutableStateOf(false) }
        var share by remember { mutableStateOf(true) }
        var usage by remember { mutableStateOf(true) }
        var fixed by remember { mutableStateOf(false) }
        var saved by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; fixed = it.cloudUrlFixed; keySaved = it.apiKeySet; share = it.shareKeywords != false; usage = it.shareUsage } }
        Text(s.settingsCloud, style = MaterialTheme.typography.titleMedium)
        if (!fixed) OutlinedTextField(url, { url = it; saved = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.setupServerUrl) })
        val session = LocalSession.current
        LoginForKey(engine, url, keySaved) { keySaved = it; session.loggedIn = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(share, { share = it; saved = false })
            Text(s.settingsShare, Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(usage, { usage = it; saved = false })
            Text(s.settingsUsage, Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                scope.launch {
                    runCatching { engine.saveSettings(cloudUrl = url, shareKeywords = share, shareUsage = usage) }.onSuccess { saved = true; if (com.jugnuclip.app.ui.components.isPhone) com.jugnuclip.app.showToast(s.saved) }
                }
            }) { Text(s.save) }
            if (saved && !com.jugnuclip.app.ui.components.isPhone) Text("✓ ${s.saved}", style = MaterialTheme.typography.labelMedium)   // phone par Toast
        }
        StorageSection(engine)
        Text(tr("Setup and help", "सेटअप और मदद", "Setup aur madad"), style = MaterialTheme.typography.titleMedium)
        ActionCard("⬇️", s.navSetup, "", Modifier.fillMaxWidth()) { onOpen(Screen.Setup) }
        ActionCard("🩺", s.navCheck, "", Modifier.fillMaxWidth()) { onOpen(Screen.Check) }
        ActionCard("🔑", s.navKeywords, "", Modifier.fillMaxWidth()) { onOpen(Screen.Keywords) }
        ShareSection()
        LegalLinks(url)
        LicensesLink()
    }
}

/** Phone: ऐप aur uske auzaar doosre phone ko dena / lena (desktop par host nahi hota, to kuchh nahi dikhta). */
@Composable
private fun ShareSection() {
    val host = com.jugnuclip.app.share.AppShare.host ?: return
    var sending by remember { mutableStateOf(false) }
    var receiving by remember { mutableStateOf(false) }
    if (sending) SendModelsDialog { sending = false }
    if (receiving) ReceiveModelsDialog { receiving = false }
    Text(tr("Share", "साझा करो", "Share"), style = MaterialTheme.typography.titleMedium)
    ActionCard("📲", tr("Share app", "ऐप साझा करो", "App share करो"), "", Modifier.fillMaxWidth()) { host.shareApp() }
    ActionCard("📤", tr("Send tools to another phone", "दूसरे फ़ोन को औज़ार भेजो", "दूसरे phone को tools भेजो"), "", Modifier.fillMaxWidth()) { sending = true }
    ActionCard("📥", tr("Receive tools from another phone", "दूसरे फ़ोन से औज़ार लो", "दूसरे phone से tools लो"), "", Modifier.fillMaxWidth()) { receiving = true }
}
