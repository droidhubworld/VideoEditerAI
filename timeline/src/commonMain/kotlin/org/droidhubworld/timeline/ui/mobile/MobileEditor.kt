package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.*

private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/**
 * Phone layout: upar ghar/export/⋮, preview (beech ki patti khinch kar bada-chhota), chalane ki patti, timeline, tools.
 * Koi tool kholne par uski sheet; Cancel purani halat lautata hai, Done sab badlav ek undo-kadam banata hai.
 */
@Composable
internal fun MobileEditor(
    host: TimelineHost, history: History, onHistory: (History) -> Unit, time: Double, selected: Int, zoom: Float, playing: Boolean,
    canExport: Boolean, preview: @Composable (Modifier) -> Unit,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onPicked: (Int) -> Unit, onPlay: () -> Unit, onExport: () -> Unit,
    onBack: (() -> Unit)?, onSave: (() -> Unit)?, onNew: (() -> Unit)?,
    overlay: Int = -1, onOverlay: (Int) -> Unit = {},
    onVoiceover: () -> Unit = {}, onVoice: (Int) -> Unit = {},
    voice: Boolean = false, onCloseVoice: () -> Unit = {}, onRecording: (Boolean) -> Unit = {}, prompter: Teleprompter = remember { Teleprompter() },
) {
    val s = LocalEditorLabels.current
    val timeline = history.present
    val current by rememberUpdatedState(history)
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf<Panel?>(null) }
    var before by remember { mutableStateOf<History?>(null) }   // sheet khulte waqt ki halat
    var full by remember { mutableStateOf(false) }
    var share by remember { mutableStateOf(0.6f) }   // preview ko kitni jagah
    var pick by remember { mutableStateOf(false) }
    fun edit(r: Timeline) = onHistory(current.push(r))
    var pickPicture by remember { mutableStateOf<Int?>(null) }   // dialog: -1 = nayi, warna kis overlay ki tasveer badalni
    fun place(source: String, replace: Int) {
        val now = current.present
        val old = now.overlays.getOrNull(replace)
        if (old != null) edit(TimelineModel.setOverlay(now, replace, old.copy(source = source)))
        else { edit(TimelineModel.addOverlay(now, source, time)); onOverlay(now.overlays.size) }
    }
    fun choosePicture(replace: Int) {
        scope.launch {
            val picked = host.pickImages(current.present)
            if (picked == null) pickPicture = replace else picked.firstOrNull()?.let { place(it, replace) }
        }
    }
    var stickers by remember { mutableStateOf<Int?>(null) }   // sticker sheet: -1 = naya, warna kis overlay ko badalna
    fun replaceOverlay(i: Int) = if (current.present.overlays.getOrNull(i)?.source?.let(Stickers::isSticker) == true) stickers = i else choosePicture(i)
    fun placeSticker(sticker: Sticker) {
        val which = stickers ?: return
        val now = current.present
        val old = now.overlays.getOrNull(which)
        if (old != null) edit(TimelineModel.setOverlay(now, which, old.copy(source = sticker.source)))
        else { edit(TimelineModel.addOverlay(now, sticker.source, time, sticker.kind.width)); onOverlay(now.overlays.size) }
        stickers = null
    }
    PanelBackHandler(stickers != null) { stickers = null }
    var captions by remember { mutableStateOf(false) }
    var captionLine by remember { mutableStateOf(-1) }
    PanelBackHandler(captions) { captions = false }
    if (captionLine >= 0) CaptionEdit(timeline, captionLine, ::edit) { captionLine = -1 }
    pickPicture?.let { which -> host.Picker(MediaKind.IMAGE, timeline, { place(it, which); pickPicture = null }, { pickPicture = null }) }
    // transition chunte hi (ya samay badalte hi) utne hi samay ka preview chalao
    var request by remember { mutableStateOf(0) }
    var stopAt by remember { mutableStateOf<Double?>(null) }
    val isPlaying by rememberUpdatedState(playing)
    val play by rememberUpdatedState(onPlay)
    val seekTo by rememberUpdatedState(onSeek)
    val chosen by rememberUpdatedState(selected)
    LaunchedEffect(request) {
        if (request == 0) return@LaunchedEffect
        if (isPlaying) play()
        val t = current.present
        val clip = t.clips.getOrNull(chosen) ?: return@LaunchedEffect
        val cut = TimelineModel.starts(t)[chosen]
        stopAt = null
        seekTo(cut)
        delay(350)   // slider ruke aur pichhla frame taiyar ho
        val length = Transitions.seconds(clip)
        if (length > 0) { stopAt = cut + length; play() }
    }
    LaunchedEffect(time, playing) {
        val end = stopAt ?: return@LaunchedEffect
        if (playing && time >= end) { stopAt = null; play() }
    }
    fun setTransition(change: (Clip) -> Clip) {
        val c = current.present.clips.getOrNull(selected) ?: return
        edit(TimelineModel.update(current.present, selected, change(c)))
        request++
    }
    fun soon() = host.message(s.comingSoon)
    fun add(clips: List<Clip>) = edit(TimelineModel.append(current.present, clips))
    fun import() { scope.launch { val picked = host.pickClips(current.present); if (picked == null) pick = true else add(picked) } }
    if (pick) host.Picker(MediaKind.CLIP, timeline, { add(listOf(Clip(source = it))); pick = false }, { pick = false })

    /** Clip wali sheet: chuni clip, ya playhead wali. */
    fun open(p: Panel, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        if (p != Panel.SOUND && p != Panel.CANVAS) {
            if (clip !in timeline.clips.indices) return
            onPicked(clip)
            val start = TimelineModel.starts(timeline)[clip]
            if (time < start || time >= start + timeline.clips[clip].duration) onSeek(start)
        }
        before = current; panel = p
    }
    fun cancel() { before?.let(onHistory); panel = null }
    fun done() {
        before?.let { b -> onHistory(if (current.present == b.present) b else b.push(current.present)) }
        panel = null
    }
    PanelBackHandler(panel != null) { cancel() }
    PanelBackHandler(full) { full = false }

    // voiceover ki record screen: toolbar ki jagah bada laal button
    val session = if (voice) rememberVoiceSession(host, timeline, time, playing, onPlay, onSeek, onRecording, ::edit) else null
    val recording = session?.recording == true
    fun leaveVoice() { session?.stop?.invoke(); onCloseVoice() }
    PanelBackHandler(voice) { if (recording) session?.stop?.invoke() else onCloseVoice() }

    BoxWithConstraints(Modifier.fillMaxSize().background(Mo.Bg)) {
        val height = maxHeight
        Column(Modifier.fillMaxSize()) {
            if (voice) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) IconBtn(Icon.Home, { leaveVoice(); onBack() }, !recording, size = 24.dp, tint = Mo.Text)
                Spacer(Modifier.weight(1f))
                IconBtn(Icon.More, { leaveVoice(); open(Panel.CANVAS) }, !recording, size = 22.dp, tint = Mo.Text)
            } else if (panel == null && !full) MobileTopBar(onBack, onSave, current.dirty, canExport, onExport, { open(Panel.CANVAS) }, onNew)
            // transitions ki sheet ko thodi zyada jagah
            val top = if (panel == Panel.TRANSITION) minOf(share, 0.48f) else share
            Box(Modifier.fillMaxWidth().weight(if (full) 1f else top)) {
                preview(Modifier.fillMaxSize())
                if (voice) TeleprompterCard(prompter, recording)
                if (!voice) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { IconBtn(Icon.Full, { full = !full }, size = 22.dp, tint = Mo.Text) }
            }
            if (full && !voice) return@Column
            val density = LocalDensity.current.density
            Box(Modifier.fillMaxWidth().height(16.dp).pointerInput(height) {
                detectVerticalDragGestures { change, dy -> change.consume(); share = (share + dy / density / height.value).coerceIn(0.35f, 0.66f) }
            }, contentAlignment = Alignment.Center) { Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim)) }

            Column(Modifier.fillMaxWidth().weight(1f - top)) {
                val opened = panel
                if (opened != null) {
                    // transitions ki sheet ka play bhi sirf utna hi hissa chalata hai
                    MobilePanel(opened, host, timeline, selected, time, playing, onSeek,
                        { if (opened == Panel.TRANSITION && !playing) request++ else onPlay() }, ::edit,
                        onTransition = { id -> setTransition { it.copy(transition = id) } }, onSoon = ::soon,
                        onSeconds = { v -> if (timeline.clips.getOrNull(selected)?.transitionSeconds != v) setTransition { it.copy(transitionSeconds = v) } },
                        onReset = { setTransition { it.copy(transition = "", transitionSeconds = Transitions.SECONDS) } },
                        onCancel = ::cancel, onDone = ::done, modifier = Modifier.fillMaxSize())
                    return@Column
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, timeline.clips.isNotEmpty(), size = 26.dp, tint = Mo.Text)
                    IconBtn(Icon.Cut, { edit(TimelineModel.split(timeline, time)) }, TimelineModel.canSplit(timeline, time), size = 24.dp, tint = Mo.Text)
                    if (!voice) IconBtn(Icon.Keyframe, ::soon, size = 24.dp, tint = Mo.Text)
                    Spacer(Modifier.weight(1f))
                    IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                    IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                }
                MobileTimeline(host, timeline, time, selected, zoom, onZoom, onSeek, onSelect, ::edit,
                    onMoved = onPicked, onText = { open(Panel.TEXT, it) }, onSound = { open(Panel.SOUND) }, onTransition = { open(Panel.TRANSITION, it) }, onAdd = ::import, onOverlay = { choosePicture(-1) },
                    overlay = overlay, onPickOverlay = onOverlay, onCaption = { captionLine = it }, onVoice = onVoice, onMoveVoice = { i, start -> edit(timeline.copy(voices = timeline.voices.mapIndexed { k, v -> if (k == i) v.copy(start = start) else v })) },
                    modifier = Modifier.fillMaxWidth().weight(1f))
                }
                if (recording) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.forEach { it.consume() } } })
                }
                val picture = timeline.overlays.getOrNull(overlay)
                if (session != null) VoiceControls(recording, session.seconds, prompter.shown,
                    onPrompter = { prompter.shown = !prompter.shown; prompter.settings = false },
                    onStart = session.start, onStop = session.stop, onDone = ::leaveVoice)
                else if (picture != null) MobileToolbar({ onOverlay(-1) }) {
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplitOverlay(timeline, overlay, time)) { edit(TimelineModel.splitOverlay(timeline, overlay, time)) }
                    MobileTool(Icon.Trash, s.delete) { edit(TimelineModel.deleteOverlay(timeline, overlay)); onOverlay(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { soon() }
                    MobileTool(Icon.Sparkle, s.effects) { soon() }
                    MobileTool(Icon.Tune, s.adjust) { soon() }
                    MobileTool(Icon.Opacity, s.opacity) { soon() }
                    MobileTool(Icon.Motion, s.animation) { soon() }
                    MobileTool(Icon.NoBackground, s.removeBackground) { soon() }
                    ToolDivider()
                    MobileTool(Icon.Crop, s.crop) { soon() }
                    MobileTool(Icon.Replace, s.replace) { replaceOverlay(overlay) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicateOverlay(timeline, overlay)); onOverlay(timeline.overlays.size) }
                } else if (selected < 0) MobileToolbar(null) {
                    val some = timeline.clips.isNotEmpty()
                    MobileTool(Icon.Titles, s.titles, some) { open(Panel.TEXT) }
                    MobileTool(Icon.Music, s.music) { open(Panel.SOUND) }
                    MobileTool(Icon.AddTrack, s.overlay, some) { choosePicture(-1) }
                    MobileTool(Icon.Sticker, s.sticker, some) { stickers = -1 }
                    MobileTool(Icon.Captions, s.captions, some) { captions = true }
                    MobileTool(Icon.Mic, s.voiceover, some) { onVoiceover() }
                    MobileTool(Icon.Filters, s.filterLabel, some) { open(Panel.FILTERS) }
                    MobileTool(Icon.Effects, s.effects, some) { open(Panel.MOTION) }
                    MobileTool(Icon.Crop, s.canvasLabel) { open(Panel.CANVAS) }
                    MobileTool(Icon.Plus, s.importMedia) { import() }
                } else if (timeline.clips.getOrNull(selected)?.source?.substringAfterLast('.')?.lowercase() in PHOTOS) MobileToolbar({ onPicked(-1) }) {
                    // tasveer wali clip ke apne tools
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, time)) }
                    MobileTool(Icon.Trash, s.delete, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { open(Panel.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { open(Panel.MOTION) }
                    MobileTool(Icon.Tune, s.adjust) { soon() }
                    MobileTool(Icon.Opacity, s.opacity) { soon() }
                    MobileTool(Icon.Motion, s.animation) { soon() }
                    MobileTool(Icon.NoBackground, s.removeBackground) { soon() }
                    ToolDivider()
                    MobileTool(Icon.Crop, s.crop) { soon() }
                    MobileTool(Icon.Replace, s.replace) { soon() }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                } else MobileToolbar({ onPicked(-1) }) {
                    // jo abhi bane nahi wo "jald aayega" batate hain (soochi claude_work.md me)
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, time)) }
                    MobileTool(Icon.Trash, s.delete, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { open(Panel.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { open(Panel.MOTION) }
                    MobileTool(Icon.Tune, s.adjust) { soon() }
                    MobileTool(Icon.Opacity, s.opacity) { soon() }
                    MobileTool(Icon.NoBackground, s.removeBackground) { soon() }
                    MobileTool(Icon.Join, s.transitions, selected > 0) { open(Panel.TRANSITION) }
                    ToolDivider()
                    MobileTool(Icon.Speaker, s.volumeLabel) { open(Panel.VOLUME) }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { soon() }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { soon() }
                    MobileTool(Icon.Extract, s.extractAudio) { soon() }
                    ToolDivider()
                    MobileTool(Icon.Gauge, s.speedLabel) { open(Panel.SPEED) }
                    MobileTool(Icon.Reverse, s.reverse) { soon() }
                    MobileTool(Icon.Rotate, s.rotate) { soon() }
                    MobileTool(Icon.Replace, s.replace) { soon() }
                    MobileTool(Icon.Rearrange, s.rearrange) { host.message(s.rearrangeHint) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                    MobileTool(Icon.Titles, s.titles) { open(Panel.TEXT) }
                }
            }
        }
        if (voice && prompter.settings) TeleprompterSettings(prompter, Modifier.align(Alignment.BottomCenter))
        if (voice && prompter.editing) ScriptEditor(prompter)
        if (captions) CaptionsSheet(host, timeline, ::edit, { captions = false }, Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.95f))
        if (stickers != null) StickerSheet(host, ::placeSticker, { stickers = null },
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.92f))
    }
}
