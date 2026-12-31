package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.editor.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.editor.EditClipboard
import org.droidhubworld.timeline.ui.editor.Work

/** Toolbar ke button jo karte hain; `EditorCore` deta hai. Jo chuna hai usi par (clip, overlay ya voiceover). */
internal class ToolRun(
    val delete: () -> Unit, val canDelete: Boolean, val duplicate: () -> Unit,
    val copy: () -> Unit, val paste: () -> Unit, val freeze: () -> Unit,
    val filters: () -> Unit, val effects: () -> Unit, val adjust: (String) -> Unit, val opacity: () -> Unit, val animations: () -> Unit,
    val background: () -> Unit, val mask: () -> Unit, val transition: () -> Unit, val canJoin: Boolean,
    val volume: () -> Unit, val fade: () -> Unit, val work: (Work) -> Unit, val speed: () -> Unit, val steady: () -> Unit, val track: () -> Unit,
    val crop: () -> Unit, val rotate: () -> Unit, val replace: () -> Unit, val muted: Boolean, val mute: () -> Unit,
    /** (sirf titles?, nayi line?) */
    val text: (Boolean, Boolean) -> Unit,
    /** Clip <-> overlay. */
    val swap: () -> Unit,
    /** Effects ki patti par naya. */
    val addFx: () -> Unit,
    val collage: () -> Unit,
    /** Draw tool; true = chuni drawing dobara badlo. */
    val draw: (Boolean) -> Unit,
    val pro: (Int, Int) -> Unit, val audio: (Int, Int) -> Unit, val layers: (Int, Int) -> Unit,
)

/** Itne tool ek nazar me: aakhri aadha kata dikhe, taaki pata chale ki patti khisakti hai. */
private const val SHOWN = 5.5f

/**
 * Chuni cheez ki ek hi khuli patti: koi samooh nahi, har tool seedhe; sabse zyada kaam wale pehle, Pro wale aakhir me.
 * `scroll` har chuni cheez ka apna (`EditorCore`): doosri chunte hi patti shuru se. Split player bar me ✂ hai.
 */
@Composable
private fun PickedToolbar(scroll: ScrollState, onCollapse: () -> Unit, tools: @Composable RowScope.() -> Unit) =
    CompositionLocalProvider(LocalToolbarScroll provides scroll) { MobileToolbar(onCollapse, fit = SHOWN, tools = tools) }

/** Main track ki clip (`photo` = tasveer: aawaz aur raftaar wale tool nahi). */
@Composable
internal fun ClipToolbar(scroll: ScrollState, run: ToolRun, photo: Boolean, onCollapse: () -> Unit) = PickedToolbar(scroll, onCollapse) {
    val s = LocalEditorLabels.current
    val look = s.soonClip.split(',')
    val more = s.prop(Prop.MO_TABS).split(',')
    MobileTool(Icon.Trash, s.delete, run.canDelete, onClick = run.delete)
    if (!photo) MobileTool(Icon.Gauge, s.speedLabel, onClick = run.speed)
    if (!photo) MobileTool(Icon.Speaker, s.volumeLabel, onClick = run.volume)
    MobileTool(Icon.Motion, s.animation, onClick = run.animations)
    MobileTool(Icon.Sparkle, s.effects, onClick = run.effects)
    MobileTool(Icon.Filters, s.filterLabel, onClick = run.filters)
    MobileTool(Icon.Tune, s.adjust) { run.adjust("") }
    MobileTool(Icon.Mask, s.maskTitle, onClick = run.mask)
    MobileTool(Icon.Opacity, s.opacity, onClick = run.opacity)
    MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { run.pro(PRO_KEYS, 0) }
    if (!photo) MobileTool(Icon.Join, s.transitions, run.canJoin, onClick = run.transition)
    ToolDivider()
    MobileTool(Icon.Pip, s.prop(Prop.TO_OVERLAY), onClick = run.swap)
    MobileTool(Icon.Crop, s.crop, onClick = run.crop)
    MobileTool(Icon.Rotate, s.rotate, onClick = run.rotate)
    MobileTool(Icon.Replace, s.replace, onClick = run.replace)
    MobileTool(Icon.NoBackground, s.removeBackground, onClick = run.background)
    MobileTool(Icon.Titles, s.titles) { run.text(true, false) }
    if (!photo) MobileTool(Icon.Reverse, s.reverse) { run.work(Work.REVERSE) }
    MobileTool(Icon.Copy, s.duplicate, onClick = run.duplicate)
    ClipboardTools(if (photo) null else run.freeze, run.copy, run.paste)
    if (!photo) MobileTool(Icon.Rearrange, s.rearrange) { run.work(Work.ORDER) }
    if (!photo) { ToolDivider(); SoundFixes(run) }
    ToolDivider()
    MobileTool(Icon.Palette, more[MORE_PRESETS]) { run.pro(PRO_MORE, MORE_PRESETS) }
    MobileTool(Icon.User, look[1]) { run.adjust("retouch") }
    if (!photo) MobileTool(Icon.Wave, look[2]) { run.adjust("motionBlur") }
    if (!photo) MobileTool(Icon.Camera, look[0], onClick = run.steady)
    ProMark()
    MobileTool(Icon.Curve, s.prop(Prop.MO_CURVES)) { run.pro(PRO_MORE, MORE_CURVES) }
    MobileTool(Icon.Flag, more[MORE_MARKERS]) { run.pro(PRO_MORE, MORE_MARKERS) }
    if (!photo) MobileTool(Icon.Film, more[MORE_SCENES]) { run.pro(PRO_MORE, MORE_SCENES) }
    MobileTool(Icon.Fit, s.prop(Prop.MO_REFRAME)) { run.pro(PRO_RATIO, 0) }
    MobileTool(Icon.Monitor, more[MORE_SCOPES]) { run.pro(PRO_MORE, MORE_SCOPES) }
}

/** Overlay ya sticker. Aawaz / raftaar wale tool sirf video overlay par. */
@Composable
internal fun OverlayToolbar(scroll: ScrollState, run: ToolRun, sticker: Boolean, video: Boolean, drawing: Boolean = false, onCollapse: () -> Unit) = PickedToolbar(scroll, onCollapse) {
    val s = LocalEditorLabels.current
    val look = s.soonClip.split(',')
    val more = s.prop(Prop.MO_TABS).split(',')
    val names = s.prop(if (sticker) Prop.LY_ST_TABS else Prop.LY_OV_TABS).split(',')
    val kind = if (sticker) LAYER_STICKER else LAYER_OVERLAY
    MobileTool(Icon.Trash, s.delete, run.canDelete, onClick = run.delete)
    if (drawing) MobileTool(Icon.Pencil, s.prop(Prop.DRAW_NAMES).split(',')[7]) { run.draw(true) }
    MobileTool(Icon.Fit, names[if (sticker) ST_TRANSFORM else OV_TRANSFORM - 1]) { run.layers(kind, if (sticker) ST_TRANSFORM else OV_TRANSFORM) }
    if (video) MobileTool(Icon.Gauge, s.speedLabel, onClick = run.speed)
    if (video) MobileTool(Icon.Speaker, s.volumeLabel, onClick = run.volume)
    MobileTool(Icon.Motion, s.animation, onClick = run.animations)
    MobileTool(Icon.Mask, s.maskTitle, onClick = run.mask)
    MobileTool(Icon.Opacity, s.opacity) { run.layers(kind, if (sticker) ST_OPACITY else OV_OPACITY) }
    MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { run.pro(PRO_KEYS, 0) }
    MobileTool(Icon.Sparkle, s.effects, onClick = run.effects)
    MobileTool(Icon.Filters, s.filterLabel, onClick = run.filters)
    MobileTool(Icon.Tune, s.adjust) { run.adjust("") }
    if (!sticker) {
        MobileTool(Icon.NoBackground, s.removeBackground, onClick = run.background)
        MobileTool(Icon.Screen, names[OV_CHROMA - 1]) { run.layers(kind, OV_CHROMA) }
    }
    MobileTool(Icon.Join, s.prop(Prop.LY_OV_TABS).split(',')[OV_BLEND - 1]) { run.layers(kind, if (sticker) ST_BLEND else OV_BLEND) }
    ToolDivider()
    if (!sticker) MobileTool(Icon.Film, s.prop(Prop.TO_MAIN), onClick = run.swap)
    MobileTool(Icon.Sort, s.prop(Prop.ARRANGE)) { run.pro(PRO_LAYERS, 0) }
    if (!sticker) MobileTool(Icon.Crop, s.crop, onClick = run.crop)
    if (sticker) MobileTool(Icon.Replace, s.replace, onClick = run.replace)
    else MobileTool(Icon.Replace, names[OV_REPLACE - 1]) { run.layers(kind, OV_REPLACE) }
    if (sticker) MobileTool(Icon.Sticker, names[ST_ADD]) { run.layers(kind, ST_ADD) }
    if (video) MobileTool(Icon.Reverse, s.reverse) { run.work(Work.REVERSE) }
    MobileTool(Icon.Copy, s.duplicate, onClick = run.duplicate)
    ClipboardTools(if (video) run.freeze else null, run.copy, run.paste)
    if (video) { ToolDivider(); SoundFixes(run) }
    ToolDivider()
    MobileTool(Icon.Pin, look[3], onClick = run.track)
    MobileTool(Icon.Palette, more[MORE_PRESETS]) { run.pro(PRO_MORE, MORE_PRESETS) }
    MobileTool(Icon.User, look[1]) { run.adjust("retouch") }
    if (video) MobileTool(Icon.Wave, look[2]) { run.adjust("motionBlur") }
    if (video) MobileTool(Icon.Camera, look[0], onClick = run.steady)
    ProMark()
    MobileTool(Icon.Flag, more[MORE_MARKERS]) { run.pro(PRO_MORE, MORE_MARKERS) }
    MobileTool(Icon.Fit, s.prop(Prop.MO_REFRAME)) { run.pro(PRO_RATIO, 0) }
    MobileTool(Icon.Monitor, more[MORE_SCOPES]) { run.pro(PRO_MORE, MORE_SCOPES) }
}

/** Yahan se aage Pro wale tool: lakeer aur chhota naam. */
@Composable
private fun RowScope.ProMark() {
    ToolDivider()
    Text(LocalEditorLabels.current.prop(Prop.TOOL_GROUPS).substringAfterLast(','), Modifier.align(Alignment.CenterVertically).padding(end = 4.dp)
        .clip(RoundedCornerShape(6.dp)).background(Mo.Pick.copy(alpha = .16f)).padding(horizontal = 6.dp, vertical = 2.dp), color = Mo.Pick, fontSize = 10.sp, maxLines = 1)
}

@Composable
private fun RowScope.SoundFixes(run: ToolRun) {
    val s = LocalEditorLabels.current
    MobileTool(Icon.Cleanup, s.audioCleanup) { run.work(Work.CLEAN) }
    MobileTool(Icon.VoiceFx, s.voiceEffects) { run.work(Work.VOICE) }
    MobileTool(Icon.Extract, s.extractAudio) { run.work(Work.EXTRACT) }
}

/** Voiceover / awaaz; `take` = app me record ki hui (Enhance aur Speed sirf usi ke). */
@Composable
internal fun VoiceToolbar(scroll: ScrollState, run: ToolRun, take: Boolean, onCollapse: () -> Unit) = PickedToolbar(scroll, onCollapse) {
    val s = LocalEditorLabels.current
    val more = s.soonVoice.split(',')
    MobileTool(Icon.Trash, s.delete, onClick = run.delete)
    MobileTool(Icon.Speaker, s.volumeLabel, onClick = run.volume)
    MobileTool(if (run.muted) Icon.Speaker else Icon.Mute, if (run.muted) s.unmute else s.mute, onClick = run.mute)
    MobileTool(Icon.Motion, s.fade, onClick = run.fade)
    MobileTool(Icon.Cleanup, s.audioCleanup) { run.work(Work.CLEAN) }
    MobileTool(Icon.VoiceFx, s.voiceEffects) { run.work(Work.VOICE) }
    MobileTool(Icon.Magnet, s.prop(Prop.BT_TOOL)) { run.pro(PRO_BEATS, 0) }
    if (take) {
        MobileTool(Icon.Sparkle, more[0]) { run.audio(AUDIO_VOICEOVER, 1) }
        MobileTool(Icon.Gauge, more[1]) { run.audio(AUDIO_VOICEOVER, 3) }
    }
    ToolDivider()
    MobileTool(Icon.Copy, s.duplicate, onClick = run.duplicate)
    ClipboardTools(null, run.copy, run.paste)
    ToolDivider()
    MobileTool(Icon.Wave, more[3]) { run.pro(PRO_MORE, MORE_DUCK) }
    MobileTool(Icon.Note, s.soundTool) { run.audio(AUDIO_SOUND, 0) }
    MobileTool(Icon.Mic, s.voiceover) { run.audio(AUDIO_VOICEOVER, 0) }
}

/** Text mode ki patti: naya jodo; chuna ho to likhna, Style, Font, Template, Art, Animation (sab ek hi popup ke tab). */
@Composable
internal fun TextToolbar(scroll: ScrollState, desk: TextDesk, onCaptions: () -> Unit, onKeys: () -> Unit, onMask: () -> Unit, onTrack: () -> Unit, onSpeak: () -> Unit, onCollapse: () -> Unit) = PickedToolbar(scroll, onCollapse) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.TEXT_NAMES).split(',')
    MobileTool(Icon.Plus, s.addLabel()) { desk.openText() }
    if (desk.picked == null) return@PickedToolbar MobileTool(Icon.Captions, s.captions, onClick = onCaptions)
    MobileTool(Icon.Pencil, s.prop(Prop.TX_EDIT)) { desk.openTab(TAB_STYLE, type = true) }
    listOf(Icon.Palette, Icon.Letter, Icon.Titles, Icon.Sparkle, Icon.Motion).forEachIndexed { i, icon -> MobileTool(icon, names[i]) { desk.openTab(i) } }
    ToolDivider()
    MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE), onClick = onKeys)
    MobileTool(Icon.Mask, s.maskTitle, onClick = onMask)
    MobileTool(Icon.Join, s.prop(Prop.LY_OV_TABS).split(',')[OV_BLEND - 1]) { desk.part = PART_BLEND; desk.openTab(TAB_STYLE) }
    MobileTool(Icon.Speaker, s.prop(Prop.SPEAK_NAMES).substringBefore(','), onClick = onSpeak)
    MobileTool(Icon.Pin, s.soonClip.split(',')[3], onClick = onTrack)
    MobileTool(Icon.Sort, s.prop(Prop.TX_UNDER).split(',')[if (desk.under) 1 else 0], onClick = { desk.flipUnder() })
}

/** Effects mode ki patti: naya jodo; chuna ho to badlo, kitna gehra, aur kis par lage. */
@Composable
internal fun FxToolbar(scroll: ScrollState, run: ToolRun, picked: Boolean, /** Chuni patti filter / Adjust ki hai. */ look: Boolean, onLook: (Boolean) -> Unit, fx: org.droidhubworld.timeline.model.Fx?, onAdjust: () -> Unit, onObject: () -> Unit, /** null = koi overlay ya text nahi, kram ka matlab nahi. */ onArrange: (() -> Unit)?, onKeys: () -> Unit, onCollapse: () -> Unit) = PickedToolbar(scroll, onCollapse) {
    val s = LocalEditorLabels.current
    MobileTool(Icon.Plus, s.addLabel(), onClick = run.addFx)
    // kuchh na chuna ho: rang ki nayi patti
    if (!picked) { MobileTool(Icon.Filters, s.filterLabel) { onLook(false) }; MobileTool(Icon.Tune, s.adjust) { onLook(true) }; return@PickedToolbar }
    MobileTool(Icon.Keyframe, s.prop(Prop.FX_KEY_NAMES).substringBefore(','), onClick = onKeys)
    if (look) { MobileTool(Icon.Filters, s.filterLabel) { onLook(false) }; MobileTool(Icon.Tune, s.adjust) { onLook(true) }; MobileTool(Icon.Pip, s.prop(Prop.FX_OBJECT) + ": " + s.fxAim(fx), onClick = onObject); if (onArrange != null) MobileTool(Icon.Sort, s.prop(Prop.ARRANGE), onClick = onArrange); return@PickedToolbar }
    MobileTool(Icon.Replace, s.replace, picked, onClick = run.effects)
    MobileTool(Icon.Pip, s.prop(Prop.FX_OBJECT) + if (picked) ": " + s.fxAim(fx) else "", picked, onClick = onObject)
    if (onArrange != null) MobileTool(Icon.Sort, s.prop(Prop.ARRANGE), picked, onClick = onArrange)
    MobileTool(Icon.Tune, s.adjust, picked, onClick = onAdjust)
}
private fun EditorLabels.addLabel() = prop(Prop.FX_ADD)

/** Chune effect ya text ke liye timeline par tairti chhoti patti: kram, baayan kaato, do tukde, daayan kaato, copy, hatao. */
@Composable
internal fun FxStrip(cut: Boolean, order: Boolean, onOrder: () -> Unit, onLeft: () -> Unit, onSplit: () -> Unit, onRight: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) =
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xF226262E)).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconBtn(Icon.Sort, onOrder, order, size = 19.dp, tint = Mo.Text)
        Box(Modifier.width(1.dp).height(18.dp).background(Mo.Dim.copy(alpha = .5f)))
        IconBtn(Icon.Prev, onLeft, cut, size = 17.dp, tint = Mo.Text)
        IconBtn(Icon.Cut, onSplit, cut, size = 19.dp, tint = Mo.Text)
        IconBtn(Icon.Next, onRight, cut, size = 17.dp, tint = Mo.Text)
        Box(Modifier.width(1.dp).height(18.dp).background(Mo.Dim.copy(alpha = .5f)))
        IconBtn(Icon.Copy, onCopy, size = 19.dp, tint = Mo.Text)
        IconBtn(Icon.Trash, onDelete, size = 19.dp, tint = Mo.Text)
    }

/** Kuch chuna na ho: poore project ke tool. */
@Composable
internal fun MainToolbar(run: ToolRun, some: Boolean) = MobileToolbar(null, fit = 8f) {
    val s = LocalEditorLabels.current
    MobileTool(Icon.Letter, s.textTool, some) { run.text(false, true) }
    MobileTool(Icon.Note, s.soundTool) { run.audio(AUDIO_SOUND, 0) }
    MobileTool(Icon.Pip, s.overlay, some) { run.layers(LAYER_OVERLAY, 0) }
    MobileTool(Icon.Pattern, s.prop(Prop.COLLAGE_NAMES).substringBefore(','), onClick = run.collage)
    MobileTool(Icon.Sticker, s.sticker, some) { run.layers(LAYER_STICKER, ST_ADD) }
    MobileTool(Icon.Pencil, s.prop(Prop.DRAW_NAMES).substringBefore(','), some) { run.draw(false) }
    MobileTool(Icon.Sparkle, s.effects, some, onClick = run.addFx)
    MobileTool(Icon.Captions, s.captions, some) { run.pro(PRO_CAPTIONS, 0) }
    MobileTool(Icon.Mic, s.voiceover, some) { run.audio(AUDIO_VOICEOVER, 0) }
    MobileTool(Icon.Backdrop, s.prop(Prop.BK_SHORT), some) { run.pro(PRO_BACK, 0) }
    MobileTool(Icon.Crop, s.prop(Prop.PHONE_RATIO), some) { run.pro(PRO_RATIO, 0) }
    MobileTool(Icon.AddTrack, s.prop(Prop.TK_TOOL), some) { run.pro(PRO_TRACKS, 0) }
    MobileTool(Icon.Magnet, s.prop(Prop.BT_TOOL), some) { run.pro(PRO_BEATS, 0) }
    ToolDivider()
    MobileTool(Icon.More, s.prop(Prop.MO_TITLE), some) { run.pro(PRO_MORE, 0) }
}

/** Freeze frame, Copy, Paste. `freeze` null = us cheez me rukne wala kuch nahi. */
@Composable
private fun RowScope.ClipboardTools(freeze: (() -> Unit)?, copy: () -> Unit, paste: () -> Unit) {
    val s = LocalEditorLabels.current
    val n = s.menuItems.split(',')
    if (freeze != null) MobileTool(Icon.Pause, s.word(Word.FREEZE), onClick = freeze)
    MobileTool(Icon.Save, n[11], onClick = copy)
    MobileTool(Icon.Folder, n[12], !EditClipboard.isEmpty, onClick = paste)
}
