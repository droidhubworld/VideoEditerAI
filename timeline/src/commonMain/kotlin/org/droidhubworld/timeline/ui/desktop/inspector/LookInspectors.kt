package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.round

/** Bade naam wali patti: kya laga hai. */
@Composable
private fun NameBar(name: String) = Text(name, Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).padding(horizontal = 10.dp, vertical = 7.dp), color = Ed.Text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)

private fun Subject.rest(id: String, on: Boolean) = put({ it.copy(rest = Rest.set(it.rest, id, !on)) }, { it.copy(rest = Rest.set(it.rest, id, !on)) })
private val Subject.resting get() = over?.rest ?: clip?.rest.orEmpty()

private fun subject(state: DeskState, at: Picked) = Subject(state.timeline, at.clip, at.overlay, state.time, null)

/** Is hisse ka apna ON | OFF. */
@Composable
private fun RestSwitch(it: Subject, id: String, edits: Edits) = Tip(LocalEditorLabels.current.prop(Prop.ON_HINT)) { OnOff(id !in it.resting) { on -> edits.once(it.rest(id, on)) } }

@Composable
private fun Subject.slider(id: String, name: String, edits: Edits) = SlideRow(name, (adjust[id] ?: 0.0) * 100, if (id in Adjust.ONE_SIDED) 0.0..100.0 else -100.0..100.0, edits, rest = 0.0) { v -> adjust(id, v / 100) }

/** Clip / overlay par laga video effect. */
@Composable
internal fun EffectInspector(state: DeskState, run: DeskCommands, at: Picked) {
    val s = LocalEditorLabels.current
    val it = subject(state, at)
    val edits = rememberEdits(state, run, at)
    fun name(id: String) = s.adjustNames[Adjust.IDS.indexOf(id)]
    val id = it.over?.motion ?: it.clip?.motion.orEmpty()
    val strength = it.over?.strength ?: it.clip?.strength ?: 1.0
    val reset = { edits.once(it.put({ c -> c.copy(strength = 1.0, rest = Rest.set(c.rest, Rest.EFFECT, false)) }, { o -> o.copy(strength = 1.0, rest = Rest.set(o.rest, Rest.EFFECT, false)) })) }
    DeskInspector(s.prop(Prop.EFFECT_TITLE), run.deselect, reset, emptyList(), { RestSwitch(it, Rest.EFFECT, edits) }) {
        key(at) { DeskBody {
            NameBar(s.effectName(id))
            Shade(Rest.EFFECT in it.resting) {
                SlideRow(s.intensity, strength * 100, 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent) { v -> it.put({ c -> c.copy(strength = v / 100) }, { o -> o.copy(strength = v / 100) }) }
            }
            if (it.over == null) listOf("softness", "glow", "grain").forEach { id -> it.slider(id, name(id), edits) }
            Rule()
            // ye clip ke apne rang hain: effect band karne par bhi rehte hain
            Head(s.prop(Prop.LIGHT))
            it.slider("warmth", name("warmth"), edits)
            if (it.over == null) it.slider("vignette", name("vignette"), edits)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Name(s.prop(Prop.TINT))
                PickBox(s.filterNames.getOrElse(Filters.IDS.indexOf(it.filter).coerceAtLeast(0)) { "" }, Filters.IDS.mapIndexed { i, f -> MenuEntry(s.filterNames.getOrElse(i) { f }, checked = f == it.filter) { edits.once(it.filter(f)) } }, Modifier.weight(0.66f))
            }
        } }
        Foot(s.prop(Prop.DELETE_EFFECT), reset, run)
    }
}

/** Har effect ka naam; body effects ke naam library ki soochi se. */
internal fun EditorLabels.effectName(id: String) = org.droidhubworld.timeline.model.Pro.name(id) ?: Effects.body(id).takeIf { it > 0 }?.let { shelf(Shelf.B_GLOW, Effects.BODY.size)[it - 1] } ?: Effects.MORE.indexOf(id).takeIf { it >= 0 }?.let { prop(Prop.FX_NAMES).split(',').getOrNull(it) } ?: effectNames.getOrNull(Effects.IDS.indexOf(id)) ?: motionName(id)
internal fun EditorLabels.transitionName(id: String) = org.droidhubworld.timeline.ui.mobile.joinName(this, id)

/** Preset ka naam (`Clip.preset`), ya purane project me sirf filter ka. */
internal fun EditorLabels.presetName(mark: String, filter: String): String {
    val key = PresetMark.key(mark)
    fun filterName(id: String) = filterNames.getOrElse(Filters.IDS.indexOf(id)) { id }
    if (key.isEmpty()) return if (filter.isEmpty()) "" else filterName(filter)
    if (key.startsWith("my:")) return key.removePrefix("my:")
    if (key.startsWith("filter:")) return filterName(key.removePrefix("filter:"))
    val id = key.removePrefix("preset:")
    val color = Presets.COLOR.indexOfFirst { it.id == id }; val bundle = Presets.BUNDLES.indexOfFirst { it.id == id }
    return if (color >= 0) shelf(Shelf.P_CINEMATIC, 4)[color] else if (bundle >= 0) shelf(Shelf.P_RETRO, 3)[bundle] else id
}

/** Do clip ke beech ka transition. */
@Composable
internal fun TransitionInspector(state: DeskState, run: DeskCommands, at: Picked) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val clip = timeline.clips[at.clip]
    val edits = rememberEdits(state, run, at)
    fun same(c: Clip) = c.transition == clip.transition && c.transitionSeconds == clip.transitionSeconds && c.ease == clip.ease && c.transitionAt == clip.transitionAt && Rest.TRANSITION in c.rest == Rest.TRANSITION in clip.rest
    // nishaan lage rehne tak har badlav sab jodon par
    var all by remember(at, clip.transition) { mutableStateOf(clip.transition.isNotEmpty() && timeline.clips.size > 2 && timeline.clips.drop(1).all(::same)) }
    fun put(change: (Clip) -> Clip): (Timeline) -> Timeline = { t ->
        val next = t.clips.getOrNull(at.clip)?.let(change)
        if (next == null) t else t.copy(clips = t.clips.mapIndexed { i, c -> if (i == at.clip) next else if (all && i > 0) c.copy(transition = next.transition, transitionSeconds = next.transitionSeconds, ease = next.ease, transitionAt = next.transitionAt, rest = Rest.set(c.rest, Rest.TRANSITION, Rest.TRANSITION in next.rest)) else c })
    }
    val empty = clip.transition.isEmpty()
    val on = Rest.TRANSITION !in clip.rest
    fun play() { val (from, till) = Transitions.window(timeline, at.clip, .4); run.replay(from, till - .02) }
    val reset = { edits.once(put { it.copy(transitionSeconds = Transitions.SECONDS, ease = "", transitionAt = "", rest = Rest.set(it.rest, Rest.TRANSITION, false)) }) }
    DeskInspector(s.prop(Prop.TRANSITION_TITLE), run.deselect, if (empty) null else reset, emptyList(), { if (!empty) Tip(s.prop(Prop.ON_HINT)) { OnOff(on) { v -> edits.once(put { it.copy(rest = Rest.set(it.rest, Rest.TRANSITION, !v)) }) } } }) {
        key(at) { DeskBody {
            if (empty) { Note(s.prop(Prop.PICK_TRANSITION)); return@DeskBody }
            NameBar(s.transitionName(clip.transition))
            Shade(!on) {
                SlideRow(s.prop(Prop.LENGTH), clip.transitionSeconds, Transitions.MIN_SECONDS..Transitions.MAX_SECONDS, edits, "s", 1, rest = Transitions.SECONDS, color = Ed.Accent) { v -> put { it.copy(transitionSeconds = v) } }
                val real = Transitions.seconds(timeline.clips, at.clip)
                if (real > 0 && real < clip.transitionSeconds - .05) Note(s.prop(Prop.SHORT_CLIP) + " ${plain(real, 1)}s")
                Head(s.prop(Prop.CUT_ALIGN))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("start" to Prop.CUT_START, "" to Prop.CUT_CENTER, "end" to Prop.CUT_END).forEach { (at, w) ->
                        Pick(s.prop(w), clip.transitionAt == at, Modifier.weight(1f)) { edits.once(put { it.copy(transitionAt = at) }); play() }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Name(s.prop(Prop.EASE_CURVE))
                    val names = s.prop(Prop.LINEAR, 4)
                    PickBox(names[Transitions.EASES.indexOf(clip.ease).coerceAtLeast(0)], Transitions.EASES.mapIndexed { i, id -> MenuEntry(names[i], checked = id == clip.ease) { edits.once(put { it.copy(ease = id) }); play() } }, Modifier.weight(0.66f))
                }
                if (timeline.clips.size > 2) CheckRow(s.prop(Prop.ALL_CUTS), all) { v -> all = v; if (v) edits.once(put { it }) }
                ToolChip(Icon.Play, s.word(Word.PLAY)) { play() }
            }
        } }
        if (!empty) Foot(s.prop(Prop.DELETE_TRANSITION), reset, run)
    }
}

/** Preset (rang ka roop): kitna, aur uske upar apne sudhaar. */
@Composable
internal fun PresetInspector(host: TimelineHost, state: DeskState, run: DeskCommands, at: Picked) {
    val s = LocalEditorLabels.current
    val it = subject(state, at)
    val edits = rememberEdits(state, run, at)
    // purane project me sirf filter ho sakta hai
    val mark = (it.over?.preset ?: it.clip?.preset.orEmpty()).ifEmpty { "filter:${it.filter}" }
    val key = PresetMark.key(mark)
    val preset = remember(key) { PresetMark.find(key, Presets.decode(host.recall("presets").orEmpty())) }
    fun name(id: String) = s.adjustNames[Adjust.IDS.indexOf(id)]
    val reset = {
        edits.once(if (preset == null) it.rest(Rest.PRESET, true) else it.put({ c -> PresetMark.put(c, preset, key).let { n -> if (key.startsWith("filter:")) n.copy(adjust = n.adjust - TONES) else n } },
            { o -> PresetMark.put(o, preset, key).let { n -> if (key.startsWith("filter:")) n.copy(adjust = n.adjust - TONES) else n } }))
    }
    DeskInspector(s.prop(Prop.PRESET_TITLE), run.deselect, reset, emptyList(), { RestSwitch(it, Rest.PRESET, edits) }) {
        key(at) { DeskBody {
            NameBar(s.presetName(mark, it.filter))
            Shade(Rest.PRESET in it.resting) {
                if (preset != null) SlideRow(s.intensity, PresetMark.level(mark) * 100, 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent) { v ->
                    it.put({ c -> PresetMark.level(c.copy(preset = c.preset.ifEmpty { mark }), preset, v / 100) }, { o -> PresetMark.level(o.copy(preset = o.preset.ifEmpty { mark }), preset, v / 100) })
                }
                it.slider("brightness", s.prop(Prop.EXPOSURE), edits)
                it.slider("contrast", name("contrast"), edits)
                it.slider("saturation", name("saturation"), edits)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Name(s.prop(Prop.COLOR_SPACE))
                    val now = Filters.space(it.over?.adjust ?: it.clip?.adjust.orEmpty())
                    PickBox(Filters.SPACE_NAMES[now], Filters.SPACE_NAMES.mapIndexed { n, space ->
                        MenuEntry(space, checked = n == now) { edits.once(it.put({ c -> c.copy(adjust = Filters.spaced(c.adjust, n)) }, { o -> o.copy(adjust = Filters.spaced(o.adjust, n)) })) }
                    }, Modifier.weight(0.66f))
                }
                CheckRow(s.prop(Prop.KEEP_TONE), PresetMark.keeps(it.over?.under ?: it.clip?.under.orEmpty())) { on ->
                    val own = preset ?: Preset("")
                    edits.once(it.put({ c -> PresetMark.keep(c, own, on) }, { o -> PresetMark.keep(o, own, on) }))
                }
                if (it.over == null) OutlineButton(s.prop(Prop.OPEN_WHEELS), icon = Icon.Palette) { run.tracks.select(at.clip); DeskLayout.color = 2; DeskLayout.open(Inspect.ADJUST) }
            }
        } }
        Foot(s.prop(Prop.REMOVE_PRESET), reset, run)
    }
}
private val TONES = setOf("brightness", "contrast", "saturation")
