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
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.*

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

    BoxWithConstraints(Modifier.fillMaxSize().background(Mo.Bg)) {
        val height = maxHeight
        Column(Modifier.fillMaxSize()) {
            if (panel == null && !full) MobileTopBar(onBack, onSave, current.dirty, canExport, onExport, { open(Panel.CANVAS) }, onNew)
            Box(Modifier.fillMaxWidth().weight(if (full) 1f else share)) {
                preview(Modifier.fillMaxSize())
                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { IconBtn(Icon.Full, { full = !full }, size = 22.dp, tint = Mo.Text) }
            }
            if (full) return@Column
            val density = LocalDensity.current.density
            Box(Modifier.fillMaxWidth().height(16.dp).pointerInput(height) {
                detectVerticalDragGestures { change, dy -> change.consume(); share = (share + dy / density / height.value).coerceIn(0.35f, 0.66f) }
            }, contentAlignment = Alignment.Center) { Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim)) }

            Column(Modifier.fillMaxWidth().weight(1f - share)) {
                val opened = panel
                if (opened != null) {
                    MobilePanel(opened, host, timeline, selected, time, playing, onSeek, onPlay, ::edit, onTransition = { id ->
                        timeline.clips.getOrNull(selected)?.let { c ->
                            edit(TimelineModel.update(timeline, selected, c.copy(transition = id)))
                            // lagate hi cut ke thoda pehle se chala kar dikhao
                            onSeek(TimelineModel.starts(timeline)[selected] - 0.7)
                            if (id.isNotEmpty()) onPlay()
                        }
                    }, onCancel = ::cancel, onDone = ::done, modifier = Modifier.fillMaxSize())
                    return@Column
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, timeline.clips.isNotEmpty(), size = 26.dp, tint = Mo.Text)
                    IconBtn(Icon.Cut, { edit(TimelineModel.split(timeline, time)) }, TimelineModel.canSplit(timeline, time), size = 24.dp, tint = Mo.Text)
                    IconBtn(Icon.Keyframe, ::soon, size = 24.dp, tint = Mo.Text)
                    Spacer(Modifier.weight(1f))
                    IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                    IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                }
                MobileTimeline(host, timeline, time, selected, zoom, onZoom, onSeek, onSelect, ::edit,
                    onMoved = onPicked, onText = { open(Panel.TEXT, it) }, onSound = { open(Panel.SOUND) }, onTransition = { open(Panel.TRANSITION, it) }, onAdd = ::import, onOverlay = ::soon,
                    modifier = Modifier.fillMaxWidth().weight(1f))
                if (selected < 0) MobileToolbar(null) {
                    val some = timeline.clips.isNotEmpty()
                    MobileTool(Icon.Titles, s.titles, some) { open(Panel.TEXT) }
                    MobileTool(Icon.Music, s.music) { open(Panel.SOUND) }
                    MobileTool(Icon.AddTrack, s.overlay) { soon() }
                    MobileTool(Icon.Sticker, s.sticker) { soon() }
                    MobileTool(Icon.Captions, s.captions) { soon() }
                    MobileTool(Icon.Mic, s.voiceover) { soon() }
                    MobileTool(Icon.Filters, s.filterLabel, some) { open(Panel.FILTERS) }
                    MobileTool(Icon.Effects, s.effects, some) { open(Panel.MOTION) }
                    MobileTool(Icon.Crop, s.canvasLabel) { open(Panel.CANVAS) }
                    MobileTool(Icon.Plus, s.importMedia) { import() }
                } else MobileToolbar({ onPicked(-1) }) {
                    MobileTool(Icon.Cut, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, time)) }
                    MobileTool(Icon.Trash, s.remove, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { open(Panel.FILTERS) }
                    MobileTool(Icon.Effects, s.effects) { open(Panel.MOTION) }
                    MobileTool(Icon.Sliders, s.adjust) { soon() }
                    MobileTool(Icon.Opacity, s.opacity) { soon() }
                    MobileTool(Icon.Bowtie, s.transition, selected > 0) { open(Panel.TRANSITION) }
                    MobileTool(Icon.Speed, s.speedLabel) { open(Panel.SPEED) }
                    MobileTool(Icon.Volume, s.volumeLabel) { open(Panel.VOLUME) }
                    MobileTool(Icon.Titles, s.titles) { open(Panel.TEXT) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                    MobileTool(Icon.Prev, s.moveBack, selected > 0) { edit(TimelineModel.move(timeline, selected, selected - 1)); onPicked(selected - 1) }
                    MobileTool(Icon.Next, s.moveForward, selected < timeline.clips.lastIndex) { edit(TimelineModel.move(timeline, selected, selected + 1)); onPicked(selected + 1) }
                }
            }
        }
    }
}
