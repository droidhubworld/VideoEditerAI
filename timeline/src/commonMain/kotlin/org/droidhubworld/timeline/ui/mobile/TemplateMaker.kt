package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.*

/** ⋮ → Make template: khula ho to us waqt ki timeline. */
internal object TemplateAsk { var open by mutableStateOf<Timeline?>(null) }

@Composable
internal fun TemplateMaker(host: TimelineHost) { TemplateAsk.open?.let { t -> key(t) { MakerScreen(host, t) { TemplateAsk.open = null } } } }

/** Naam, kaunsi photo / video badlegi (shuru me sab), gaana saath ya nahi. Poora parda: button neeche. */
@Composable
private fun MakerScreen(host: TimelineHost, t: Timeline, onClose: () -> Unit) {
    val s = LocalEditorLabels.current; val names = s.prop(Prop.TPL_NAMES).split(','); val scope = rememberCoroutineScope()
    val media = remember { Molds.media(t) }
    val change = remember { mutableStateListOf<String>().apply { addAll(media) } }
    var name by remember { mutableStateOf("") }; var sound by remember { mutableStateOf(true) }; var busy by remember { mutableStateOf(false) }
    val sounds = t.music != null || t.voices.isNotEmpty()
    fun save() {
        if (busy) return
        if (change.isEmpty()) return host.message(names[9])
        busy = true
        scope.launch {
            val slots = media.filter { it in change }.map { m -> val first = t.clips.firstOrNull { it.source == m }?.start ?: t.overlays.first { it.source == m }.from
                Molds.Slot(m, Molds.seconds(t, m), host.resolve(t, m)?.let { frameShape(host, it, first) }?.toDouble() ?: (9.0 / 16), !Cutout.isPhoto(m)) }
            val done = runCatching { host.saveTemplate(Molds.strip(t, sound), name.trim(), slots, sound) }.getOrDefault(false)
            busy = false; host.message(names[if (done) 7 else 8]); if (done) onClose()
        }
    }
    PanelBackHandler(true) { if (!busy) onClose() }
    Box(Modifier.fillMaxSize().zIndex(60f).background(Color(0xFF0E0F11)).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
            Text(names[0], Modifier.padding(vertical = 12.dp), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1E2024)).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (name.isEmpty()) Text(names[1], color = Mo.Dim, fontSize = 15.sp)
                BasicTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(Color.White, 15.sp), cursorBrush = SolidColor(Mo.Pick))
            }
            Text(names[2], Modifier.padding(top = 14.dp, bottom = 8.dp), color = Mo.Sub, fontSize = 13.sp)
            LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                items(media, key = { it }) { m ->
                    val on = m in change; val shape = RoundedCornerShape(10.dp)
                    val picture = rememberFrame(host, host.resolve(t, m), t.clips.firstOrNull { it.source == m }?.start ?: t.overlays.firstOrNull { it.source == m }?.from ?: 0.0)
                    Box(Modifier.aspectRatio(1f).clip(shape).background(Color.Black).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Color(0x55FFFFFF), shape).clickable { if (on) change.remove(m) else change.add(m) }) {
                        if (picture != null) Image(picture, null, Modifier.fillMaxSize().alpha(if (on) 1f else .5f), contentScale = ContentScale.Crop)
                        Text(names[if (on) 3 else 4], Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(if (on) Mo.Pick else Color(0xCC000000)).padding(vertical = 3.dp), color = if (on) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        if (on) Text("${media.filter { it in change }.indexOf(m) + 1}", Modifier.align(Alignment.TopStart).padding(5.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 1.dp), color = Color.White, fontSize = 11.sp)
                    }
                }
            }
            if (sounds) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(names[5], Modifier.weight(1f), color = Color.White, fontSize = 14.sp); Switch(sound, { sound = it })
            }
            Box(Modifier.padding(vertical = 8.dp).alpha(if (busy) .5f else 1f)) { DialogButtons(s.cancel to { if (!busy) onClose() }, names[6] to ::save) }
        }
    }
}
