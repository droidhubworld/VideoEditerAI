package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.roundToInt

private const val RECENT = "desk.backColors"

/** Haal ke chune rang (app me yaad). */
internal fun recentColors(host: TimelineHost) = host.recall(RECENT)?.split(',')?.filter { CanvasBack.parse(it)?.color != null }.orEmpty()
internal fun rememberColor(host: TimelineHost, hex: String) = host.keep(RECENT, (listOf(hex) + recentColors(host)).distinct().take(7).joinToString(","))

/** Background (poore project ka): Dhundhla, Rang, Gradient, Tasveer. */
@Composable
internal fun BackgroundInspector(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val value = timeline.canvas
    val on = CanvasBack.on(value)
    val now = CanvasBack.parse(CanvasBack.switched(value, true))
    val edits = rememberEdits(state, run, "back")
    fun to(next: String): (Timeline) -> Timeline = { t -> t.copy(canvas = next) }
    fun set(next: String) = edits.once(to(next))
    val tab = DeskLayout.backTab
    val close = { DeskLayout.back = false; DeskLayout.dropping = false }
    val reset = { set("") }
    val tabs = listOf(Prop.BLUR_TAB, Prop.COLOR_TAB, Prop.GRADIENT_TAB, Prop.IMAGE_TAB).mapIndexed { n, w -> DeskTab(s.prop(w), n == tab) { DeskLayout.backTab = n; DeskLayout.dropping = false } }
    DeskInspector(s.prop(Prop.BACK_TITLE), close, reset, tabs, { Tip(s.prop(Prop.ON_HINT)) { OnOff(on) { v -> set(CanvasBack.switched(value, v)) } } }) {
        key(tab) {
            DeskBody {
                Note(s.prop(Prop.WHOLE_PROJECT))
                when (tab) {
                    0 -> {
                        Head(s.prop(Prop.BLUR_LEVEL))
                        Cards(listOf(0) + CanvasBack.BLURS) { _, b, m -> Pick(if (b == 0) s.prop(Prop.BG_NONE) else "$b%", if (b == 0) value.isEmpty() else now?.blur == b, m) { set(if (b == 0) "" else CanvasBack.blur(b)) } }
                        SlideRow(s.strengthName(), (now?.blur ?: 0).toDouble(), 0.0..100.0, edits, "%", color = Ed.Accent) { x -> to(if (x < 1) "" else CanvasBack.blur(x.roundToInt())) }
                    }
                    1 -> ColorBack(host, now, edits, ::to)
                    2 -> GradientBack(now?.gradient, edits, ::to)
                    else -> ImageBack(host, timeline, run, now, edits, ::to)
                }
            }
        }
        Rule()
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolChip(Icon.Undo, s.reset.replace('\n', ' '), onClick = reset)
            ToolChip(Icon.Trash, s.prop(Prop.REMOVE_BACK), onClick = reset)
        }
    }
}

@Composable
private fun EditorLabels.strengthName() = prop(Prop.STRENGTH)

@Composable
private fun Swatch(hex: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.height(30.dp).clip(BOX).background(colorOfHex(hex)).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable(onClick = onClick))

@Composable
private fun ColumnScope.ColorBack(host: TimelineHost, now: CanvasBack?, edits: Edits, to: (String) -> (Timeline) -> Timeline) {
    val s = LocalEditorLabels.current
    val base = now?.base
    val opacity = now?.opacity ?: 100
    fun pick(hex: String) = edits.once(to(CanvasBack.color(hex, opacity)))
    Head(s.prop(Prop.SOLID_COLORS))
    Cards(CanvasBack.COLORS, 5) { _, hex, m -> Swatch(hex, base == hex, m) { pick(hex); rememberColor(host, hex) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Pick(s.prop(Prop.EYEDROPPER), DeskLayout.dropping) { DeskLayout.dropping = !DeskLayout.dropping }
        if (base != null) Swatch(base, false, Modifier.width(30.dp)) {}
    }
    if (DeskLayout.dropping) Note(s.prop(Prop.DROPPER_HINT))
    ColorRow(s.prop(Prop.COLOR_CODE), base ?: "#000000", listOf("#000000", "#FFFFFF", "#FFD60A"), edits) { c -> to(CanvasBack.color(c, opacity)) }
    val recent = recentColors(host)
    if (recent.isNotEmpty()) {
        Head(s.prop(Prop.RECENT_COLORS))
        Cards(recent, 7) { _, hex, m -> Swatch(hex, base == hex, m) { pick(hex) } }
    }
    Rule()
    SlideRow(s.prop(Prop.OPACITY_BACK), opacity.toDouble(), 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent, enabled = base != null) { x -> to(CanvasBack.color(base ?: "#000000", x.roundToInt())) }
}

@Composable
private fun ColumnScope.GradientBack(now: Gradient?, edits: Edits, to: (String) -> (Timeline) -> Timeline) {
    val s = LocalEditorLabels.current
    val g = now ?: CanvasBack.GRADIENTS[0]
    fun put(next: Gradient) = to(CanvasBack.gradient(next))
    Head(s.prop(Prop.GRADIENT_PRESETS))
    val names = s.prop(Prop.G_SUNSET, CanvasBack.GRADIENTS.size)
    Cards(CanvasBack.GRADIENTS, 2) { n, preset, m ->
        val on = now?.from == preset.from && now.to == preset.to
        Box(m.height(42.dp).clip(BOX).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { edits.once(put(preset)) }, contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize()) { drawRect(gradientBrush(preset, size)) }
            Text(names[n], Modifier.padding(3.dp), color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Rule()
    Head(s.prop(Prop.GRADIENT_OWN))
    val ends = listOf("#FFFFFF", "#000000", "#FFD60A", "#1565C0")
    ColorRow(s.prop(Prop.COLOR_1), g.from, ends, edits) { c -> put(g.copy(from = c)) }
    ColorRow(s.prop(Prop.COLOR_2), g.to, ends, edits) { c -> put(g.copy(to = c)) }
    SlideRow(s.prop(Prop.BG_ANGLE), g.angle.toDouble(), 0.0..360.0, edits, "°", rest = 45.0, color = Ed.Accent, enabled = !g.radial) { x -> put(g.copy(angle = x.roundToInt() % 360)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.BG_STYLE))
        Row(Modifier.weight(0.66f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pick(s.prop(Prop.BG_LINEAR), now != null && !g.radial, Modifier.weight(1f)) { edits.once(put(g.copy(radial = false))) }
            Pick(s.prop(Prop.BG_RADIAL), now != null && g.radial, Modifier.weight(1f)) { edits.once(put(g.copy(radial = true))) }
        }
    }
}

@Composable
private fun ColumnScope.ImageBack(host: TimelineHost, timeline: Timeline, run: DeskCommands, now: CanvasBack?, edits: Edits, to: (String) -> (Timeline) -> Timeline) {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    fun use(source: String) = run.edit(run.now().let { it.copy(canvas = CanvasBack.image(source)) })
    if (picker) host.Picker(MediaKind.IMAGE, timeline, { picker = false; use(it) }, { picker = false })
    Head(s.prop(Prop.OWN_IMAGE))
    OutlineButton(s.prop(Prop.UPLOAD_IMAGE), icon = Icon.Plus) { scope.launch { val picked = host.pickImages(run.now()); if (picked == null) picker = true else picked.firstOrNull()?.let(::use) } }
    now?.image?.let { name ->
        rememberPicture(host, host.resolve(timeline, name))?.let { Image(it, null, Modifier.fillMaxWidth().height(70.dp).clip(BOX), contentScale = ContentScale.Crop) }
    }
    Rule()
    Head(s.prop(Prop.TEXTURES))
    val names = s.prop(Prop.T_STUDIO, CanvasBack.TEXTURES.size)
    Cards(CanvasBack.TEXTURES, 2) { n, id, m ->
        val on = now?.texture == id
        Box(m.height(42.dp).clip(BOX).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { edits.once(to(CanvasBack.texture(id))) }, contentAlignment = Alignment.BottomCenter) {
            rememberPicture(host, CanvasBack.texture(id))?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            Text(names[n], Modifier.fillMaxWidth().background(Color(0x99000000)).padding(2.dp), color = Color.White, fontSize = 10.sp, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    Rule()
    Head(s.prop(Prop.IMAGE_SETTINGS))
    val source = now?.image
    val fit = now?.fit == true
    val blur = now?.imageBlur ?: 0
    val bright = now?.brightness ?: 100
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.BG_FIT_MODE))
        Row(Modifier.weight(0.66f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pick(s.prop(Prop.BG_FILL), source != null && !fit, Modifier.weight(1f)) { source?.let { edits.once(to(CanvasBack.image(it, false, blur, bright))) } }
            Pick(s.prop(Prop.BG_FIT), source != null && fit, Modifier.weight(1f)) { source?.let { edits.once(to(CanvasBack.image(it, true, blur, bright))) } }
        }
    }
    SlideRow(s.prop(Prop.BLUR_TAB), blur.toDouble(), 0.0..100.0, edits, "%", rest = 0.0, color = Ed.Accent, enabled = source != null) { x -> to(CanvasBack.image(source.orEmpty(), fit, x.roundToInt(), bright)) }
    SlideRow(s.prop(Prop.BG_BRIGHTNESS), bright.toDouble(), 0.0..200.0, edits, "%", rest = 100.0, color = Ed.Accent, enabled = source != null) { x -> to(CanvasBack.image(source.orEmpty(), fit, blur, x.roundToInt())) }
}
