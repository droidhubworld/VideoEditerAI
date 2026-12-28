package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.DialogCancel
import com.jugnuclip.app.ui.components.DialogX
import com.jugnuclip.app.ui.components.sizeText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.StorageUse
import com.jugnuclip.app.i18n.tr
import kotlin.math.round
import kotlinx.coroutines.launch

/** Settings me "jagah saaf karo". Jis platform par engine ye nahi deta wahan kuch nahi dikhta. */
@Composable
internal fun StorageSection(engine: Engine) {
    val scope = rememberCoroutineScope()
    var use by remember { mutableStateOf<StorageUse?>(null) }
    var round by remember { mutableStateOf(0) }
    var asking by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    LaunchedEffect(round) { use = runCatching { engine.storageUse() }.getOrNull() }
    val u = use ?: return
    Text(tr("Storage", "स्टोरेज", "Storage"), style = MaterialTheme.typography.titleMedium)
    Text(tr("Temporary files: ", "अस्थायी फ़ाइलें: ", "Temporary files: ") + sizeText(u.temp) + "\n" +
        tr("Unused files made by the app: ", "ऐप की बनाई बेकार फ़ाइलें: ", "App ki banayi unused files: ") + sizeText(u.unused))
    Button(onClick = { note = ""; asking = true }, enabled = u.temp + u.unused > 0) { Text(tr("Clean up", "साफ़ करें", "Clean karein")) }
    if (note.isNotEmpty()) Text(note)
    if (asking) {
        val busy = tr("Wait for the current work to finish.", "चल रहा काम पूरा होने दें।", "Chal raha kaam poora hone dein.")
        val done = tr("Freed: ", "खाली हुई जगह: ", "Free hui jagah: ")
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { DialogX({ asking = false }); Text(tr("Clean up storage?", "स्टोरेज साफ़ करें?", "Storage clean karein?")) } },
            text = { Text(tr("Your projects and the videos you picked stay. These files are deleted for good.",
                "आपके project और चुने हुए वीडियो रहेंगे। ये फ़ाइलें हमेशा के लिए हट जाएँगी।",
                "Aapke projects aur chune hue videos rahenge. Ye files hamesha ke liye delete hongi.")) },
            confirmButton = { TextButton(onClick = {
                asking = false
                scope.launch {
                    runCatching { engine.cleanStorage() }.onSuccess { freed -> note = if (freed == null) busy else done + sizeText(freed) }.onFailure { note = it.message.orEmpty() }
                    round++
                }
            }) { Text(tr("Clean up", "साफ़ करें", "Clean karein")) } },
            dismissButton = { DialogCancel({ asking = false }) },
        )
    }
}
