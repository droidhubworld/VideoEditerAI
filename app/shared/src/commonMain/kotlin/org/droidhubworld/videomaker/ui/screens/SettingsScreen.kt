package org.droidhubworld.videomaker.ui.screens

import org.droidhubworld.videomaker.ui.components.OutlinedTextField
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.*
import org.droidhubworld.videomaker.ui.screens.*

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
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.engine.Project
import org.droidhubworld.videomaker.i18n.*
import org.droidhubworld.videomaker.model.CheckResult
import org.droidhubworld.videomaker.model.allRequiredOk

@Composable
fun SettingsScreen(engine: Engine, serverUrl: String) {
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
        LoginForKey(engine, url, keySaved) { keySaved = it }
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
                    runCatching { engine.saveSettings(cloudUrl = url, shareKeywords = share, shareUsage = usage) }.onSuccess { saved = true; if (org.droidhubworld.videomaker.ui.components.isPhone) org.droidhubworld.videomaker.showToast(s.saved) }
                }
            }) { Text(s.save) }
            if (saved && !org.droidhubworld.videomaker.ui.components.isPhone) Text("✓ ${s.saved}", style = MaterialTheme.typography.labelMedium)   // phone par Toast
        }
    }
}
