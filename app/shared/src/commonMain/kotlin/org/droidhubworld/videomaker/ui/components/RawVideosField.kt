package org.droidhubworld.videomaker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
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
fun RawVideosField(engine: Engine, projectPath: String, value: String, onValue: (String) -> Unit) =
    VideosPicker(engine, projectPath.trimEnd('/') + "/input/raw", value, onValue)

/** `dest` folder me kai videos chuno. `onClear` diya ho to "हटाओ" button bhi. */
@Composable
fun VideosPicker(engine: Engine, dest: String, value: String, onValue: (String) -> Unit, onClear: (suspend () -> Unit)? = null, boxed: Boolean = false) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var count by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    suspend fun reload() {
        count = runCatching { engine.listFiles(dest).items.count { it.kind == "video" } }.getOrDefault(0)
        if (count > 0 && value != dest) onValue(dest)
    }
    LaunchedEffect(dest) { reload() }
    val choose: () -> Unit = choose@{
        val pick = ManyPicker.handler ?: return@choose
        busy = true
        scope.launch { runCatching { pick(dest) }; reload(); busy = false }
    }
    val canPick = !busy && ManyPicker.handler != null
    if (boxed) {
        // Bina project wala phone layout: ek dabba, beech me ginti aur button
        Column(
            Modifier.fillMaxWidth().background(Color(0xFFF4F0FF), RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFD9D0F7), RoundedCornerShape(18.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("🎬", fontSize = 30.sp)
            Text(if (count > 0) s.videosCount.replace("%s", count.toString()) else s.videosTitle, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(if (count > 0) s.rawVideosMore else s.rawVideosChoose, choose, filled = true, enabled = canPick)
                if (onClear != null && count > 0) PillButton(s.clearVideos, { scope.launch { runCatching { onClear() }; onValue(""); reload() } }, danger = true, enabled = !busy)
            }
            Text(s.videosHint, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (count > 0) "🎬 " + s.rawVideosCount.replace("%s", count.toString()) else s.rawVideosLabel, style = MaterialTheme.typography.titleSmall)
        PillButton(if (count > 0) s.rawVideosMore else s.rawVideosChoose, choose, enabled = canPick)
        Text(s.rawVideosHint, style = MaterialTheme.typography.bodySmall)
    }
}

/** Phone: ek video chunne ka dabba (system ka picker), chuni file ka naam ke saath. */
@Composable
fun OneVideoPicker(engine: Engine, value: String, onValue: (String) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    ForgetMissingFile(engine, value) { onValue("") }
    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF4F0FF), RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFD9D0F7), RoundedCornerShape(18.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("🎬", fontSize = 30.sp)
        Text(if (value.isBlank()) s.ac.oneVideoTitle else value.substringAfterLast('/'), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        PillButton(if (value.isBlank()) s.chooseFile else s.ac.changeVideo, {
            busy = true
            scope.launch {
                runCatching { org.droidhubworld.videomaker.nativePick(false, setOf("video"), null, s.chooseFile) }.getOrNull()?.let(onValue)
                busy = false
            }
        }, filled = true, enabled = !busy)
        Text(s.videosHint, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}
