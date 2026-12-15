package org.droidhubworld.videomaker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.ui.components.LoginForKey
import org.droidhubworld.videomaker.ui.components.RunPanel
import org.droidhubworld.videomaker.ui.components.ScreenScaffold
import org.droidhubworld.videomaker.ui.components.PillButton
import org.droidhubworld.videomaker.ui.components.PickerDialog
import org.droidhubworld.videomaker.ui.state.JobRunner

/** Pehli baar: server ka pata + chaabi, keywords bhejne ki ijazat (default band), phir Tools download aur install. */
@Composable
fun SetupScreen(engine: Engine, onDone: () -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var url by remember { mutableStateOf("") }
    var share by remember { mutableStateOf(false) } // ijazat tabhi jab user khud chalu kare
    var clip by remember { mutableStateOf(false) } // CLIP model bada hai (~1.4 GB), isliye optional
    var keySaved by remember { mutableStateOf(false) }
    var needServer by remember { mutableStateOf(false) }
    var needLogin by remember { mutableStateOf(false) }
    var fixed by remember { mutableStateOf(false) } // cloud ka pata DMG me bandha: user ko dikhta hi nahi
    var toolsParent by remember { mutableStateOf<String?>(null) }
    var freeGb by remember { mutableStateOf(0.0) }
    var pickLoc by remember { mutableStateOf(false) }
    var workDir by remember { mutableStateOf("") }
    var workFree by remember { mutableStateOf(0.0) }
    var pickWork by remember { mutableStateOf(false) }
    var locErr by remember { mutableStateOf<String?>(null) }
    var phase by remember { mutableStateOf(0) } // 0 shuru nahi, 1 download, 2 install, 3 poora
    LaunchedEffect(Unit) {
        runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; fixed = it.cloudUrlFixed; keySaved = it.apiKeySet; share = it.shareKeywords == true; toolsParent = it.toolsParent; freeGb = it.toolsFreeGb; workDir = it.workspace; workFree = it.workspaceFreeGb }
    }

    ScreenScaffold(s.setupTitle, icon = "⬇️") {
        Text(s.setupIntro)
        if (runner.running) Text("🔒 ${s.setupLocked}", style = MaterialTheme.typography.bodySmall)
        if (!fixed) OutlinedTextField(url, { url = it; needServer = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.setupServerUrl) },
            placeholder = { Text("https://…") }, isError = needServer, supportingText = { if (needServer) Text(s.setupNeedServer) })
        // Tools kahan lagenge (Mac ya external drive) + us drive par kitni jagah hai
        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = androidx.compose.ui.graphics.Color(0xFFF1EBFF)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("💾 ${s.setupLocation}", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text((toolsParent ?: s.setupLocationDefault) + "   ·   ${((freeGb * 10).toInt() / 10.0)} ${s.setupFreeGb}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    PillButton(s.chooseFolder, { pickLoc = true }, enabled = !runner.running)
                    if (toolsParent != null) PillButton(s.setupLocationReset, {
                        scope.launch { runCatching { engine.saveSettings(toolsParent = "") }; runCatching { engine.settings() }.onSuccess { toolsParent = it.toolsParent; freeGb = it.toolsFreeGb } }
                    }, enabled = !runner.running)
                }
                Text(s.setupLocationHint, style = MaterialTheme.typography.bodySmall)
                locErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (pickLoc) PickerDialog(engine, true, null, toolsParent, { p ->
            pickLoc = false; locErr = null
            scope.launch {
                runCatching { engine.saveSettings(toolsParent = p) }.onFailure { locErr = it.message }
                runCatching { engine.settings() }.onSuccess { toolsParent = it.toolsParent; freeGb = it.toolsFreeGb }
            }
        }, { pickLoc = false })
        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = androidx.compose.ui.graphics.Color(0xFFEAF6FF)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📁 ${s.workFolder}", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$workDir   ·   ${((workFree * 10).toInt() / 10.0)} ${s.setupFreeGb}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    PillButton(s.chooseFolder, { pickWork = true }, enabled = !runner.running)
                }
                Text(s.workFolderHint, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (pickWork) PickerDialog(engine, true, null, workDir, { p ->
            pickWork = false; locErr = null
            scope.launch {
                runCatching { engine.saveSettings(workspace = p) }.onFailure { locErr = it.message }
                runCatching { engine.settings() }.onSuccess { workDir = it.workspace; workFree = it.workspaceFreeGb }
            }
        }, { pickWork = false })
        LoginForKey(engine, url, keySaved) { keySaved = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(share, { share = it })
            Text(s.setupShare, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(clip, { clip = it })
            Text(s.setupClip, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
        Button(enabled = !runner.running && phase != 3, onClick = {
            if (url.isBlank()) { needServer = true; return@Button }
            if (!keySaved) { needLogin = true; return@Button }
            scope.launch {
                runCatching { engine.saveSettings(cloudUrl = url, shareKeywords = share) }
                phase = 1; runner.start("@download", if (clip) listOf("--clip") else emptyList())?.join()
                if (runner.status != "done") return@launch
                phase = 2; runner.start("setup_tools", if (clip) listOf("--with-clip") else emptyList())?.join()
                if (runner.status == "done") phase = 3
            }
        }) { Text(if (!runner.running && phase in 1..2 && runner.status in listOf("stopped", "failed")) s.setupResume else s.setupStart) }
        if (needLogin && !keySaved) Text(s.loginFirst, color = MaterialTheme.colorScheme.error)
        if (phase in 1..2) Text(if (phase == 1) "① ${s.setupPhaseDownload}" else "② ${s.setupPhaseInstall}", style = MaterialTheme.typography.titleSmall)
        RunPanel(runner, onOpenFolder = null)
        if (phase == 3) {
            Text("✅ ${s.setupDone}", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onDone) { Text(s.setupContinue) }
        }
    }
}
