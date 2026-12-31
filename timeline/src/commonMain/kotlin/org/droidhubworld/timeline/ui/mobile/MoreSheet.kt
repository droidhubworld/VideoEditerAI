package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.DeskBody
import org.droidhubworld.timeline.ui.desktop.RenameDialog
import org.droidhubworld.timeline.ui.desktop.inspector.*
import org.droidhubworld.timeline.ui.desktop.library.PresetSample

// "More tools" ke tab, `Prop.MO_TABS` ke kram me
internal const val MORE_PRESETS = 0
internal const val MORE_CURVES = 1
internal const val MORE_MARKERS = 3
internal const val MORE_DUCK = 4
internal const val MORE_SCENES = 5
internal const val MORE_SCOPES = 7
private val TOOLS = listOf(null, null, null, ProTool.MARKERS, ProTool.DUCKING, ProTool.SCENES, ProTool.MIXER, ProTool.SCOPES, ProTool.TEXT_EDIT, ProTool.NESTED, ProTool.MULTICAM)

/** Desktop ke panne phone par: ungli ke liye thode bade. */
private const val FINGER = 1.2f

/** Phone ke Presets, rang ke curves / pahiye aur Pro tools ek sheet me; andar ke panne desktop wale hi hain. */
@Composable
internal fun PhoneMoreSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val edits = remember(desk.base) { Edits({ now.history }, { now.commit(desk, it.present) }) }
    val timeline = link.history.present
    val clip = link.aim?.takeIf { it.first == 0 }?.second ?: -1
    val head = LocalLookHead.current   // Filters ke saath ek popup: sirf Presets
    ToolSheet(s.prop(Prop.MO_TITLE), { if (head != null) now.lookOut(false) else now.cancel(desk) }, { if (head != null) now.lookOut(true) else desk.close() }, head = head) {
        // Video scopes Pro samooh ka tool hai: is aam soochi me sirf tab jab wahin se khola ho
        val names = s.prop(Prop.MO_TABS).split(',')
        val shown = remember { names.indices.filter { it != MORE_SCOPES || desk.tab == MORE_SCOPES } }
        if (head == null) SheetChips(shown.map { names[it] }, shown.indexOf(desk.tab)) { desk.tab = shown[it] }
        if (desk.tab == MORE_PRESETS) PresetPane(desk, link)
        else CompositionLocalProvider(LocalDensity provides LocalDensity.current.let { Density(it.density * FINGER, it.fontScale) }) {
            key(desk.tab) {
                DeskBody {
                    val tool = TOOLS[desk.tab]
                    if (tool != null) ProBody(tool, ProSeat(link.host, timeline, link.time, clip, { now.history.present }, { now.host.message(it) }, { now.soon() }, { now.onSeek(it) }, null, jobs = now.jobs), edits)
                    else if (clip !in timeline.clips.indices) Note(s.prop(Prop.MAIN_ONLY))
                    else Subject(timeline, clip, -1, link.time, null).let { if (desk.tab == MORE_CURVES) CurveEditor(it, edits, 2.2f) else Wheels(it, edits) }
                }
            }
        }
    }
}

/** Apne aur app ke preset, chuni cheez ki tasveer par; neeche kitna lage. */
@Composable
private fun ColumnScope.PresetPane(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val host = link.host
    val now by rememberUpdatedState(link)
    val t = link.history.present
    val over = link.aim?.takeIf { it.first == 1 }?.let { t.overlays.getOrNull(it.second) }
    val clip = link.aim?.takeIf { it.first == 0 }?.let { t.clips.getOrNull(it.second) }
    var mine by remember { mutableStateOf(Presets.decode(host.recall("presets").orEmpty())) }
    var naming by remember { mutableStateOf(false) }
    val picture = if (over != null) rememberOverlayPicture(host, t, over.source) else rememberFrame(host, clip?.let { host.resolve(t, it.source) }, clip?.start ?: 0.0)
    fun put(clip: (Clip) -> Clip, over: (Overlay) -> Overlay) = now.history.present.let { was ->
        val (kind, at) = now.aim ?: return@let was
        if (kind == 1) was.copy(overlays = was.overlays.mapIndexed { i, o -> if (i == at) over(o) else o }) else was.clips.getOrNull(at)?.let { TimelineModel.update(was, at, clip(it)) } ?: was
    }
    val names = s.shelf(Shelf.P_CINEMATIC, 4) + s.shelf(Shelf.P_RETRO, 2)
    val all = Presets.PHONE.map { it to it.name } + (Presets.COLOR + Presets.BUNDLES).mapIndexed { i, p -> p to names[i] } + mine.map { it to it.name }
    val mark = over?.preset ?: clip?.preset.orEmpty()
    val on = PresetMark.key(mark)
    // apna preset sehejna: sabse upar, khiskaye bina dikhe
    if (over != null || clip != null) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.End) { SheetPill("＋ " + s.shelf(Shelf.SAVE_PRESET), { naming = true }) }
    SheetGrid(listOf(null) + all, Modifier.weight(1f)) { one, cell ->
        if (one == null) SheetTile(s.filterNames[0], on.isEmpty(), { now.step(desk, put(PresetMark::strip, PresetMark::strip)) }, cell) { NoneMark() }
        else SheetTile(one.second, on == one.first.key, { now.step(desk, put({ PresetMark.put(it, one.first, one.first.key) }, { PresetMark.put(it, one.first, one.first.key) })) }, cell) { PresetSample(picture, one.first) }
    }
    val preset = PresetMark.find(on, mine)
    val level = PresetMark.level(mark)
    SheetAmount(s.intensity, "${(level * 100).toInt()}%", level.toFloat(), { v -> if (preset != null) now.commit(desk, put({ PresetMark.level(it, preset, v.toDouble()) }, { PresetMark.level(it, preset, v.toDouble()) })) }, enabled = preset != null)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val keeps = PresetMark.keeps(over?.under ?: clip?.under.orEmpty())
        val own = preset ?: Preset("")
        SheetPill(s.prop(Prop.KEEP_TONE), { now.step(desk, put({ PresetMark.keep(it, own, !keeps) }, { PresetMark.keep(it, own, !keeps) })) }, on = keeps)
        val space = Filters.space(over?.adjust ?: clip?.adjust.orEmpty())
        val next = (space + 1) % Filters.SPACE_NAMES.size   // har dabane par agla
        SheetPill("${s.prop(Prop.COLOR_SPACE)}: ${Filters.SPACE_NAMES[space]}", { now.step(desk, put({ it.copy(adjust = Filters.spaced(it.adjust, next)) }, { it.copy(adjust = Filters.spaced(it.adjust, next)) })) })
    }
    if (naming) NameDialog(s.shelf(Shelf.PRESET_NAME), "", { name ->
        val made = over?.let { Presets.of(name, it) } ?: clip?.let { Presets.of(name, it) }
        if (name.isNotBlank() && made != null) { mine = mine.filter { it.name != name } + made; host.keep("presets", Presets.encode(mine)); host.message(s.shelf(Shelf.PRESET_SAVED)) }
    }) { naming = false }
}
