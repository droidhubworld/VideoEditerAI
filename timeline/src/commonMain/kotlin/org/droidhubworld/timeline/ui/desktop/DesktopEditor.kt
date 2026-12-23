package org.droidhubworld.timeline.ui.desktop

import org.droidhubworld.timeline.ui.editor.ProJobs
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.*
import org.droidhubworld.timeline.ui.desktop.library.DeskLibrary
import org.droidhubworld.timeline.ui.desktop.library.DeskVoice
import org.droidhubworld.timeline.ui.desktop.library.RecordPopup
import org.droidhubworld.timeline.ui.desktop.library.OutlineButton
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.PopupHost

private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/** Editor ka is pal ka haal, jo desktop dikhata hai. */
internal class DeskState(
    val history: History, val time: Double, val selected: Int, val overlay: Int, val voicePick: Int, val zoom: Float, val playing: Boolean,
    val full: Boolean, val recording: Boolean, val voice: Boolean, val canExport: Boolean, val project: DesktopProject?,
    val canSplit: Boolean, val canDelete: Boolean, val canKey: Boolean, val onKey: Boolean, val canCurve: Boolean,
    /** `all` = "Select all"; `panel` = inspector par bada parda khula. */
    val all: Boolean = false, val canPaste: Boolean = false, val panel: Boolean = false,
    /** Chuna hua text / effect / transition / preset (tab `selected`, `overlay`, `voicePick` sab -1). */
    val part: Picked? = null,
) {
    val timeline get() = history.present
}

/** Editor ke kaam (`EditorCore` se); phone bhi yahi karta hai, bas apne button se. */
internal class DeskCommands(
    val import: () -> Unit, val export: () -> Unit, val ratio: () -> Unit, val canvas: () -> Unit,
    val undo: () -> Unit, val redo: () -> Unit, val split: () -> Unit, val delete: () -> Unit, val duplicate: () -> Unit, val newScene: () -> Unit,
    val crop: () -> Unit, val key: () -> Unit, val linked: () -> Unit, val curve: () -> Unit, val voiceover: () -> Unit,
    val addOverlay: () -> Unit,
    val adjust: () -> Unit, val speed: () -> Unit, val mask: () -> Unit, val closeSheets: () -> Unit, val deselect: () -> Unit,
    val play: () -> Unit, val full: () -> Unit, val now: () -> Timeline, val push: (History) -> Unit, val edit: (Timeline) -> Unit, val soon: () -> Unit,
    val tracks: DeskTrackActions,
    val cut: () -> Unit, val copy: () -> Unit, val paste: () -> Unit, val selectAll: () -> Unit, val ripple: () -> Unit,
    val detach: () -> Unit, val freeze: () -> Unit, val replace: () -> Unit, val setRatio: (String) -> Unit,
    /** `from`..`to` second chala kar dikhao. */
    val replay: (Double, Double) -> Unit,
    /** Bada parda ya tools jo Inspector se khulte hain. */
    val background: () -> Unit, val cleanup: () -> Unit, val voiceFx: () -> Unit, val reverse: () -> Unit, val jobs: ProJobs? = null, val xml: (suspend (String, String) -> String?) -> Unit = {}, val remake: (kind: String, how: String) -> Unit, val say: (String) -> Unit, val pick: (Picked) -> Unit,
    /** Chuni awaaz (na ho to overlay / clip) par `AudioFx` badlo; asli file se nayi banti hai. */
    val sound: ((AudioFx.Fx) -> AudioFx.Fx) -> Unit,
    /** .cube file chuno (`Lut`). */
    val pickLut: ((String) -> Unit) -> Unit,
)

/**
 * Desktop editor ka poora UI. `stage` (preview), `tools` (chuni cheez ke button / sheet) aur `panels` (bade parde)
 * phone ke saath saanjhe hain; baaki sab yahan apna hai.
 */
@Composable
internal fun DesktopEditor(
    host: TimelineHost, state: DeskState, run: DeskCommands, stage: @Composable BoxScope.() -> Unit,
    toolId: Int, tools: @Composable () -> Unit, panels: @Composable () -> Unit, voice: DeskVoice? = null,
) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val time by rememberUpdatedState(state.time)
    val clock = remember { { time } }
    var width by remember { mutableStateOf(0f) }   // 0 = abhi naapa nahi
    val view = (if (width > 0f) width else 1000f) - DESK_HEADS   // baayen naam wali patti ke bina
    val least = deskZoomMin(timeline.totalSeconds, view)
    fun fit() { if (timeline.totalSeconds > 0) run.tracks.zoom(((view - 90f) / timeline.totalSeconds.toFloat()).coerceIn(least, DESK_ZOOM_MAX)) }
    fun zoomBy(by: Float) = run.tracks.zoom((state.zoom * by).coerceIn(least, DESK_ZOOM_MAX))
    // lambi timeline khulte hi (ya pehli clip aate hi) ek baar poori dikhe
    var fitted by remember { mutableStateOf(false) }
    val measured = width > 0f   // isi compose ka: der se chale effect me purane `view` ke saath nayi `width` na mile
    LaunchedEffect(measured, timeline.clips.isEmpty()) {
        if (!measured || timeline.clips.isEmpty() || fitted) return@LaunchedEffect
        fitted = true
        if (timeline.totalSeconds * state.zoom > view - 90f) fit()
    }
    val snap = DeskLayout.snap
    val beats = DeskLayout.beats
    var help by remember { mutableStateOf(0) }   // 1 = shortcuts ki soochi, 2 = app ke baare me
    var menuAt by remember { mutableStateOf<Pair<Offset, Boolean>?>(null) }   // timeline par right-click: kahan, kisi cheez par ya khali jagah
    fun mark() { if (timeline.clips.isNotEmpty()) run.edit(Markers.toggle(run.now(), state.time, maxOf(0.02, 4.0 / state.zoom))) }
    val drag = remember { MediaDrag() }
    // Finder se daali files: video / photo aakhir me; awaaz playhead par
    val scope = rememberCoroutineScope()
    var hover by remember { mutableStateOf(false) }
    fun drop(files: List<String>) {
        val good = files.filter { mediaType(it) != null }
        if (good.size < files.size) host.message(s.deskNotes.split('|')[8])
        if (good.isEmpty()) return
        scope.launch {
            val (songs, seen) = good.partition { mediaType(it) == MediaType.AUDIO }
            val clips = host.clipsFrom(seen + songs).take(seen.size)   // awaaz ke folder ki ijazat bhi isi se
            var next = insertClips(run.now(), clips, null)
            if (songs.isNotEmpty() && next.clips.isEmpty()) host.message(s.emptyHint)
            songs.forEach { next = addMedia(host, next, MediaItem(it, MediaType.AUDIO), time) }
            run.edit(next)
        }
    }
    val settings = ExportSettings.parse(timeline.export)
    val (w, h) = settings.size(timeline.format)
    val ratio = settings.ratio.ifEmpty { timeline.format }

    var stageAt by remember { mutableStateOf(Offset.Zero) }
    var stageMenu by remember { mutableStateOf<Offset?>(null) }
    var zoomMenu by remember { mutableStateOf<Offset?>(null) }
    /** Preview ka frame file me (ya `copy` = clipboard me). */
    fun picture(copy: Boolean) {
        val layer = DeskShot.layer
        if (layer == null || (if (copy) DeskShot.copy == null else DeskShot.save == null)) return run.soon()
        scope.launch {
            val image = runCatching { layer.toImageBitmap() }.getOrNull() ?: return@launch run.say(s.prop(Prop.SNAP_FAILED))
            if (copy) run.say(s.prop(if (DeskShot.copy!!(image)) Prop.FRAME_COPIED else Prop.SNAP_FAILED))
            else DeskShot.save!!(image).let { path -> run.say(if (path == null) s.prop(Prop.SNAP_FAILED) else s.prop(Prop.SNAP_SAVED) + ": " + path) }
        }
    }
    val slots = DesktopSlots(
        stage = {
            // preview par right-click
            Box(Modifier.matchParentSize().onGloballyPositioned { stageAt = it.positionInRoot() }.rightClick { at, _ -> stageMenu = stageAt + at }) { TextStage(host, state, run, stage) }
        },
        stageTop = { DeskStageTop(ratio, "$w×$h", s.prop(Prop.ZOOM_PREVIEW), run.ratio, { zoomMenu = it }, { DeskLayout.safe = !DeskLayout.safe }) },
        transport = {
            val starts = TimelineModel.starts(timeline)
            DeskTransport(state.time, timeline.totalSeconds, state.playing, run.tracks.seek, run.play,
                onPrev = { run.tracks.seek(starts.lastOrNull { it < state.time - 0.05 } ?: 0.0) },
                onNext = { run.tracks.seek(starts.firstOrNull { it > state.time + 0.05 } ?: timeline.totalSeconds) },
                onFull = run.full, onSnapshot = { picture(false) }, thumb = { at -> SeekThumb(host, timeline, at) })
        },
        tracks = { m ->
            DeskTimeline(host, timeline, clock, state.selected, state.overlay, state.voicePick, state.zoom, run.tracks, m, snap, beats, drag, state.all, state.part) { at, onItem -> menuAt = at to onItem }
        },
        inspector = { Inspector(host, state, run, toolId, tools, "$w × $h", ratio, settings.fps) },
        panelLayer = panels,
    )
    LaunchedEffect(Unit) { DeskLayout.sizes(host.recall("desk.sizes")); PreviewQuality.load(host) }
    DisposableEffect(Unit) { onDispose { DeskLayout.markIn = null; DeskLayout.markOut = null; DeskLayout.view = 1f; DeskShot.layer = null } }
    val clipPicked = state.selected in timeline.clips.indices
    val overlayPicked = state.overlay in timeline.overlays.indices
    val name = s.deskTools.split(',')
    val menus = deskMenus(state, run, DeskView(ratio, beats, { DeskLayout.beats = !DeskLayout.beats }, ::fit, ::zoomBy, { help = 1 }, { help = 2 }, { PreviewQuality.pick(host, it) }))
    val clipItems = clipMenu(state, run)
    val busy = state.recording || state.voice
    val entries = menus.flatMap { it.second } + if (busy) emptyList() else clipItems
    DeskKeys({ e, typing -> deskPress(e, typing, entries, state, run, { DeskLayout.snap = !DeskLayout.snap }, ::mark) }) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    SideEffect { DeskLayout.touch = state.project?.touch == true }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.then(FileDrop.modifier?.invoke({ hover = it }, ::drop) ?: Modifier)) {
    DesktopFrame(
        slots, state.full, state.recording, { m -> DeskLibrary(host, state, run, drag, beats, { DeskLayout.beats = !DeskLayout.beats }, m) }, menus, MenuEntry(name[DESK_EXPORT], state.canExport, onClick = run.export),
        project = state.project, dirty = state.history.dirty, onSoon = run.soon, onShortcuts = { help = 1 }, onSettings = { help = 3 }, tool = state.panel || toolId !in 18..22,
        onSized = { host.keep("desk.sizes", DeskLayout.sizes()) },
        toolbar = {
            val density = androidx.compose.ui.platform.LocalDensity.current.density
            Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width / density }) {
                DeskTimelineBar(
                    left = listOf(
                        DeskTool(Icon.Undo, name[5], DeskKey.UNDO, state.history.past.isNotEmpty(), onClick = run.undo),
                        DeskTool(Icon.Redo, name[6], DeskKey.REDO, state.history.future.isNotEmpty(), onClick = run.redo),
                        DeskTool(Icon.Arrow, name[0], DeskKey.SELECT, on = true, lead = true, onClick = run.closeSheets),
                        DeskTool(Icon.Cut, name[1], DeskKey.CUT_HERE, state.canSplit, onClick = run.split),
                        DeskTool(Icon.Crop, name[2], enabled = clipPicked || overlayPicked, onClick = run.crop),
                        DeskTool(Icon.Trash, name[3], DeskKey.DELETE, state.canDelete, onClick = run.delete),
                        DeskTool(Icon.Flag, name[4], DeskKey.MARK, timeline.clips.isNotEmpty(), onClick = ::mark),
                        DeskTool(Icon.Mic, s.voiceover, DeskKey.VOICE, timeline.clips.isNotEmpty(), on = state.voice, onClick = run.voiceover),
                        DeskTool(Icon.Copy, name[7], DeskKey.DUPLICATE, overlayPicked || clipPicked || state.voicePick in timeline.voices.indices || state.all || state.part?.part == Part.TEXT, lead = true, onClick = run.duplicate),
                        DeskTool(Icon.AddTrack, name[8], onClick = run.newScene),
                        DeskTool(if (state.onKey) Icon.KeyframeOff else Icon.Keyframe, name[9], enabled = state.canKey, onClick = run.key),
                        DeskTool(Icon.Curve, name[11], enabled = state.canCurve, onClick = run.curve),
                        DeskTool(if (timeline.linked) Icon.Chained else Icon.Link, name[10], DeskKey.LINK, on = timeline.linked, onClick = run.linked),
                    ),
                    right = listOf(
                        DeskTool(Icon.Magnet, name[12], DeskKey.SNAP, on = snap) { DeskLayout.snap = !DeskLayout.snap },
                        DeskTool(Icon.Wave, name[13], on = beats) { DeskLayout.beats = !DeskLayout.beats },
                    ),
                    onFit = ::fit, zoom = state.zoom, least = least, onZoom = run.tracks.zoom,
                )
            }
        },
    )
    // khinchi ja rahi cheez mouse ke saath
    drag.item?.let { item ->
        Box(Modifier.offset { IntOffset(drag.at.x.toInt() - origin.x.toInt() + 8, drag.at.y.toInt() - origin.y.toInt() + 8) }.size(92.dp, 56.dp).alpha(0.85f).clip(RoundedCornerShape(7.dp)).background(Ed.Field)
            .border(2.dp, if (drag.over) Ed.Accent else Ed.Line, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
            if (item.type == MediaType.AUDIO) EdIcon(Icon.Music, 22.dp, Ed.Text)
            else rememberFrame(host, host.resolve(timeline, item.source), 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
    }
    drag.card?.let { card ->
        val shape = RoundedCornerShape(7.dp)
        Box(Modifier.offset { IntOffset(drag.at.x.toInt() - origin.x.toInt() + 8, drag.at.y.toInt() - origin.y.toInt() + 8) }.size(if (card.wide) 190.dp else 104.dp, if (card.wide) 40.dp else 52.dp).alpha(0.9f).clip(shape).background(Ed.Field)
            .border(2.dp, if (drag.over) Ed.Accent else Ed.Line, shape), contentAlignment = if (card.wide) Alignment.TopStart else Alignment.Center) {
            card.picture?.invoke(this)
            if (card.wide) Text("▶  " + card.name, Modifier.padding(horizontal = 7.dp, vertical = 3.dp), color = Ed.Text, fontSize = 11.sp, maxLines = 1)
        }
    }
    voice?.let { RecordPopup(host, it, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)) }
    menuAt?.let { (at, onItem) -> ContextMenu(at, if (onItem) clipItems else emptyMenu(state, run), { menuAt = null }, strong = onItem) }
    if (help == 1) ShortcutsDialog(menus, s.word(Word.TIMELINE) to otherKeys(menus, clipItems)) { help = 0 }
    if (help == 2) AboutDialog { help = 0 }
    if (help == 3) DeskSettings(state.project, { help = 1 }, run.jobs?.copies) { help = 0 }
    zoomMenu?.let { at ->
        ContextMenu(at, listOf(0.25f, 0.5f, 0.75f, 1f, 2f).map { z -> MenuEntry(if (z == 1f) s.prop(Prop.ZOOM_PREVIEW) else "${(z * 100).toInt()}%", checked = DeskLayout.view == z) { DeskLayout.view = z } }, { zoomMenu = null })
    }
    stageMenu?.let { at ->
        // chuni clip, warna jo playhead par dikh rahi hai
        val index = state.selected.takeIf { it in timeline.clips.indices } ?: if (timeline.clips.isEmpty()) -1 else TimelineModel.sceneAt(timeline, state.time)
        val c = timeline.clips.getOrNull(index)
        val shape = rememberFrame(host, c?.let { host.resolve(timeline, it.source) }, c?.start ?: 0.0)
        /** Chuni clip ki jagah aur naap badlo. */
        fun place(change: (Clip) -> Clip) { val t = run.now(); t.clips.getOrNull(index)?.let { run.edit(TimelineModel.update(t, index, change(it))) } }
        fun centred(clip: Clip, zoom: Double) = clip.copy(zoom = zoom, panX = 0.5, panY = 0.5, place = "")
        ContextMenu(at, listOf(
            MenuEntry(s.prop(Prop.COPY_FRAME), c != null, icon = Icon.Copy) { picture(true) },
            MenuEntry(s.prop(Prop.SNAPSHOT), c != null, icon = Icon.Camera) { picture(false) },
            MenuEntry(s.prop(Prop.FIT_IN_FRAME), c != null && shape != null, icon = Icon.Fit) {
                val frame = if (timeline.format == "16:9") 16.0 / 9 else 9.0 / 16
                val a = shape!!.width.toDouble() / shape.height
                place { centred(it, minOf(a / frame, frame / a).coerceIn(0.3, 1.0)) }
            },
            MenuEntry(s.prop(Prop.FILL_FRAME), c != null, icon = Icon.Full) { place { centred(it, 1.0) } },
            MenuEntry(s.prop(Prop.RESET_PLACE), c != null, icon = Icon.Undo) { place { centred(it, 1.0).copy(rotate = 0) } },
            MenuEntry(s.deskTools.split(',')[1], state.canSplit, icon = Icon.Scissors, onClick = run.split),
        ), { stageMenu = null })
    }
    if (hover) Box(Modifier.fillMaxSize().background(Ed.Accent.copy(alpha = 0.06f)).border(3.dp, Ed.Accent))
    }
    }
}

/** Daayan panel: chuni clip / overlay ka `ClipInspector`; awaaz ke tools; kuch na chuna ho to project ki jaankari. Khuli tool-sheet (Effects...) isi jagah aati hai. */
@Composable
private fun Inspector(host: TimelineHost, state: DeskState, run: DeskCommands, toolId: Int, tools: @Composable () -> Unit, size: String, ratio: String, fps: Int) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val timeline = state.timeline
    val picture = timeline.overlays.getOrNull(state.overlay)
    val clip = timeline.clips.getOrNull(state.selected)
    val voiced = state.voicePick in timeline.voices.indices
    val picked = voiced || picture != null || clip != null
    val title = when {
        voiced -> n[18]; picture != null -> n[17]; clip == null -> n[7]
        clip.source.substringAfterLast('.').lowercase() in PHOTOS -> n[16]; else -> n[15]
    }
    val open = toolId !in 18..22
    val part = state.part
    // tablet ka Back: pehle khula panel / chunav band ho, tab editor se bahar
    org.droidhubworld.timeline.preview.PanelBackHandler(part != null) { run.deselect() }
    org.droidhubworld.timeline.preview.PanelBackHandler(DeskLayout.pro >= 0 || DeskLayout.back || DeskLayout.captions) {
        if (DeskLayout.pro > 0) DeskLayout.pro = 0 else { DeskLayout.pro = -1; DeskLayout.back = false; DeskLayout.captions = false }
    }
    if (!open && part != null && !state.voice) return when (part.part) {
        Part.TEXT -> TextInspector(state, run, part)
        Part.EFFECT -> EffectInspector(state, run, part)
        Part.TRANSITION -> TransitionInspector(state, run, part)
        Part.PRESET -> PresetInspector(host, state, run, part)
    }
    // koi aur cheez chuni to Background band
    LaunchedEffect(state.selected, state.overlay, state.voicePick, DeskLayout.part) { DeskLayout.back = false; DeskLayout.dropping = false; DeskLayout.captions = false }
    // Pro tools chuni clip ke saath bhi khule rehte hain (scene cut chuni video par chalta hai)
    if (DeskLayout.pro >= 0 && !state.voice) return ProInspector(host, state, run)
    if (DeskLayout.back && !state.voice) return BackgroundInspector(host, state, run)
    if (DeskLayout.captions && !state.voice) return CaptionInspector(host, state, run)
    if (!open && voiced && !state.voice) return AudioInspector(host, state, run)
    if (!open && !voiced && picked && !state.voice) return ClipInspector(host, state, run, title)
    DeskInspector(title, if (picked && !state.voice) run.deselect else null, null, emptyList()) {
        if (open) Box(Modifier.fillMaxWidth().weight(1f)) { PopupHost(toolId, toolId == 0, tools) }
        else {
            DeskBody {
                if (!picked) {
                    DeskEmptyCard(n[8], n[9])
                    // jaankari se upar: chhoti khidki me neeche chhip jate the
                    OutlineButton(s.prop(Prop.BACK_TITLE), icon = Icon.Backdrop) { run.canvas() }
                    OutlineButton(s.prop(Prop.PRO_TITLE), icon = Icon.Sparkle) { DeskLayout.pro = 0; DeskLayout.inspector = true }
                    DeskHeading(n[10])
                    state.project?.let { DeskRow(n[11], it.name) }
                    DeskRow(n[12], size)
                    DeskRow(s.aspectRatio, ratio, run.ratio)
                    DeskRow(n[13], "$fps fps")
                    DeskRow(n[14], timecode(timeline.totalSeconds))
                    Text("💡 " + s.deskTip, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Mo.Pick.copy(alpha = 0.10f)).padding(10.dp), color = Mo.Text, fontSize = 12.sp)
                }
                DeskHeading(n[25])
                tools()
            }
            if (picked && state.canDelete) Row(Modifier.fillMaxWidth().padding(10.dp)) { Chip(s.delete.replace('\n', ' '), Icon.Trash, border = true, onClick = run.delete) }
        }
    }
}

/** Seek patti par mouse ke upar wali chhoti tasveer: us pal ki clip ka frame. */
@Composable
private fun SeekThumb(host: TimelineHost, timeline: Timeline, at: Double) {
    if (timeline.clips.isEmpty()) return
    val starts = TimelineModel.starts(timeline)
    val i = TimelineModel.sceneAt(timeline, at)
    val clip = timeline.clips[i]
    // har aadhe second par ek frame: har pixel par naya frame nahi mangte
    val local = kotlin.math.round((at - starts[i]).coerceIn(0.0, clip.duration) * 2) / 2
    rememberFrame(host, host.resolve(timeline, clip.source), TimelineModel.sourceTime(clip, local))?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
}
