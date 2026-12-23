package org.droidhubworld.timeline.ui.desktop

import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.ExportSettings
import org.droidhubworld.timeline.ui.editor.PlaybackCopies
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.roundToInt

/** Export se pehle ka bada dialog (D32): baayen jhalak aur jaankari, daayen settings. */
@Composable
internal fun DeskExport(
    initial: ExportSettings, seconds: Double, maxHeight: Int, format: String, project: DesktopProject?,
    onChange: (ExportSettings) -> Unit, onClose: () -> Unit, onExport: () -> Unit, host: TimelineHost, preview: @Composable BoxScope.() -> Unit,
) {
    val s = LocalEditorLabels.current
    val now = initial.copy(height = initial.height.coerceAtMost(maxHeight))
    /** Export dabate waqt bhi: kuch na badla ho to bhi wahi settings project me likhi jayein jo yahan dikh rahi hain. */
    fun set(x: ExportSettings) = onChange(x)
    val scope = rememberCoroutineScope()
    var place by remember { mutableStateOf(host.recall("export.place").orEmpty()) }   // "" = project ka folder
    fun put(folder: String) { place = folder; host.keep("export.place", folder) }
    val (w, h) = now.size(format)
    val mb = now.megabytes(seconds)
    val free = remember(project?.folder) { project?.folder?.let { DeskShot.freeSpace?.invoke(it) } }
    DeskDialog(s.prop(Prop.EXP_TITLE), onClose, 760.dp) {
        Row(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(8.dp)).background(Ed.Deep), contentAlignment = Alignment.Center, content = preview)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Ed.Field).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (project != null) {
                        Fact(s.prop(Prop.EXP_NAME), if (place.isEmpty()) "final.${now.kind}" else "${project.name}.${now.kind}")
                        Fact(s.prop(Prop.EXP_PLACE), if (project.touch) "Movies/JugnuClip" else place.ifEmpty { project.folder })   // tablet: file gallery me jati hai
                    }
                    Fact(s.prop(Prop.EXP_SIZE), if (mb < 1) "<1 MB" else if (mb >= 1000) "~${(mb / 100).roundToInt() / 10.0} GB" else "~${mb.roundToInt()} MB")
                    Fact(s.prop(Prop.EXP_TIME), timecode(seconds))
                    Fact(s.aspectRatio, "${now.ratio.ifEmpty { format }} ($w×$h)")
                }
                project?.pickFolder?.let { pick -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(s.prop(Prop.EXP_CHANGE), Modifier.weight(1f), Icon.Folder) { scope.launch { pick()?.let(::put) } }
                    if (place.isNotEmpty()) Chip(s.reset, border = true) { put("") }
                } }
                if (free != null && free < (mb * 3 + 200) * 1_000_000) Text("⚠ " + s.prop(Prop.EXP_LOWDISK), color = Ed.Accent, fontSize = 12.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                fun res(v: Int) = when (v) { 2160 -> "4K UHD"; 4320 -> "8K"; 1080 -> "1080p Full HD"; 720 -> "720p HD"; else -> "${v}p" }
                Line(s.prop(Prop.EXP_RES)) {
                    PickBox(res(now.height), ExportSettings.HEIGHTS.filter { it <= maxHeight }.map { v -> MenuEntry(res(v), checked = now.height == v) { set(now.copy(height = v, bitrate = ExportSettings.recommended(v, now.fps))) } })
                }
                Line(s.prop(Prop.EXP_FPS)) {
                    PickBox("${now.fps} fps", ExportSettings.FPS.map { f -> MenuEntry("$f fps", checked = now.fps == f) { set(now.copy(fps = f, bitrate = ExportSettings.recommended(now.height, f))) } })
                }
                Line(s.aspectRatio) {
                    fun name(r: String) = r.ifEmpty { s.prop(Prop.EXP_SAME) }
                    PickBox(name(now.ratio), ExportSettings.RATIOS.map { r -> MenuEntry(name(r), checked = now.ratio == r) { set(now.copy(ratio = r)) } })
                }
                Line(s.prop(Prop.EXP_FORMAT)) { PickBox(now.kind.uppercase(), ExportSettings.KINDS.map { k -> MenuEntry(k.uppercase(), checked = now.kind == k) { set(now.copy(kind = k, codec = if (k != "mov" && now.codec == "prores") "h264" else now.codec)) } }) }
                Line(s.prop(Prop.EXP_CODEC)) {
                    PickBox(when (now.codec) { "h265" -> "HEVC / H.265"; "prores" -> "ProRes 422"; else -> "H.264 / AAC" },
                        listOf(MenuEntry("H.264 / AAC", checked = now.codec == "h264") { set(now.copy(codec = "h264")) }, MenuEntry("HEVC / H.265", checked = now.codec == "h265") { set(now.copy(codec = "h265")) }, MenuEntry("ProRes 422 (MOV)", checked = now.codec == "prores") { set(now.copy(codec = "prores", kind = "mov")) }))
                }
                val good = ExportSettings.recommended(now.height, now.fps)
                val levels = listOf(Prop.EXP_LOW to maxOf(1, good / 2), Prop.EXP_MEDIUM to good, Prop.EXP_HIGH to minOf(100, good * 2))
                Line(s.prop(Prop.EXP_QUALITY)) {
                    PickBox((levels.firstOrNull { it.second == now.bitrate }?.let { s.prop(it.first) + " · " } ?: "") + "${now.bitrate} Mbps",
                        levels.map { (name, rate) -> MenuEntry(s.prop(name) + " · $rate Mbps", checked = now.bitrate == rate) { set(now.copy(bitrate = rate)) } })
                }
                SwitchRow(s.prop(Prop.EXP_MARK), now.watermark, Modifier.fillMaxWidth()) { set(now.copy(watermark = it)) }
                SwitchRow(s.prop(Prop.EXP_AUDIO), now.audio, Modifier.fillMaxWidth()) { set(now.copy(audio = it)) }
                SwitchRow(s.prop(Prop.EXP_GPU), now.gpu, Modifier.fillMaxWidth()) { set(now.copy(gpu = it)) }
                if (now.kind == "gif") Note(s.prop(Prop.EXP_GIF_NOTE))
                project?.upload?.let { Note(s.prop(Prop.EXP_AFTER)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            project?.onQueue?.let { add -> OutlineButton(s.prop(Prop.EXP_QUEUE), Modifier.width(190.dp)) { set(now); onClose(); add() } }   // chaudai na do to poori jagah le kar Export ko bahar dhakel deta hai
            AccentButton("↗  " + s.prop(Prop.EXP_NOW)) { set(now); onExport() }
        }
    }
}

@Composable
internal fun AccentButton(text: String, onClick: () -> Unit) =
    Text(text, Modifier.clip(RoundedCornerShape(7.dp)).background(Ed.Accent).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp), color = Ed.Deep, fontSize = 13.sp, fontWeight = FontWeight.Bold)

@Composable
private fun Fact(name: String, value: String) = Column {
    Text(name, color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp)
    Text(value, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Line(name: String, control: @Composable () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(name, Modifier.width(130.dp), color = Ed.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Box(Modifier.weight(1f)) { control() }
}

/** Settings (D39): aam baatein, bhasha aur jagah (app deta hai), shortcut, performance. */
@Composable
internal fun DeskSettings(project: DesktopProject?, onShortcuts: () -> Unit, copies: PlaybackCopies?, onClose: () -> Unit) {
    val s = LocalEditorLabels.current
    DeskDialog(s.deskItems.split(',')[6], onClose, 460.dp) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Head(s.prop(Prop.SET_GENERAL))
            project?.onAutoSave?.let { set -> SwitchRow(s.autoSave, project.autoSave, Modifier.fillMaxWidth(), onChange = set) }
            project?.settings?.let { extra -> MaterialTheme(colorScheme = darkColorScheme(primary = Ed.Accent, onPrimary = Ed.Deep, onSurface = Ed.Text)) {
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Ed.Text) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { extra() } }
            } }
            OutlineButton(s.deskItems.split(',')[5], icon = Icon.Keyboard, onClick = onShortcuts)
            Rule()
            Head(s.prop(Prop.SET_PERF))
            copies?.Rows()
        }
    }
}
