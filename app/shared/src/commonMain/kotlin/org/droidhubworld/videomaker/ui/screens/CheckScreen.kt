package org.droidhubworld.videomaker.ui.screens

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
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.engine.Project
import org.droidhubworld.videomaker.i18n.*
import org.droidhubworld.videomaker.model.CheckResult
import org.droidhubworld.videomaker.model.allRequiredOk

@Composable
fun CheckScreen(engine: Engine, autoContinue: Boolean, onReady: () -> Unit) {
    val s = LocalStrings.current
    var results by remember { mutableStateOf<List<CheckResult>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var round by remember { mutableStateOf(0) }
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(round) {
        results = null; error = null
        runCatching { engine.doctor() }.onSuccess {
            results = it
            if (autoContinue && it.allRequiredOk()) onReady()
        }.onFailure { error = it.message ?: s.errServerDown }
    }
    ScreenScaffold(s.checkTitle, icon = "🩺") {
        when {
            error != null -> {
                Text(s.errServerDown, color = MaterialTheme.colorScheme.error)
                Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { round++ }) { Text(s.retry) }
            }
            results == null -> { Text(s.connecting); LinearProgressIndicator(Modifier.fillMaxWidth()) }
            else -> {
                val bad = results!!.filter { !it.ok }
                Text(if (bad.isEmpty()) "✅ ${s.checkAllGood}" else "⚠️ ${s.checkMissing}", style = MaterialTheme.typography.titleMedium)
                Text(s.checkNoAutoInstall, style = MaterialTheme.typography.bodySmall)
                bad.sortedByDescending { it.required }.forEach { r ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${if (r.required) "❌" else "⚠️"} ${r.name}  ·  ${if (r.required) s.checkRequired else s.checkOptional}",
                                style = MaterialTheme.typography.titleSmall)
                            if (r.detail.isNotBlank()) Text(r.detail, style = MaterialTheme.typography.bodySmall)
                            if (r.fix.isNotBlank()) {
                                Text("${s.checkHowToFix}: ${r.fix}")
                                TextButton(onClick = { clipboard.setText(AnnotatedString(r.fix)) }) { Text(s.copyCommand) }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { round++ }) { Text(s.recheck) }
                    if (bad.isNotEmpty() && results!!.allRequiredOk()) Button(onClick = onReady) { Text(s.navHome) }
                }
            }
        }
    }
}
