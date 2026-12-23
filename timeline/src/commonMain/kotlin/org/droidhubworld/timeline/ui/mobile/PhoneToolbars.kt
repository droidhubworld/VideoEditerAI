package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.editor.EditClipboard
import org.droidhubworld.timeline.ui.editor.Work

/** Chuni cheez ke tool ke paanch samooh; kram wahi jo `Prop.TOOL_GROUPS` ke naamon ka. */
internal enum class ToolGroup(val icon: Icon) { EDIT(Icon.Scissors), LOOK(Icon.Palette), SOUND(Icon.Speaker), MOTION(Icon.Motion), PRO(Icon.Sliders) }

/** Khula samooh. Kisi doosri kism ki cheez chuno (ya chunav hatao) to phir se paanchon samooh. */
@Stable
internal class ToolShelf {
    var group by mutableStateOf<ToolGroup?>(null)
    private val scrolls = HashMap<ToolGroup?, ScrollState>()
    fun scroll(of: ToolGroup?) = scrolls.getOrPut(of) { ScrollState(0) }
    fun reset() { group = null; scrolls.clear() }
}

/** Toolbar ke button jo karte hain; `EditorCore` deta hai. Jo chuna hai usi par (clip, overlay ya voiceover). */
internal class ToolRun(
    val split: () -> Unit, val canSplit: Boolean, val delete: () -> Unit, val canDelete: Boolean, val duplicate: () -> Unit,
    val copy: () -> Unit, val paste: () -> Unit, val freeze: () -> Unit,
    val filters: () -> Unit, val effects: () -> Unit, val adjust: (String) -> Unit, val opacity: () -> Unit, val animations: () -> Unit,
    val background: () -> Unit, val mask: () -> Unit, val transition: () -> Unit, val canJoin: Boolean,
    val volume: () -> Unit, val work: (Work) -> Unit, val speed: () -> Unit, val steady: () -> Unit, val track: () -> Unit,
    val crop: () -> Unit, val rotate: () -> Unit, val replace: () -> Unit, val muted: Boolean, val mute: () -> Unit,
    /** (sirf titles?, nayi line?) */
    val text: (Boolean, Boolean) -> Unit,
    val pro: (Int, Int) -> Unit, val audio: (Int, Int) -> Unit, val layers: (Int, Int) -> Unit,
)

/** Bahar sirf Split aur Delete, phir samoohon ke button; samooh dabao to usi patti me uske tool, ‹ se wapas. */
@Composable
private fun GroupedToolbar(shelf: ToolShelf, run: ToolRun, groups: List<ToolGroup>, onCollapse: () -> Unit, tools: @Composable RowScope.(ToolGroup) -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.TOOL_GROUPS).split(',')
    val open = shelf.group?.takeIf { it in groups }
    key(open) {
        CompositionLocalProvider(LocalToolbarScroll provides shelf.scroll(open)) {
            if (open != null) MobileToolbar({ shelf.group = null }, back = true) { tools(open) }
            else MobileToolbar(onCollapse, fit = groups.size + 2) {
                MobileTool(Icon.Split, s.split, run.canSplit, onClick = run.split)
                MobileTool(Icon.Trash, s.delete, run.canDelete, onClick = run.delete)
                groups.forEach { g -> MobileTool(g.icon, names[g.ordinal], group = true) { shelf.group = g } }
            }
        }
    }
}

/** Main track ki clip (`photo` = tasveer: aawaz aur raftaar wale tool nahi). */
@Composable
internal fun ClipToolbar(shelf: ToolShelf, run: ToolRun, photo: Boolean, onCollapse: () -> Unit) {
    val s = LocalEditorLabels.current
    val look = s.soonClip.split(',')
    val more = s.prop(Prop.MO_TABS).split(',')
    GroupedToolbar(shelf, run, if (photo) ToolGroup.entries - ToolGroup.SOUND else ToolGroup.entries, onCollapse) { group ->
        when (group) {
            ToolGroup.EDIT -> {
                if (!photo) MobileTool(Icon.Gauge, s.speedLabel, onClick = run.speed)
                MobileTool(Icon.Crop, s.crop, onClick = run.crop)
                MobileTool(Icon.Rotate, s.rotate, onClick = run.rotate)
                MobileTool(Icon.Replace, s.replace, onClick = run.replace)
                MobileTool(Icon.Copy, s.duplicate, onClick = run.duplicate)
                MobileTool(Icon.Titles, s.titles) { run.text(true, false) }
                if (!photo) MobileTool(Icon.Reverse, s.reverse) { run.work(Work.REVERSE) }
                if (!photo) MobileTool(Icon.Rearrange, s.rearrange) { run.work(Work.ORDER) }
                ClipboardTools(if (photo) null else run.freeze, run.copy, run.paste)
            }
            ToolGroup.LOOK -> {
                MobileTool(Icon.Filters, s.filterLabel, onClick = run.filters)
                MobileTool(Icon.Tune, s.adjust) { run.adjust("") }
                MobileTool(Icon.Sparkle, s.effects, onClick = run.effects)
                if (!photo) MobileTool(Icon.Join, s.transitions, run.canJoin, onClick = run.transition)
                MobileTool(Icon.Palette, more[MORE_PRESETS]) { run.pro(PRO_MORE, MORE_PRESETS) }
                MobileTool(Icon.User, look[1]) { run.adjust("retouch") }
                MobileTool(Icon.NoBackground, s.removeBackground, onClick = run.background)
                MobileTool(Icon.Opacity, s.opacity, onClick = run.opacity)
                MobileTool(Icon.Mask, s.maskTitle, onClick = run.mask)
            }
            ToolGroup.SOUND -> SoundTools(run)
            ToolGroup.MOTION -> {
                MobileTool(Icon.Motion, s.animation, onClick = run.animations)
                MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { run.pro(PRO_KEYS, 0) }
                if (!photo) MobileTool(Icon.Camera, look[0], onClick = run.steady)
                MobileTool(Icon.Wave, look[2]) { run.adjust("motionBlur") }
            }
            ToolGroup.PRO -> {
                MobileTool(Icon.Curve, s.prop(Prop.MO_CURVES)) { run.pro(PRO_MORE, MORE_CURVES) }
                MobileTool(Icon.Flag, more[MORE_MARKERS]) { run.pro(PRO_MORE, MORE_MARKERS) }
                if (!photo) MobileTool(Icon.Film, more[MORE_SCENES]) { run.pro(PRO_MORE, MORE_SCENES) }
                MobileTool(Icon.Crop, s.prop(Prop.MO_REFRAME)) { run.pro(PRO_RATIO, 0) }
            }
        }
    }
}

/** Overlay ya sticker. Aawaz / raftaar wale tool sirf video overlay par. */
@Composable
internal fun OverlayToolbar(shelf: ToolShelf, run: ToolRun, sticker: Boolean, video: Boolean, onCollapse: () -> Unit) {
    val s = LocalEditorLabels.current
    val look = s.soonClip.split(',')
    val names = s.prop(if (sticker) Prop.LY_ST_TABS else Prop.LY_OV_TABS).split(',')
    val kind = if (sticker) LAYER_STICKER else LAYER_OVERLAY
    GroupedToolbar(shelf, run, if (video) ToolGroup.entries else ToolGroup.entries - ToolGroup.SOUND, onCollapse) { group ->
        when (group) {
            ToolGroup.EDIT -> {
                if (video) MobileTool(Icon.Gauge, s.speedLabel, onClick = run.speed)
                MobileTool(Icon.Fit, names[if (sticker) ST_TRANSFORM else OV_TRANSFORM - 1]) { run.layers(kind, if (sticker) ST_TRANSFORM else OV_TRANSFORM) }
                if (!sticker) MobileTool(Icon.Crop, s.crop, onClick = run.crop)
                if (sticker) MobileTool(Icon.Replace, s.replace, onClick = run.replace)
                else MobileTool(Icon.Replace, names[OV_REPLACE - 1]) { run.layers(kind, OV_REPLACE) }
                if (sticker) MobileTool(Icon.Sticker, names[ST_ADD]) { run.layers(kind, ST_ADD) }
                MobileTool(Icon.Copy, s.duplicate, onClick = run.duplicate)
                if (video) MobileTool(Icon.Reverse, s.reverse) { run.work(Work.REVERSE) }
                ClipboardTools(if (video) run.freeze else null, run.copy, run.paste)
            }
            ToolGroup.LOOK -> {
                MobileTool(Icon.Filters, s.filterLabel, onClick = run.filters)
                MobileTool(Icon.Tune, s.adjust) { run.adjust("") }
                MobileTool(Icon.Sparkle, s.effects, onClick = run.effects)
                MobileTool(Icon.Palette, s.prop(Prop.MO_TABS).split(',')[MORE_PRESETS]) { run.pro(PRO_MORE, MORE_PRESETS) }
                MobileTool(Icon.User, look[1]) { run.adjust("retouch") }
                if (!sticker) {
                    MobileTool(Icon.NoBackground, s.removeBackground, onClick = run.background)
                    MobileTool(Icon.Screen, names[OV_CHROMA - 1]) { run.layers(kind, OV_CHROMA) }
                    MobileTool(Icon.Join, names[OV_BLEND - 1]) { run.layers(kind, OV_BLEND) }
                    MobileTool(Icon.Mask, names[OV_MASK - 1]) { run.layers(kind, OV_MASK) }
                }
                MobileTool(Icon.Opacity, s.opacity) { run.layers(kind, if (sticker) ST_OPACITY else OV_OPACITY) }
            }
            ToolGroup.SOUND -> SoundTools(run)
            ToolGroup.MOTION -> {
                MobileTool(Icon.Motion, s.animation, onClick = run.animations)
                MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { run.pro(PRO_KEYS, 0) }
                if (video) MobileTool(Icon.Camera, look[0], onClick = run.steady)
                MobileTool(Icon.Pin, look[3], onClick = run.track)
                MobileTool(Icon.Wave, look[2]) { run.adjust("motionBlur") }
            }
            ToolGroup.PRO -> {
                MobileTool(Icon.Flag, s.prop(Prop.MO_TABS).split(',')[MORE_MARKERS]) { run.pro(PRO_MORE, MORE_MARKERS) }
                MobileTool(Icon.Crop, s.prop(Prop.MO_REFRAME)) { run.pro(PRO_RATIO, 0) }
            }
        }
    }
}

@Composable
private fun RowScope.SoundTools(run: ToolRun) {
    val s = LocalEditorLabels.current
    MobileTool(Icon.Speaker, s.volumeLabel, onClick = run.volume)
    MobileTool(Icon.Cleanup, s.audioCleanup) { run.work(Work.CLEAN) }
    MobileTool(Icon.VoiceFx, s.voiceEffects) { run.work(Work.VOICE) }
    MobileTool(Icon.Extract, s.extractAudio) { run.work(Work.EXTRACT) }
}

/** Voiceover / awaaz; `take` = app me record ki hui (Enhance aur Speed sirf usi ke). */
@Composable
internal fun VoiceToolbar(run: ToolRun, take: Boolean, onCollapse: () -> Unit) = MobileToolbar(onCollapse) {
    val s = LocalEditorLabels.current
    val more = s.soonVoice.split(',')
    MobileTool(Icon.Split, s.split, run.canSplit, onClick = run.split)
    MobileTool(Icon.Trash, s.delete, onClick = run.delete)
    MobileTool(Icon.Speaker, s.volumeLabel, onClick = run.volume)
    MobileTool(if (run.muted) Icon.Speaker else Icon.Mute, if (run.muted) s.unmute else s.mute, onClick = run.mute)
    MobileTool(Icon.Motion, s.fade, onClick = run.volume)
    MobileTool(Icon.Cleanup, s.audioCleanup) { run.work(Work.CLEAN) }
    MobileTool(Icon.VoiceFx, s.voiceEffects) { run.work(Work.VOICE) }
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

/** Kuch chuna na ho: poore project ke tool. */
@Composable
internal fun MainToolbar(run: ToolRun, some: Boolean) = MobileToolbar(null, fit = 8) {
    val s = LocalEditorLabels.current
    MobileTool(Icon.Letter, s.textTool, some) { run.text(false, true) }
    MobileTool(Icon.Note, s.soundTool) { run.audio(AUDIO_SOUND, 0) }
    MobileTool(Icon.Pip, s.overlay, some) { run.layers(LAYER_OVERLAY, 0) }
    MobileTool(Icon.Sticker, s.sticker, some) { run.layers(LAYER_STICKER, ST_ADD) }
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
