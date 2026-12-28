package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import org.droidhubworld.timeline.ui.DialogButtons
import org.droidhubworld.timeline.ui.LocalPhoneLook
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.droidhubworld.timeline.host.LocalAdSlot
import org.droidhubworld.timeline.host.LocalEditorLabels

/** Lambe kaam (reverse, audio cleanup) ka poora parda: gol progress, uske neeche vigyapan (app de to), sabse neeche Cancel. Back se band nahi hota. */
@Composable
internal fun BusyDialog(title: String, note: String, percent: Int, onCancel: () -> Unit) {
    val s = LocalEditorLabels.current
    val ad = LocalAdSlot.current
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .85f)).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val phone = LocalPhoneLook.current
            if (!phone) CloseCircle(onCancel, Modifier.align(Alignment.Start).padding(16.dp))
            Spacer(Modifier.weight(1f))
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(note, Modifier.padding(top = 14.dp), color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
            Box(Modifier.padding(vertical = 20.dp).size(80.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 3.dp.toPx()
                    val at = Offset(w / 2, w / 2)
                    val ring = Size(size.width - w, size.height - w)
                    drawArc(Color(0xFF5F5F5F), 0f, 360f, false, at, ring, style = Stroke(w))
                    drawArc(Mo.Pick, -90f, percent.coerceIn(0, 100) * 3.6f, false, at, ring, style = Stroke(w))
                }
                Text("${percent.coerceIn(0, 100)}%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Box(Modifier.fillMaxWidth()) { ad() }
            Spacer(Modifier.weight(1f))
            if (phone) DialogButtons(s.cancel to onCancel, main = false)
        }
    }
}
