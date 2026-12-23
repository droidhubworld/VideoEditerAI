package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.components.OutlinedTextField
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.ui.components.AdSize
import com.jugnuclip.app.ui.components.AdSlot
import com.jugnuclip.app.ui.components.LoginForKey
import com.jugnuclip.app.ui.components.RunPanel
import com.jugnuclip.app.ui.components.ScreenScaffold
import com.jugnuclip.app.ui.components.PillButton
import com.jugnuclip.app.ui.components.PickerDialog
import com.jugnuclip.app.ui.state.JobRunner

/** Pehli baar: server ka pata + chaabi, keywords bhejne ki ijazat (default band), phir Tools download aur install. */
@Composable
fun SetupScreen(engine: Engine, onDone: () -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var url by remember { mutableStateOf("") }
    var share by remember { mutableStateOf(true) } // default chalu (null = abhi tak kuchh chuna nahi); user kabhi bhi band kar sakta hai
    var clip by remember { mutableStateOf(false) } // CLIP model bada hai (~1.4 GB), isliye optional
    var keySaved by remember { mutableStateOf(false) }
    var needServer by remember { mutableStateOf(false) }
    var needLogin by remember { mutableStateOf(false) }
    val phone = remember { com.jugnuclip.app.getPlatform().name.startsWith("Android") }   // phone par Mac/Python/CLIP wali baatein nahi
    var loaded by remember { mutableStateOf(false) }   // settings aane tak server wala khana mat dikhao
    var fixed by remember { mutableStateOf(false) } // cloud ka pata DMG me bandha: user ko dikhta hi nahi
    var toolsParent by remember { mutableStateOf<String?>(null) }
    var freeGb by remember { mutableStateOf(0.0) }
    var pickLoc by remember { mutableStateOf(false) }
    var locErr by remember { mutableStateOf<String?>(null) }
    var phase by remember { mutableStateOf(0) } // 0 shuru nahi, 1 download, 2 install, 3 poora
    LaunchedEffect(Unit) {
        runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; fixed = it.cloudUrlFixed; keySaved = it.apiKeySet; share = it.shareKeywords != false; toolsParent = it.toolsParent; freeGb = it.toolsFreeGb }
        // Sab kuchh pehle se utra hua ho to seedha "poora" dikhao (dobara download ka button nahi)
        runCatching { engine.setupStatus() }.onSuccess { if (it.ready) phase = 3 }
        loaded = true
    }

    ScreenScaffold(s.setupTitle, icon = "⬇️") {
        Text(if (phone && phase == 3) s.setupReadyPhone else if (phone) s.setupIntroPhone else s.setupIntro)
        // Tools kahan lagenge (Mac ya external drive) + us drive par kitni jagah hai
        if (!phone) Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = Brand.Field) {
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
        if (runner.running) Text("🔒 ${s.setupLocked}", style = MaterialTheme.typography.bodySmall)
        if (loaded && !fixed) OutlinedTextField(url, { url = it; needServer = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.setupServerUrl) },
            placeholder = { Text("https://…") }, isError = needServer, supportingText = { if (needServer) Text(s.setupNeedServer) })
        LoginForKey(engine, url, keySaved, allowLogout = !phone) { keySaved = it }
        if (!phone) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(share, { share = it })
            Text(s.setupShare, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
        if (!phone) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(clip, { clip = it })
            Text(s.setupClip, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
        if (!(phone && phase == 3)) Button(enabled = !runner.running && phase != 3, onClick = {
            if (url.isBlank()) { needServer = true; return@Button }
            if (!keySaved) { needLogin = true; return@Button }
            scope.launch {
                runCatching { engine.saveSettings(cloudUrl = url, shareKeywords = share) }
                phase = 1; runner.start("@download", if (clip) listOf("--clip") else emptyList())?.join()
                if (runner.status != "done") return@launch
                phase = 2; runner.start("setup_tools", if (clip) listOf("--with-clip") else emptyList())?.join()
                if (runner.status == "done") phase = 3
            }
        }) { Text(if (!runner.running && phase in 1..2 && runner.status in listOf("stopped", "failed")) s.setupResume else if (phone) s.setupStartPhone else s.setupStart) }
        if (needLogin && !keySaved) Text(s.loginFirst, color = MaterialTheme.colorScheme.error)
        if (phase in 1..2 && !phone) Text(if (phase == 1) "① ${s.setupPhaseDownload}" else "② ${s.setupPhaseInstall}", style = MaterialTheme.typography.titleSmall)
        RunPanel(runner, onOpenFolder = null, compact = phone)
        // Intezaar ke samay badi vigyapan ki jagah (phone): download ke dauran user yahin dekhta hai
        if (phone) AdSlot(AdSize.Medium)
        if (phone && phase == 3) {
            var clipReady by remember { mutableStateOf(true) }
            LaunchedEffect(runner.running) { if (!runner.running) clipReady = runCatching { engine.clipReady() }.getOrDefault(true) }
            Text(s.tl.setupClipPhone, style = MaterialTheme.typography.bodyMedium)
            if (clipReady) Text("✅ ${s.tl.setupClipDone}", style = MaterialTheme.typography.titleSmall)
            else PillButton(s.tl.setupClipGet, { scope.launch { runner.start("@download", listOf("--clip-only"))?.join() } }, enabled = !runner.running)
        }
        if (phase == 3) {
            Text("✅ ${s.setupDone}", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onDone) { Text(s.setupContinue) }
        }
    }
}
