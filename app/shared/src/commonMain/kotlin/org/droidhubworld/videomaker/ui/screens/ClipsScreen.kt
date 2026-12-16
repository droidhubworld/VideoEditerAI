package org.droidhubworld.videomaker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.AppProject
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.JobRunner

/**
 * Project ka text (reel.json ke cards) pehle se hai par kisi scene me video nahi: yahan video chuno, aur ऐप us text se har scene ke liye
 * sabse achha clip apne aap chun kar reel.json me bhar deta hai (text2reel ka wahi `--raw` milan, bas baad me chalaya hua).
 */
@Composable
fun ClipsScreen(engine: Engine, project: AppProject, onBack: () -> Unit, onDone: (raw: String) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var raw by remember { mutableStateOf(project.raw) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(runner.status) {
        if (runner.status == "done") { runCatching { engine.setProjectRaw(project.id, raw) }; onDone(raw) }
    }
    ScreenScaffold(s.clipsTitle, icon = "🎯", subtitle = s.clipsDesc, onBack = onBack) {
        Text(s.clipsHint, style = MaterialTheme.typography.bodyMedium)
        if (isPhone) RawVideosField(engine, project.path, raw) { raw = it }
        else PathField(engine, s.fieldRawFolder, raw, { raw = it }, folder = true)
        Button3D(enabled = raw.isNotBlank() && !runner.running, busy = runner.running, onClick = {
            err = null
            scope.launch {
                runCatching {
                    // Project ke cards ka text wapas jodo: har scene ek vaakya (nayi line se alag)
                    val reel = Reel.parse(engine.readText("${project.path}/reel.json"))
                    // Asli text (input/text.txt) ho to wahi; warna cards se jodkar wahi file bana do
                    val saved = "${project.path}/input/text.txt"
                    val src = if (runCatching { engine.readText(saved) }.isSuccess) saved else {
                        val text = reel.scenes.joinToString("\n") { sc -> sc.lines.joinToString(" ") { it.text } }.trim()
                        engine.saveText(text, project.path)
                    }
                    runner.start("text2reel", listOf(src, "--out", project.path, "--format", reel.format, "--raw", raw, "--yes"))
                }.onFailure { err = it.message }
            }
        }) { Text(s.clipsFind + "  ▶", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White) }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        RunPanel(runner, onOpenFolder = null)
    }
}
