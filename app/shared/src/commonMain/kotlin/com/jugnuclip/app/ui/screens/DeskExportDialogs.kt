package com.jugnuclip.app.ui.screens

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.state.JobRunner
import com.jugnuclip.app.ui.state.fmtEta
import com.jugnuclip.app.ui.state.friendlyError
import kotlinx.coroutines.delay

internal val DeskBack = Color(0xFF1E2023)
internal val DeskField = Color(0xFF2A2D31)
internal val DeskAccent = Color(0xFFFFD60A)
internal val DeskText = Color(0xFFECEDEE)
internal val DeskDim = Color(0xFF9AA0A6)

/** Desktop ke gehre dialog ka khol (editor wale rang). */
@Composable
internal fun DarkWindow(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        MaterialTheme(colorScheme = darkColorScheme(primary = DeskAccent, onPrimary = Color(0xFF17181A), surface = DeskBack, onSurface = DeskText)) {
            CompositionLocalProvider(LocalContentColor provides DeskText) {
                Column(Modifier.width(520.dp).clip(RoundedCornerShape(12.dp)).background(DeskBack).border(1.dp, Color(0xFF3A3D42), RoundedCornerShape(12.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CloseCircle(onClose); Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    content()
                }
            }
        }
    }

/** Video banne ki halat (D41): pratishat, beeta aur bacha samay, rokna, folder kholna. `onDetails` = purana poora panel (log ke saath). */
@Composable
internal fun DeskProgressDialog(runner: JobRunner, file: String, onOpenFolder: () -> Unit, onDetails: () -> Unit, onClose: () -> Unit) {
    val s = LocalStrings.current
    val title = when (runner.status) {
        "running" -> tr("Exporting video…", "वीडियो एक्सपोर्ट हो रहा है…", "Video export ho raha hai…")
        "done" -> tr("Export complete", "एक्सपोर्ट पूरा हुआ", "Export poora hua")
        "stopped" -> tr("Export stopped", "एक्सपोर्ट रोका गया", "Export roka gaya")
        else -> tr("Export failed", "एक्सपोर्ट नहीं हो पाया", "Export nahi ho paya")
    }
    var passed by remember { mutableStateOf(0) }
    LaunchedEffect(runner.running, runner.startedAt) { while (runner.running) { passed = runner.startedAt.elapsedNow().inWholeSeconds.toInt(); delay(1000) } }
    DarkWindow(title, { if (!runner.running) onClose() }) {
        Text(file, color = DeskDim, fontSize = 12.sp)
        val p = runner.progress
        val done = runner.status == "done"
        val fraction = if (done) 1f else p?.fraction?.coerceIn(0f, 1f)
        if (fraction != null) {
            Text("${(fraction * 100).toInt()}%", color = DeskAccent, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally))
            LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(8.dp), color = DeskAccent, trackColor = DeskField)
        } else if (runner.running) LinearProgressIndicator(Modifier.fillMaxWidth().height(8.dp), color = DeskAccent, trackColor = DeskField)
        runner.step?.takeIf { runner.running }?.let { Text(s.stepOf(it.step, it.of) + "  ·  " + it.text, color = DeskDim, fontSize = 12.sp) }
        if (runner.running) Text(
            tr("Time taken: ", "बीता समय: ", "Beeta hua time: ") + fmtEta(passed) +
                (p?.etaSeconds?.takeIf { it > 0 }?.let { "    ·    " + s.timeLeft(fmtEta(it)) } ?: ""),
            color = DeskDim, fontSize = 12.sp,
        )
        if (runner.status == "failed") runner.error?.let { Text(friendlyError(it, s), color = Color(0xFFFF7B72), fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onDetails) { Text(tr("Details", "पूरा ब्योरा", "Details"), color = DeskDim) }
            Spacer(Modifier.weight(1f))
            if (runner.running) OutlinedButton({ com.jugnuclip.app.ui.state.RunGuard.leave {} }) { Text(s.stop, color = Color(0xFFFF7B72)) }
            else {
                if (runner.status == "stopped") Button({ runner.resume() }) { Text(s.job.resume) }
                if (done) Button(onOpenFolder) { Text(s.openFolder) }
            }
        }
    }
}

/** Jis clip ki file apni jagah par nahi (D49): nayi file chuno ya chhodo. */
@Composable
internal fun MissingMediaDialog(missing: List<String>, onLocate: (String) -> Unit, onSkip: () -> Unit) {
    val first = missing.first()
    DarkWindow(tr("Missing media", "फ़ाइल नहीं मिली", "File nahi mili"), onSkip) {
        Text(tr("${missing.size} file(s) of this project are not where they were.", "इस प्रोजेक्ट की ${missing.size} फ़ाइल अपनी जगह पर नहीं है।", "Is project ki ${missing.size} file apni jagah par nahi hai."), fontSize = 13.sp)
        Text(first.substringAfterLast('/'), color = Color(0xFFFF7B72), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(first, color = DeskDim, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            TextButton(onSkip) { Text(tr("Skip", "छोड़ें", "Skip karein"), color = DeskDim) }
            Button({ onLocate(first) }) { Text(tr("Find the file", "फ़ाइल ढूँढें", "File dhoondhein")) }
        }
    }
}
