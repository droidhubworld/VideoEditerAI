package org.droidhubworld.videomaker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.ManyPicker
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings

/**
 * Phone par "raw folder" chunne ki jagah: kai videos ek saath chuno. Wo project ke apne `raw/` folder me (ऐप ke andar) copy hote hain,
 * aur `onValue` ko wahi folder milta hai, isliye baaki tools bina badlav ke chalte hain.
 */
@Composable
fun RawVideosField(engine: Engine, projectPath: String, value: String, onValue: (String) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val dest = remember(projectPath) { projectPath.trimEnd('/') + "/input/raw" }
    var count by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    suspend fun reload() {
        count = runCatching { engine.listFiles(dest).items.count { it.kind == "video" } }.getOrDefault(0)
        if (count > 0 && value != dest) onValue(dest)
    }
    LaunchedEffect(dest) { reload() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (count > 0) "🎬 " + s.rawVideosCount.replace("%s", count.toString()) else s.rawVideosLabel, style = MaterialTheme.typography.titleSmall)
        PillButton(if (count > 0) s.rawVideosMore else s.rawVideosChoose, {
            val pick = ManyPicker.handler ?: return@PillButton
            busy = true
            scope.launch { runCatching { pick(dest) }; reload(); busy = false }
        }, enabled = !busy && ManyPicker.handler != null)
        Text(s.rawVideosHint, style = MaterialTheme.typography.bodySmall)
    }
}
