package org.droidhubworld.timeline.ui.desktop.inspector

import org.droidhubworld.timeline.ui.desktop.library.CheckRow
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.math.round

/** Jagah, naap, ghumav, opacity, aawaz aur baaki tools. */
@Composable
internal fun ColumnScope.BasicTab(it: Subject, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val mark = KeyMark(it.onKey, it.inside) { edits.once(it.toggleKey()) }
    Shade(it.off) {
        Head(n[20])
        if (it.moving && !it.inside) Note(s.prop(Prop.KEY_AWAY))
        SlideRow(n[21], it.scale * 100, it.scales.start * 100..it.scales.endInclusive * 100, edits, "%", rest = if (it.over != null) 50.0 else 100.0, log = true, key = mark, enabled = it.ready) { v -> it.scale(v / 100) }
        Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Name(s.prop(Prop.POSITION)) { edits.once(it.move(0.0, 0.0)) }
            Row(Modifier.weight(0.66f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Spot("X", it.x, it.pixels.first, it.ready, edits) { v -> it.move(v, null) }
                Spacer(Modifier.weight(0.05f))
                Spot("Y", it.y, it.pixels.second, it.ready, edits) { v -> it.move(null, v) }
            }
            KeyButton(mark)
        }
        SlideRow(n[24], it.turn, -180.0..180.0, edits, "°", 1, rest = 0.0, key = mark, enabled = it.ready, box = -3600.0..3600.0) { v -> it.turn(v) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            Glyph(s.prop(Prop.QUARTER), enabled = it.ready, onClick = { edits.once(it.turn(if (it.moving) it.turn + 90 else Place.wrap(it.turn + 90))) }) { c -> quarter(c) }
            Glyph(s.prop(Prop.FLIP_X), it.place.flipX, onClick = { edits.once(it.flip(true)) }) { c -> arrows(c, true) }
            Glyph(s.prop(Prop.FLIP_Y), it.place.flipY, onClick = { edits.once(it.flip(false)) }) { c -> arrows(c, false) }
        }
        AnchorRow()
        Rule()
        Head(s.opacity.replace('\n', ' '))
        SlideRow(s.opacity.replace('\n', ' '), it.opacity * 100, 0.0..100.0, edits, "%", rest = 100.0, key = mark, enabled = it.ready) { v -> it.opacity(v / 100) }
        if (it.over != null) BlendRow(it, edits)
        Rule()
        ToolChip(if (it.onKey) Icon.KeyframeOff else Icon.Keyframe, s.prop(if (it.onKey) Prop.DROP_KEY else Prop.ADD_KEY), if (it.inside) Ed.Text else Ed.Dim) { if (it.inside) edits.once(it.toggleKey()) }
    }
    if (!it.photo) {
        Rule()
        Head(s.prop(Prop.SOUND))
        SlideRow(s.volumeLabel.replace('\n', ' '), it.volume * 100, 0.0..Loudness.MAX * 100, edits, "%", rest = 100.0) { v -> it.sound(volume = v / 100) }
        val most = minOf(Loudness.MAX_FADE, round(it.duration * 5) / 10).coerceAtLeast(0.1)
        SlideRow(s.fadeIn, it.fadeIn, 0.0..most, edits, "s", 1) { v -> it.sound(fadeIn = v) }
        SlideRow(s.fadeOut, it.fadeOut, 0.0..most, edits, "s", 1) { v -> it.sound(fadeOut = v) }
        TuneRows(it.tune, if (it.over != null) 1 else 0, it.index, it.local, it.inside, edits)
    }
    Rule()
    Head(s.prop(Prop.STABLE))
    if (!it.photo) CheckRow(s.prop(Prop.STABLE_ROW), Remake.has(it.remade, Remake.STEADY), Ed.Accent) { run.remake(Remake.STEADY, Remake.STEADY) }
    if (it.clip != null) SlideRow(s.prop(Prop.RETOUCH), (it.adjust["retouch"] ?: 0.0) * 100, 0.0..100.0, edits, "%", rest = 0.0) { v -> it.adjust("retouch", v / 100) }
    Rule()
    Head(s.prop(Prop.MORE))
    MoreTools(it, run)
}

/** Jinki apni badi screen ya library hai. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreTools(it: Subject, run: DeskCommands) {
    val s = LocalEditorLabels.current
    @Composable
    fun tool(icon: Icon, name: String, onClick: () -> Unit) = ToolChip(icon, name, onClick = onClick)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tool(Icon.Crop, s.crop, run.crop)
        tool(Icon.NoBackground, s.removeBackground, run.background)
        tool(Icon.Replace, s.replace, run.replace)
        // laga hua ho to uska Inspector bhi khule
        val at = Picked(Part.EFFECT, if (it.over == null) it.index else -1, if (it.over != null) it.index else -1)
        tool(Icon.Sparkle, s.effects) { DeskLayout.open(Dock.EFFECTS); if (at.on(it.timeline)) run.pick(at) }
        if (at.copy(part = Part.PRESET).on(it.timeline)) tool(Icon.Palette, s.soonPro.substringBefore(',')) { DeskLayout.open(Dock.PRESETS); run.pick(at.copy(part = Part.PRESET)) }
        if (it.clip != null) tool(Icon.Join, s.transitions) { DeskLayout.open(Dock.TRANSITIONS); if (it.clip.transition.isNotEmpty()) run.pick(Picked(Part.TRANSITION, it.index)) }
        if (!it.photo) {
            tool(Icon.Extract, s.extractAudio, run.detach)
            tool(Icon.Cleanup, s.audioCleanup, run.cleanup)
            tool(Icon.VoiceFx, s.voiceEffects, run.voiceFx)
        }
    }
}

/** "X" / "Y": naam khinchne se bhi badalta hai. `v` frame ke hisse me, dikhta pixel me. */
@Composable
internal fun RowScope.Spot(name: String, v: Double, whole: Float, enabled: Boolean, edits: Edits, change: (Double) -> (Timeline) -> Timeline) {
    val now by rememberUpdatedState(v); val put by rememberUpdatedState(change); val on by rememberUpdatedState(enabled)
    Text("$name:", Modifier.pointerInput(Unit) {
        var at = 0.0
        detectHorizontalDragGestures({ if (on) edits.begin(); at = now }) { e, by -> e.consume(); if (on) { at += by.toDouble() / density / whole; edits.slide(put(at)) } }
    }, color = Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp)
    NumberBox(v * whole, -1.5 * whole..1.5 * whole, "px", Modifier.weight(1f)) { if (enabled) edits.once(change(it / whole)) }
}

internal fun DrawScope.arrows(c: Color, across: Boolean) {
    val w = 1.4.dp.toPx(); val a = size.width
    fun p(x: Float, y: Float) = if (across) Offset(x * a, y * a) else Offset(y * a, x * a)
    fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(c, p(x1, y1), p(x2, y2), w, StrokeCap.Round)
    l(.05f, .5f, .95f, .5f); l(.05f, .5f, .28f, .28f); l(.05f, .5f, .28f, .72f); l(.95f, .5f, .72f, .28f); l(.95f, .5f, .72f, .72f)
}

private fun DrawScope.quarter(c: Color) {
    val w = 1.4.dp.toPx(); val a = size.width
    drawArc(c, -200f, 230f, false, Offset(a * .12f, a * .16f), androidx.compose.ui.geometry.Size(a * .74f, a * .74f), style = Stroke(w, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(a * .98f, a * .42f); lineTo(a * .82f, a * .78f); lineTo(a * .62f, a * .48f); close() }, c)
}
