package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.isPhone
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.stepText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.jugnuclip.app.ui.state.ExportQueue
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

internal val DeskBack = Brand.Card
internal val DeskField = Brand.Field
internal val DeskAccent = Brand.Accent
internal val DeskText = Brand.Ink
internal val DeskDim = Brand.Muted

/** Gehre dialog ka khol. Pakka niyam: phone par upar ✕ nahi; neeche daayen "Close" likha button. `close` = false: dialog ke apne buttonon me band karna pehle se hai. */
@Composable
internal fun DarkWindow(title: String, onClose: () -> Unit, close: Boolean = true, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        run {
            CompositionLocalProvider(LocalContentColor provides DeskText) {
                Column(Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(DeskBack).border(1.dp, Brand.Line, RoundedCornerShape(12.dp)).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { com.jugnuclip.app.ui.components.DialogX(onClose); Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    content()
                    if (close && isPhone) Row(Modifier.fillMaxWidth(), Arrangement.End) { com.jugnuclip.app.ui.components.DialogCancel(onClose, tr("Close", "बंद करें", "Band karein")) }
                }
            }
        }
    }

/** Video banne ki halat (D41): pratishat, beeta aur bacha samay, rokna, folder kholna. `onDetails` = purana poora panel (log ke saath). */
@Composable
internal fun DeskProgressDialog(runner: JobRunner, file: String, onOpenFolder: () -> Unit, onUpload: () -> Unit, onDetails: () -> Unit, onClose: () -> Unit) {
    val s = LocalStrings.current
    val title = when (runner.status) {
        "running" -> tr("Exporting video…", "वीडियो एक्सपोर्ट हो रहा है…", "Video export ho raha hai…")
        "done" -> tr("Export complete", "एक्सपोर्ट पूरा हुआ", "Export poora hua")
        "stopped" -> tr("Export stopped", "एक्सपोर्ट रोका गया", "Export roka gaya")
        else -> tr("Export failed", "एक्सपोर्ट नहीं हो पाया", "Export nahi ho paya")
    }
    var passed by remember { mutableStateOf(0) }
    LaunchedEffect(runner.running, runner.startedAt) { while (runner.running) { passed = runner.startedAt.elapsedNow().inWholeSeconds.toInt(); delay(1000) } }
    DarkWindow(title, { if (!runner.running) onClose() }, close = !runner.running) {
        // Android par file app ke andar banti hai aur gallery me jati hai: raasta nahi, jagah batao
        if (!isPhone) Text(file, color = DeskDim, fontSize = 12.sp)
        else if (runner.status == "done") Text(tr("Saved to your gallery", "आपकी gallery में सहेजा गया", "Aapki gallery me save hua"), color = DeskDim, fontSize = 13.sp)
        val p = runner.progress
        val done = runner.status == "done"
        val fraction = if (done) 1f else p?.fraction?.coerceIn(0f, 1f)
        if (fraction != null) {
            Text("${(fraction * 100).toInt()}%", color = DeskAccent, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally))
            LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(8.dp), color = DeskAccent, trackColor = DeskField)
        } else if (runner.running) LinearProgressIndicator(Modifier.fillMaxWidth().height(8.dp), color = DeskAccent, trackColor = DeskField)
        runner.step?.takeIf { runner.running }?.let { Text(s.stepOf(it.step, it.of) + "  ·  " + stepText(it.text), color = DeskDim, fontSize = 12.sp) }
        if (runner.running) Text(
            tr("Time taken: ", "बीता समय: ", "Beeta hua time: ") + fmtEta(passed) +
                (p?.etaSeconds?.takeIf { it > 0 }?.let { "    ·    " + s.timeLeft(fmtEta(it)) } ?: ""),
            color = DeskDim, fontSize = 12.sp,
        )
        if (runner.status == "failed") runner.error?.let { Text(friendlyError(it, s), color = Brand.Bad, fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onDetails) { Text(tr("Details", "पूरा ब्योरा", "Details"), color = DeskDim) }
            Spacer(Modifier.weight(1f))
            if (runner.running) OutlinedButton({ com.jugnuclip.app.ui.state.RunGuard.leave {} }) { Text(s.stop, color = Brand.Bad) }
            else {
                if (runner.status == "stopped") Button({ runner.resume() }) { Text(s.job.resume) }
                if (done) OutlinedButton(onUpload) { Text(tr("Upload", "अपलोड करें", "Upload karein"), color = DeskAccent) }
                if (done && !isPhone) Button(onOpenFolder) { Text(s.openFolder) }
            }
        }
    }
}

/** Jis clip ki file apni jagah par nahi (D49): nayi file chuno ya chhodo. */
@Composable
internal fun MissingMediaDialog(missing: List<String>, onLocate: (String) -> Unit, onSkip: () -> Unit) {
    val first = missing.first()
    DarkWindow(tr("Missing media", "फ़ाइल नहीं मिली", "File nahi mili"), onSkip, close = false) {
        Text(tr("${missing.size} file(s) of this project are not where they were.", "इस प्रोजेक्ट की ${missing.size} फ़ाइल अपनी जगह पर नहीं है।", "Is project ki ${missing.size} file apni jagah par nahi hai."), fontSize = 13.sp)
        Text(first.substringAfterLast('/'), color = Brand.Bad, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(first, color = DeskDim, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            TextButton(onSkip) { Text(tr("Skip", "छोड़ें", "Skip karein"), color = DeskDim) }
            Button({ onLocate(first) }) { Text(tr("Find the file", "फ़ाइल ढूँढें", "File dhoondhein")) }
        }
    }
}

/** Pro tools › export ki qataar: har project ka haal, hatana / rokna. */
@Composable
internal fun ExportQueueList() {
    val s = LocalStrings.current
    for (item in ExportQueue.items) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, color = DeskText, fontSize = 12.sp, maxLines = 1)
                Text(when (item.status) {
                    "waiting" -> tr("Waiting", "इंतज़ार में", "Intezaar me"); "running" -> tr("Exporting…", "बन रहा है…", "Ban raha hai…")
                    "done" -> tr("Done", "हो गया", "Ho gaya"); "stopped" -> tr("Stopped", "रोका गया", "Roka gaya")
                    else -> item.runner?.error?.let { friendlyError(it, s) } ?: tr("Failed", "नहीं बना", "Nahi bana")
                }, color = if (item.status == "failed") Brand.Bad else DeskDim, fontSize = 11.sp)
            }
            TextButton({ ExportQueue.remove(item) }) { Text(if (item.status == "running") s.stop else "✕", color = DeskDim) }
        }
        if (item.status == "running") item.runner?.progress?.fraction?.let { f -> LinearProgressIndicator({ f.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(4.dp), color = DeskAccent, trackColor = DeskField) }
            ?: LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp), color = DeskAccent, trackColor = DeskField)
    }
}
