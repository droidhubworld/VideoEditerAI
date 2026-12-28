package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.DialogCancel
import com.jugnuclip.app.ui.components.DialogX
import com.jugnuclip.app.ui.components.sizeText
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.share.AppShare
import com.jugnuclip.app.share.ReceiveResult
import com.jugnuclip.app.share.SendSession
import com.jugnuclip.app.showToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Is phone ke models doosre phone ko bhejna: Wi-Fi par code dikhata hai. Band karte hi server band. */
@Composable
fun SendModelsDialog(onClose: () -> Unit) {
    val host = AppShare.host ?: return
    var session by remember { mutableStateOf<SendSession?>(null) }
    var failed by remember { mutableStateOf<String?>(null) }
    val (files, bytes) = remember { host.modelsSummary() }
    LaunchedEffect(Unit) {
        if (files == 0) { failed = tr("Nothing to send yet: download the voice tools and smart clip tools first.", "भेजने को कुछ नहीं: पहले आवाज़ वाले और smart clip के औज़ार डाउनलोड करो।", "भेजने को कुछ नहीं: पहले voice और smart clip tools download करो।"); return@LaunchedEffect }
        session = host.startSending()
        if (session == null) failed = tr("No Wi-Fi found. Connect to Wi-Fi (or turn on a hotspot) on both phones.", "Wi-Fi नहीं मिला। दोनों फ़ोन Wi-Fi से जोड़ो (या एक में hotspot चालू करो)।", "Wi-Fi नहीं मिला। दोनों phone Wi-Fi से जोड़ो (या एक में hotspot चालू करो)।")
    }
    DisposableEffect(Unit) { onDispose { host.stopSending() } }
    Dialog(onDismissRequest = onClose) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { DialogX(onClose); Text("📤  " + tr("Send tools to another phone", "दूसरे फ़ोन को औज़ार भेजो", "दूसरे phone को tools भेजो"), style = MaterialTheme.typography.titleLarge) }
                val s = session
                when {
                    failed != null -> Text(failed!!)
                    s == null -> { CircularProgressIndicator(); Text(tr("Preparing…", "तैयार हो रहा है…", "तैयार हो रहा है…")) }
                    else -> {
                        Text(tr("On the other phone open JugnuClip → More → Receive tools, and enter:", "दूसरे फ़ोन में JugnuClip → और → औज़ार लो खोलो और ये भरो:", "दूसरे phone में JugnuClip → More → Receive tools खोलो और ये भरो:"))
                        Text(tr("Address", "पता", "Address"), style = MaterialTheme.typography.labelMedium)
                        Text(s.address, style = MaterialTheme.typography.headlineSmall)
                        Text(tr("Code", "कोड", "Code"), style = MaterialTheme.typography.labelMedium)
                        Text(s.code, style = MaterialTheme.typography.displaySmall)
                        Text(tr("${s.files} files · ${sizeText(s.bytes)}. Keep this screen open until the other phone finishes. Both phones must be on the same Wi-Fi.", "${s.files} फ़ाइलें · ${sizeText(s.bytes)}। दूसरे फ़ोन के पूरा होने तक यह स्क्रीन खुली रखो। दोनों फ़ोन एक ही Wi-Fi पर हों।", "${s.files} files · ${sizeText(s.bytes)}। दूसरे phone के पूरा होने तक यह screen खुली रखो। दोनों phone एक ही Wi-Fi पर हों।"), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(onClick = onClose, Modifier.align(androidx.compose.ui.Alignment.End)) { Text(tr("Done", "हो गया", "Done")) }
            }
        }
    }
}

/** Doosre phone se models lena: address + code bharo. */
@Composable
fun ReceiveModelsDialog(onClose: () -> Unit) {
    val host = AppShare.host ?: return
    var address by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Triple<Long, Long, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { DialogX(onClose, enabled = !busy); Text("📥  " + tr("Receive tools from another phone", "दूसरे फ़ोन से औज़ार लो", "दूसरे phone से tools लो"), style = MaterialTheme.typography.titleLarge) }
                Text(tr("On the other phone open More → Send tools, then type what it shows. Both phones on the same Wi-Fi.", "दूसरे फ़ोन में और → औज़ार भेजो खोलो, फिर जो दिखे वह यहाँ भरो। दोनों फ़ोन एक ही Wi-Fi पर।", "दूसरे phone में More → Send tools खोलो, फिर जो दिखे वह यहाँ भरो। दोनों phone एक ही Wi-Fi पर।"), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(address, { address = it.trim() }, label = { Text(tr("Address (like 192.168.1.5:40123)", "पता (जैसे 192.168.1.5:40123)", "Address (जैसे 192.168.1.5:40123)")) }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text(tr("6-digit code", "6 अंकों का कोड", "6 digit code")) }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                progress?.let { (d, t, n) ->
                    LinearProgressIndicator(progress = { if (t > 0) d.toFloat() / t else 0f }, Modifier.fillMaxWidth())
                    Text("${sizeText(d)} / ${sizeText(t)}  ·  $n", style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(androidx.compose.ui.Alignment.End)) {
                    DialogCancel(onClose, enabled = !busy)
                    Button(enabled = !busy && address.isNotBlank() && code.length == 6, onClick = {
                        busy = true; error = null; progress = null
                        scope.launch {
                            val r = try { host.receive(address, code) { d, t, n -> progress = Triple(d, t, n) } }
                                    catch (e: CancellationException) { throw e }
                                    catch (e: Exception) { ReceiveResult.Failed(e.message ?: "error") }
                            busy = false
                            when (r) {
                                is ReceiveResult.Done -> { showToast(tr("Tools received (${r.files} files). Ready to use.", "औज़ार मिल गए (${r.files} फ़ाइलें)। इस्तेमाल को तैयार।", "Tools मिल गए (${r.files} files)। इस्तेमाल को तैयार।"), true); onClose() }
                                is ReceiveResult.Failed -> error = r.message
                            }
                        }
                    }) { Text(tr("Receive", "लो", "Receive")) }
                }
            }
        }
    }
}
