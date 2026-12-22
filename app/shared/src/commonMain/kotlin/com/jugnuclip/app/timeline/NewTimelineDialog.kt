package com.jugnuclip.app.timeline

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.Strings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.ui.components.AppDialog
import com.jugnuclip.app.ui.components.PathField
import com.jugnuclip.app.ui.components.PillButton

/** Naya video: naam, folder, format, kai videos/photos. Project banta hai aur usme pehli reel.json. */
@Composable
fun NewTimelineDialog(engine: Engine, onClose: () -> Unit, onCreated: (folder: String, reel: Reel) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("9:16") }
    var files by remember { mutableStateOf<List<String>>(emptyList()) }
    val phone = com.jugnuclip.app.ui.components.isPhone   // phone: folder ऐप ke andar apne aap, videos create ke baad usme copy
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun create() {
        busy = true; error = null
        scope.launch {
            try {
                if (!phone) {
                    runCatching { engine.allowFolder(folder) }
                    // purani reel.json par kabhi mat likho
                    if (runCatching { engine.readText("$folder/reel.json") }.isSuccess) { error = s.tl.folderHasReel; return@launch }
                }
                val project = engine.createProject(name, if (phone) name else folder)
                val chosen = if (phone) MultiPick.handler?.invoke(mediaFolder(project.path), false).orEmpty() else files
                val reel = Reel(format = format).toTimeline().copy(clips = importClips(engine, chosen)).toReel()
                engine.writeText("${project.path}/reel.json", reel.toJson())
                onCreated(project.path, reel)
            } catch (e: EngineException) {
                error = why(s, e)
            } finally { busy = false }
        }
    }

    AppDialog(
        title = s.tl.newTitle, icon = "🎬", confirmText = s.tl.create, cancelText = s.cancel, busy = busy,
        confirmEnabled = name.isNotBlank() && (phone || folder.isNotBlank() && files.isNotEmpty()), onConfirm = ::create, onDismiss = onClose,
    ) {
        OutlinedTextField(name, { if (it.length <= 60) name = it; error = null }, Modifier.fillMaxWidth(),
            label = { Text(s.projNameLabel) }, singleLine = true, shape = RoundedCornerShape(16.dp))
        if (!phone) PathField(engine, s.projPathLabel, folder, { folder = it; error = null }, folder = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("9:16", "16:9").forEach { f -> PillButton(f, { format = f }, filled = format == f) }
        }
        if (!phone) PillButton(s.tl.addMedia, { scope.launch { MultiPick.handler?.invoke(null, false)?.takeIf { it.isNotEmpty() }?.let { files = it } } })
        if (files.isNotEmpty()) Text(s.tl.filesChosen.replace("%s", files.size.toString()), style = MaterialTheme.typography.bodySmall)
        error?.let { Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall) }
    }
}

private fun why(s: Strings, e: EngineException) =
    when (e.code) { "nameTaken" -> s.projNameTaken; "nameEmpty" -> s.projNameEmpty; "nameLong" -> s.projNameLong; "pathTaken" -> s.projPathTaken; "pathEmpty" -> s.projPathEmpty; else -> s.projFail + ": " + e.message.orEmpty() }

/** "Save as": abhi ki timeline naye naam aur folder me. Video files wahin rehti hain jahan hain; purana project waisa hi. */
@Composable
fun SaveAsDialog(engine: Engine, timeline: () -> String?, onClose: () -> Unit, onSaved: (folder: String) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun save() {
        val reel = timeline() ?: return
        busy = true; error = null
        scope.launch {
            try {
                runCatching { engine.allowFolder(folder) }
                if (runCatching { engine.readText("$folder/reel.json") }.isSuccess) { error = s.tl.folderHasReel; return@launch }
                val project = engine.createProject(name, folder)
                engine.writeText("${project.path}/reel.json", reel)
                onSaved(project.path)
            } catch (e: EngineException) { error = why(s, e) } finally { busy = false }
        }
    }
    AppDialog(tr("Save as", "नए नाम से सहेजें", "Naye naam se save karo"), "💾", tr("Save", "सहेजें", "Save karo"), s.cancel, ::save, onClose, busy = busy, confirmEnabled = name.isNotBlank() && folder.isNotBlank()) {
        OutlinedTextField(name, { if (it.length <= 60) name = it; error = null }, Modifier.fillMaxWidth(), label = { Text(s.projNameLabel) }, singleLine = true, shape = RoundedCornerShape(16.dp))
        PathField(engine, s.projPathLabel, folder, { folder = it; error = null }, folder = true)
        error?.let { Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall) }
    }
}
