package com.jugnuclip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.ui.state.JobRunner
import com.jugnuclip.app.ui.state.RunGuard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Phone: chalte kaam ki poori screen (upar progress card, neeche vigyapan card). Band karne par kaam chalta rehta hai. */
@Composable
fun ProcessScreen(title: String, onClose: () -> Unit, panel: @Composable () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DialogX(onClose, Modifier.padding(end = 12.dp))
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Brand.Ink)
                }
                panel()
                AdSlot(AdSize.Medium)
            }
            // poora parda: band karne ka button neeche
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) { DialogCancel(onClose, LocalStrings.current.job.close) }
        }
    }
}

/**
 * Progress panel kahan dikhe: `ownScreen` (phone) ho to alag [ProcessScreen] par, aur band karne ke baad "View progress" button;
 * warna wahi jagah. `keepButton` = false: kaam poora hone par button bhi hate (editor me wo hamesha upar ki jagah gherta rehta tha). `show` ko Start dabate hi true karo.
 */
@Composable
fun RunSection(title: String, runner: JobRunner, ownScreen: Boolean, show: MutableState<Boolean>, keepButton: Boolean = true, panel: @Composable () -> Unit) {
    if (!ownScreen) panel()
    else if (runner.status != "idle") {
        if (keepButton || runner.running) PillButton(LocalStrings.current.job.viewProgress, { show.value = true }, filled = true)
        if (show.value) ProcessScreen(title, { RunGuard.leave { show.value = false } }, panel)
    }
}

/** Yaad rakhi file ab na ho (hati / khisak gayi) to `onMissing`, taaki "video nahi mila" wali galti Start par na aaye. */
@Composable
fun ForgetMissingFile(engine: Engine, path: String, onMissing: () -> Unit) {
    LaunchedEffect(path) {
        if (path.isBlank()) return@LaunchedEffect
        val items = runCatching { engine.listFiles(path.substringBeforeLast('/')).items }.getOrNull() ?: return@LaunchedEffect
        if (items.none { it.name == path.substringAfterLast('/') }) onMissing()
    }
}
