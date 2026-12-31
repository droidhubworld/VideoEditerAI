package org.droidhubworld.timeline.ui.editor

import androidx.compose.ui.geometry.Size
import org.droidhubworld.timeline.ui.desktop.inspector.rememberColor
import org.droidhubworld.timeline.ui.Dropper
import org.droidhubworld.timeline.ui.desktop.DeskExport
import org.droidhubworld.timeline.ui.desktop.RotateHandle
import org.droidhubworld.timeline.ui.BeatCache
import org.droidhubworld.timeline.model.Beats
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.inspector.MotionPath
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.rememberShape
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.*
import org.droidhubworld.timeline.ui.mobile.track.*

/**
 * [EditorCore] ko jo chahiye. Ye 31 cheezein alag parameter thin to Compose unki tulna ka itna bada code banata tha ki Android
 * ka compiler (D8) debug APK me galat code bana deta tha aur editor khulte hi VerifyError aata tha. Parameter wapas mat jodna.
 */
internal class EditorArgs(
    val host: TimelineHost, val history: History, val onHistory: (History) -> Unit, val time: Double, val selected: Int, val zoom: Float, val playing: Boolean,
    val canExport: Boolean, val preview: @Composable (Modifier) -> Unit,
    val onZoom: (Float) -> Unit, val onSeek: (Double) -> Unit, val onSelect: (Int) -> Unit, val onPicked: (Int) -> Unit, val onPlay: () -> Unit, val onExport: () -> Unit,
    val onBack: (() -> Unit)?, val onSave: (() -> Unit)?, val onNew: (() -> Unit)?,
    val autoSave: Boolean, val onAutoSave: ((Boolean) -> Unit)?,
    val overlay: Int = -1, val onOverlay: (Int) -> Unit = {},
    val onVoiceover: () -> Unit = {}, val onVoice: (Int) -> Unit = {},
    val voice: Boolean = false, val onCloseVoice: () -> Unit = {}, val onRecording: (Boolean) -> Unit = {}, val prompter: Teleprompter = Teleprompter(),
    /** Chaudi screen (desktop): wahi tools, library baayen aur inspector daayen. */
    val wide: Boolean = false, val project: DesktopProject? = null,
    /** Taale ko dekhe bina: undo / redo aur patti ke sar wale button. */
    val onForce: (History) -> Unit = onHistory,
    /** Chalte waqt ghadi is samay se aage na jaye (popup ka loop); null = koi rok nahi. */
    val onFence: (Double?) -> Unit = {},
)

/**
 * Editor ka dimaag: chunav, sheets aur saare kaam (phone aur desktop dono yahi karte hain).
 * Dikhane ka dhancha alag-alag: phone `ui/mobile/PhoneLayout`, desktop `ui/desktop/DesktopEditor`.
 */
@Composable
internal fun EditorCore(args: EditorArgs) {
    val host = args.host
    val history = args.history
    val onHistory = args.onHistory
    val time = args.time
    val selected = args.selected
    val zoom = args.zoom
    val playing = args.playing
    val canExport = args.canExport
    val preview = args.preview
    val onZoom = args.onZoom
    // popup ka loop: user kuchh bhi roke, chalaye ya kahin jaye to band
    val loops = remember { arrayOfNulls<LoopPlay>(1) }
    val onSeek: (Double) -> Unit = { loops[0]?.stop(); args.onSeek(it) }
    val onSelect = args.onSelect
    val onPicked = args.onPicked
    val onPlay: () -> Unit = { loops[0]?.stop(); args.onPlay() }
    val onExport = args.onExport
    val onBack = args.onBack
    val onSave = args.onSave
    val onNew = args.onNew
    val autoSave = args.autoSave
    val onAutoSave = args.onAutoSave
    val overlay = args.overlay
    val onOverlay = args.onOverlay
    val onVoiceover = args.onVoiceover
    val onVoice = args.onVoice
    val voice = args.voice
    val onCloseVoice = args.onCloseVoice
    val onRecording = args.onRecording
    val prompter = args.prompter
    val wide = args.wide
    val project = args.project
    val onForce = args.onForce
    val s = LocalEditorLabels.current
    val timeline = history.present
    val current by rememberUpdatedState(history)
    val scope = rememberCoroutineScope()
    val tools = remember { OpenTools() }   // kaunsi sheet / poora parda khula hai
    var panel by remember { mutableStateOf<Panel?>(null) }
    var before by remember { mutableStateOf<History?>(null) }   // sheet khulte waqt ki halat
    var panelFor by remember { mutableStateOf(-1) }   // sheet kis clip ke liye khuli
    var full by remember { mutableStateOf(false) }
    /** Phone: overlay ya text ant se aage gaya ho to peechhe khali hissa (`Ending`), zaroorat na rahe to hatao. */
    fun ended(r: Timeline) = if (wide) r else Ending.fit(r, if (r.overlays.isEmpty() && r.words.isEmpty()) null else host.blankPicture())
    fun edit(r: Timeline) = onHistory(current.push(ended(r)))
    var pickPicture by remember { mutableStateOf<Int?>(null) }   // dialog: -1 = nayi, warna kis overlay ki tasveer badalni
    // overlay: tasveer ya video; `length` video ki lambai (0 = tasveer / pata nahi)
    fun place(source: String, replace: Int, length: Double = 0.0) {
        val now = current.present
        val old = now.overlays.getOrNull(replace)
        val video = Overlay(source).isVideo
        if (old != null) edit(TimelineModel.setOverlay(now, replace, old.copy(source = source, from = 0.0, total = if (video) length else 0.0, original = "", effects = "",
            duration = if (video && length > 0) minOf(old.duration, length / old.speed) else old.duration)))
        else { edit(TimelineModel.addOverlay(now, source, time, length = if (video) length else 0.0)); onOverlay(now.overlays.size) }
    }
    fun choosePicture(replace: Int) {
        scope.launch {
            val picked = host.choose(current.present, 1)
            if (picked == null) pickPicture = replace else picked.firstOrNull()?.let { place(it.source, replace, it.duration) }
        }
    }
    fun replaceOverlay(i: Int) = if (current.present.overlays.getOrNull(i)?.source?.let(Stickers::isSticker) == true) tools.stickers = i else choosePicture(i)
    fun placeSticker(sticker: Sticker) {
        val which = tools.stickers ?: return
        val now = current.present
        val old = now.overlays.getOrNull(which)
        if (old != null) edit(TimelineModel.setOverlay(now, which, old.copy(source = sticker.source)))
        else { edit(TimelineModel.addOverlay(now, sticker.source, time, sticker.kind.width)); onOverlay(now.overlays.size) }
        tools.stickers = null
    }
    // sabse pehla handler: koi panel khula ho to uska wala chalta hai. Back pehle chunav hataye, editor band na kare
    PanelBackHandler(selected >= 0 || overlay >= 0) { if (overlay >= 0) onOverlay(-1); if (selected >= 0) onPicked(-1) }
    PanelBackHandler(tools.stickers != null) { tools.stickers = null }
    var captionLine by remember { mutableStateOf(-1) }
    var voicePick by remember { mutableStateOf(-1) }   // chuna voiceover (-1 = koi nahi)
    val fxs = remember { FxDesk() }   // Effects ki patti: chuna hua aur khuli sheet
    val audio = remember { SoundDesk() }   // phone ki Sound / Voiceover sheet
    val layers = remember { LayerDesk() }   // phone ki Overlay / Sticker sheet
    val pro = remember { ProDesk() }   // phone ki Captions, Background, Ratio, Keyframe, Multi-track, Beats sheet
    LaunchedEffect(selected, overlay) { if (selected >= 0 || overlay >= 0) voicePick = -1 }
    var allPicked by remember { mutableStateOf(false) }   // desktop: "Select all"
    LaunchedEffect(selected, overlay, voicePick) { if (selected >= 0 || overlay >= 0 || voicePick >= 0) allPicked = false }
    PanelBackHandler(voicePick >= 0) { voicePick = -1 }
    LaunchedEffect(selected, overlay, voicePick) { if (selected >= 0 || overlay >= 0 || voicePick >= 0) fxs.leave() }
    PanelBackHandler(fxs.pick >= 0 || fxs.base != null || fxs.mode) { val open = fxs.base ?: fxs.aim ?: fxs.keying; if (open != null) { onHistory(open); fxs.base = null; fxs.aim = null; fxs.keying = null; if (fxs.pick !in open.present.fx.indices) fxs.pick = -1 } else if (fxs.pick >= 0) fxs.pick = -1 else fxs.leave() }
    val fxPicked = !args.wide && fxs.pick in timeline.fx.indices
    if (captionLine >= 0) CaptionEdit(timeline, captionLine, ::edit) { captionLine = -1 }
    pickPicture?.let { which -> host.Picker(MediaKind.CLIP, timeline, { place(it, which); pickPicture = null }, { pickPicture = null }) }
    // transition chunte hi (ya samay badalte hi) utne hi samay ka preview chalao
    var request by remember { mutableStateOf(0) }
    var replay by remember { mutableStateOf(Triple(0.0, 0.0, 0)) }
    var stopAt by remember { mutableStateOf<Double?>(null) }
    val isPlaying by rememberUpdatedState(playing)
    val play by rememberUpdatedState(onPlay)
    val seekTo by rememberUpdatedState(onSeek)
    val argsNow by rememberUpdatedState(args)
    val loop = remember { LoopPlay(scope, { argsNow.onSeek(it) }, { argsNow.onPlay() }, { argsNow.playing }, { argsNow.onFence(it) }).also { loops[0] = it } }
    val chosen by rememberUpdatedState(selected)
    LaunchedEffect(request) {
        if (request == 0) return@LaunchedEffect
        if (isPlaying) play()
        val t = current.present
        if (chosen !in t.clips.indices) return@LaunchedEffect
        stopAt = null
        val (from, till) = Transitions.window(t, chosen)
        seekTo(from)
        delay(350)   // slider ruke aur dono taraf ke frame taiyar hon
        if (till - from > 0.001) { stopAt = till; play() }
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
    // animation chunte hi wahi hissa chala kar dikhao
    LaunchedEffect(replay.third) {
        if (replay.third == 0 || replay.first < 0) return@LaunchedEffect   // -1 = shuru hone wala bhi roko
        if (isPlaying) play()
        stopAt = null
        seekTo(replay.first)
        delay(250)
        stopAt = replay.second
        play()
    }
    // Extract audio: clip ki aawaz voiceover patti par, clip chup
    fun extract() {
        val c = timeline.clips.getOrNull(selected) ?: return
        val at = TimelineModel.starts(timeline)[selected]
        if (c.speed != 1.0 || c.curve.isNotEmpty()) return host.message(s.extractSpeed)
        val muted = TimelineModel.update(timeline, selected, c.copy(volume = 0.0))
        edit(Voices.add(muted, Voice(c.source, at, c.duration, from = c.start, total = c.start + c.duration, original = c.original, effects = c.effects, sound = c.sound)))
        host.message(s.extracted)
    }
    // Reverse: nayi ulti file banti hai, clip usi ko dikhati hai (Undo se asli wapas)
    // shabdon ki soochi par `remember` mat bandho: nayi soochi (bhasha badli) aate hi khuli sheet aur chalta kaam mit jata tha
    val labelsNow by rememberUpdatedState(s)
    val remaker = remember(host) { Remaker(host, scope) { labelsNow } }
    var cleaned by remember { mutableStateOf(-1) }   // -1 = nahi chal raha, warna pratishat
    var cleanJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    var busyVoice by remember { mutableStateOf(false) }   // progress ka naam: effect ya cleanup
    PanelBackHandler(tools.fxSheet != 0) { tools.fxSheet = 0 }

    /** Clip / voiceover ko shuru se aakhir tak ek baar chalao. */
    fun hear(kind: Int, i: Int) {
        val t = current.present
        val (from, length) = when (kind) {
            1 -> t.voices.getOrNull(i)?.let { it.start to it.duration } ?: return
            2 -> t.overlays.getOrNull(i)?.let { it.start to it.duration } ?: return
            else -> (t.clips.getOrNull(i) ?: return).let { TimelineModel.starts(t)[i] to it.duration }
        }
        replay = Triple(from, from + length - 0.02, replay.third + 1)
    }

    val pushNow by rememberUpdatedState(onHistory)
    val pickNow by rememberUpdatedState(onPicked)
    val timeNow by rememberUpdatedState(time)
    // alag tools ka dimaag apni class me (yahan rakhne se ye function itna bada ho jata tha ki phone use tez code me badalta hi nahi)
    val link = remember(host) { DeskLink(host, scope, { labelsNow }, { current }, { pushNow(it) }, { timeNow }, { chosen }, { isPlaying }, { play() }, { seekTo(it) }, { pickNow(it) }, ::hear) { stopAt = null } }

    /** Chuni clip ([voice] = voiceover) ki aawaz: [change] batata hai naya `AudioFx`; asli file se banta hai. */
    fun sound(kind: Int, change: (AudioFx.Fx) -> AudioFx.Fx) {
        if (cleaned >= 0) return
        val i = when (kind) { 1 -> voicePick; 2 -> overlay; else -> selected }
        fun read(t: Timeline): Triple<String, String, String>? = when (kind) {
            1 -> t.voices.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
            2 -> t.overlays.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
            else -> t.clips.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
        }
        val (source, original, effects) = read(timeline) ?: return
        val was = AudioFx.parse(original, effects)
        val next = change(was)
        if (next == was) return
        val clean = next.clean != null
        val wasClean = was.clean != null
        val fx = next.voice
        val wasVoice = was.voice
        val base = original.ifEmpty { source }
        val wanted = next.write()
        fun swap(to: String) {
            val t = current.present
            val keep = if (wanted.isEmpty()) "" else base
            when (kind) {
                1 -> t.voices.getOrNull(i)?.let { edit(Voices.retime(t, i, was.tempo, next.tempo, to, keep, wanted)) }
                2 -> t.overlays.getOrNull(i)?.let { v -> edit(t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == i) v.copy(source = to, original = keep, effects = wanted) else o })) }
                else -> t.clips.getOrNull(i)?.let { edit(TimelineModel.update(t, i, it.copy(source = to, original = keep, effects = wanted))) }
            }
        }
        fun told() { if (clean != wasClean) host.message(if (clean) s.cleanupDone else s.cleanupRemoved) }
        if (wanted.isEmpty()) { swap(base); told(); if (fx != wasVoice) hear(kind, i); return }
        if (!host.canMakeFiles) return host.message(s.comingSoon)
        val path = host.resolve(timeline, base) ?: return
        stopAt = null
        if (playing) onPlay()
        busyVoice = fx != wasVoice
        cleaned = 0
        cleanJob = scope.launch {
            try {
                val made = host.processAudio(path, wanted) { cleaned = it }
                // beech me wahi cheez badal gayi ho to kuchh na chhedo
                val same = source == read(current.present)?.first
                if (made == null) host.message(s.cleanupFailed)
                else if (same) { swap(made); told(); if (fx != wasVoice || wide) hear(kind, i) }
            } finally { cleaned = -1 }
        }
    }
    fun cleanUp(kind: Int) = sound(kind) { it.copy(clean = if (it.clean == null) AudioFx.STRENGTH else null) }
    if (cleaned >= 0) BusyDialog(if (busyVoice) s.voiceFxTitle else s.cleaningTitle, s.cleaningNote, cleaned) { cleanJob?.cancel() }

    /** Chuni clip / overlay ki nayi file (ulta, sthir, narm slow motion). */
    fun remake(kind: String, how: String = kind) { if (playing) onPlay(); remaker.toggle(kind, how, overlay >= 0, if (overlay >= 0) overlay else selected, { current.present }, ::edit) }
    remaker.Dialog()
    val jobs = remember(host) { ProJobs(host, scope, { labelsNow }, { current.present }) { pushNow(current.push(it)) } }
    jobs.Dialog()
    jobs.copies.Keep(current.present)
    // Opacity: clip ho ya overlay. `dim` = sheet khulte waqt ki halat; har badlav usi par, isliye Undo ek hi kadam
    val onOverlayPick = overlay >= 0
    // phone: har picker pehle hamara chooser (project ki media ke saath). Band hote waqt saaf: khula reh jaye to agle project ke upar aa jata hai
    // project khula / badla: uski rakhi media (apna badlav `merged` se aata hai, tab dono barabar)
    LaunchedEffect(current.present.shelf) { MediaAsk.mine = MediaAsk.shelved(current.present) }
    SideEffect { MediaAsk.save = { onHistory(current.copy(present = MediaAsk.merged(current.present))) } }
    DisposableEffect(wide) { MediaAsk.on = !wide; onDispose { MediaAsk.on = false; MediaAsk.save = null; MediaAsk.open?.answer?.complete(emptyList()); MediaAsk.open = null } }
    LaunchedEffect(selected, overlay) { if (tools.dim != null) { if (selected < 0 && overlay < 0) tools.dim = null else { tools.dim = current; tools.dimAll = false } } }
    PanelBackHandler(tools.dim != null) { if (!wide) tools.dim?.let(onHistory); tools.dim = null }
    fun setOpacity(value: Double, all: Boolean) {
        val base = tools.dim ?: return
        val t = base.present; val now = current.present
        if (!all) {
            val at = if (onOverlayPick) 1 to overlay else 0 to selected
            val (start, long) = now.span(at) ?: return
            // popup khula rehte jo keyframe lage ya kinara kata wo bhi rahe
            val back = now.copy(overlays = now.overlays.live(t.overlays, { !onOverlayPick || it == overlay }, { o, was -> o.copy(opacity = was.opacity) }) { it },
                clips = now.clips.live(t.clips, { onOverlayPick || it == selected }, { c, was -> c.copy(opacity = was.opacity) }) { it })
            onHistory(base.push(back.withOpacity(at, value, (time - start).coerceIn(0.0, long))))
            return
        }
        // keyframe wali doosri cheezein jaisi hain: unki fade par ye maan chadhane se wo hamesha ke liye halki ho jati thin
        val at = if (onOverlayPick) 1 to overlay else 0 to selected; val (start, _) = now.span(at) ?: return
        val plain = if (onOverlayPick) now.copy(overlays = now.overlays.map { if (it.keys.isEmpty()) it.copy(opacity = value) else it }) else now.copy(clips = now.clips.map { if (it.keys.isEmpty()) it.copy(opacity = value) else it })
        onHistory(base.push(plain.withOpacity(at, value, (time - start).coerceAtLeast(0.0))))
    }
    /** `grade` bhi saath badalna ho to yahin do: do alag bulaawe me doosra pehle wale ko purane se mita deta hai. */
    fun setAdjust(map: Map<String, Double>, all: Boolean, grade: String? = null) {
        val base = tools.dim ?: return
        val t = base.present; val now = current.present
        onHistory(base.push(if (onOverlayPick) now.copy(overlays = now.overlays.live(t.overlays, { all || it == overlay }, { o, was -> o.copy(adjust = was.adjust, grade = if (grade != null) was.grade else o.grade) }) { it.copy(adjust = map, grade = grade ?: it.grade) })
            else now.copy(clips = now.clips.live(t.clips, { all || it == selected }, { c, was -> c.copy(adjust = was.adjust, grade = if (grade != null) was.grade else c.grade) }) { it.copy(adjust = map, grade = grade ?: it.grade) })))
    }
    fun setGrade(grade: String, all: Boolean) {
        val base = tools.dim ?: return; val t = base.present; val now = current.present
        onHistory(base.push(if (onOverlayPick) now.copy(overlays = now.overlays.live(t.overlays, { all || it == overlay }, { o, was -> o.copy(grade = was.grade) }) { it.copy(grade = grade) })
            else now.copy(clips = now.clips.live(t.clips, { all || it == selected }, { c, was -> c.copy(grade = was.grade) }) { it.copy(grade = grade) })))
    }
    /** Adjust ka Smart: 0 = Auto adjust, 1 = Color correction, 2 = Color match (chuni clip / photo jaise rang). */
    fun smart(kind: Int) {
        val o = timeline.overlays.getOrNull(overlay).takeIf { onOverlayPick }; val c = timeline.clips.getOrNull(selected); val open = tools.dim
        if (o == null && c == null) return
        scope.launch {
            suspend fun pixels(source: String, at: Double) = host.resolve(current.present, source)?.let { FrameCache.load(host, it, at, exact = false, full = false) }?.let { org.droidhubworld.timeline.ui.desktop.inspector.sample(it) }
            val adjust = o?.adjust ?: c!!.adjust; val mine = pixels(o?.source ?: c!!.source, o?.from ?: c!!.start) ?: return@launch host.message(s.prop(Prop.SMART_NAMES).split(',')[11])
            if (kind < 2) return@launch setAdjust(if (kind == 0) Adjust.auto(mine, adjust) else Adjust.balance(mine, adjust), tools.dimAll)
            val like = host.choose(current.present, 1)?.firstOrNull()?.let { pixels(it.source, it.start) } ?: return@launch
            if (tools.dim !== open) return@launch   // is beech popup band ho gaya
            // Graphs matrix ke baad lagte hain: pehle wahi rang nikaalo jo wahan pahunchte hain
            Filters.look(o?.filter ?: c!!.filter, adjust)?.let { m -> for (i in 0 until mine.size / 3) { val r = mine[i * 3]; val g = mine[i * 3 + 1]; val b = mine[i * 3 + 2]; for (k in 0..2) mine[i * 3 + k] = (m[k * 3] * r + m[k * 3 + 1] * g + m[k * 3 + 2] * b + m[9 + k]).coerceIn(0f, 1f) } }
            setGrade(Grade.parse(o?.grade ?: c!!.grade).matched(mine, like).write(), tools.dimAll); host.message(s.prop(Prop.SMART_NAMES).split(',')[10])
        }
    }
    // playhead kisi beat ke bahut paas ho to cut theek beat par
    fun cutAt(can: (Double) -> Boolean) = Beats.snap(time, if (wide) BeatCache.all(host, timeline) else PhoneFeel.stops(host, timeline)).takeIf(can) ?: time
    fun openAdjust(id: String = "") {
        if (id.isNotEmpty()) org.droidhubworld.timeline.ui.mobile.AdjustAt.id = id
        val span = timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration }
            ?: timeline.clips.getOrNull(selected)?.let { TimelineModel.starts(timeline)[selected] to it.duration } ?: return
        enter(time, span.first, span.second)?.let(onSeek)
        tools.dimAll = false; tools.adjusting = true
        tools.dim = current
    }
    fun openOpacity() {
        tools.adjusting = false
        // jiska badal rahe ho wo dikhe: playhead uske andar lao
        val span = timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration }
            ?: timeline.clips.getOrNull(selected)?.let { TimelineModel.starts(timeline)[selected] to it.duration } ?: return
        enter(time, span.first, span.second)?.let(onSeek)
        tools.dimAll = false
        tools.dim = current
    }
    // Volume sheet: (0 = clip, 1 = video overlay, 2 = voiceover), kaunsa, khulte waqt ki halat
    LaunchedEffect(selected, overlay, voicePick) { tools.loud = null }
    fun cancelLoud() { tools.loud?.let { onHistory(it.third) }; tools.loud = null }
    PanelBackHandler(tools.loud != null) { cancelLoud() }
    fun openLoud(kind: Int, i: Int) {
        val span = when (kind) {
            0 -> timeline.clips.getOrNull(i)?.let { TimelineModel.starts(timeline)[i] to it.duration }
            1 -> timeline.overlays.getOrNull(i)?.let { it.start to it.duration }
            else -> timeline.voices.getOrNull(i)?.let { it.start to it.duration }
        } ?: return
        enter(time, span.first, span.second)?.let(onSeek)
        tools.loudAll = false; tools.loud = Triple(kind, i, current)
    }
    fun setLoud(volume: Double, fadeIn: Double, fadeOut: Double, all: Boolean) {
        val (kind, i, base) = tools.loud ?: return
        val t = base.present; val now = current.present
        onHistory(base.push(when (kind) {
            0 -> now.copy(clips = now.clips.live(t.clips, { all || it == i }, { c, was -> c.copy(volume = was.volume, fadeIn = was.fadeIn, fadeOut = was.fadeOut) }) { it.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) })
            1 -> now.copy(overlays = now.overlays.live(t.overlays, { it == i || all && now.overlays[it].isVideo }, { o, was -> o.copy(volume = was.volume, fadeIn = was.fadeIn, fadeOut = was.fadeOut) }) { it.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) })
            else -> now.copy(voices = now.voices.live(t.voices, { all || it == i }, { v, was -> v.copy(volume = was.volume, fadeIn = was.fadeIn, fadeOut = was.fadeOut) }) { it.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) })
        }))
    }
    // ---- Mask aur keyframe ----
    // nishana: (1 = overlay, 0 = clip), kaunsa
    val writer = remember { arrayOfNulls<TextDesk>(1) }   // text ka dimaag neeche banta hai
    fun target(): Pair<Int, Int>? = if (overlay in timeline.overlays.indices) 1 to overlay else if (selected in timeline.clips.indices) 0 to selected else if (wide) null else writer[0]?.picked?.let { AIM_WORD to it.word }
    val aim = target()
    val aimStart = aim?.let(timeline::span)?.first ?: 0.0
    val aimLength = aim?.let(timeline::span)?.second ?: 0.0
    val aimKeys = timeline.keysOf(aim)
    val aimMask = timeline.maskOf(aim)
    val aimOff = aim?.let { (kind, i) -> if (kind == AIM_WORD) false else if (kind == 1) timeline.overlays[i].off else timeline.clips[i].off } ?: false   // Inspector OFF: preview par kuchh na khinche
    val local = (time - aimStart).coerceIn(0.0, aimLength)
    val inside = aim != null && time >= aimStart - 1e-6 && time <= aimStart + aimLength + 1e-6
    // khuli sheet: (nishana, khulte waqt ki halat); curve me pehle keyframe ka number bhi
    LaunchedEffect(selected, overlay) { tools.masking = null }
    PanelBackHandler(tools.masking != null || tools.exportOpen) { tools.exportOpen = false; tools.masking?.second?.let(onHistory); tools.masking = null }
    fun openMask() { target()?.let { if (playing) onPlay(); enter(time, aimStart, aimLength)?.let(onSeek); tools.masking = it to current } }
    fun setMask(value: String, whole: Boolean = false) {
        val (at, base) = tools.masking ?: return
        val t = current.present   // popup khula rehte timeline par bhi kuchh badla ho (trim) to wo bacha rahe
        val value = if (whole) value else MaskKeys.put(aimMask, local, value)   // keyframe hon to badlav isi pal wale me
        onHistory(base.push(if (at.first == AIM_WORD) Words.masked(t, at.second, value) else if (at.first == 1) t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == at.second) o.copy(mask = value) else o })
            else t.copy(clips = t.clips.mapIndexed { k, c -> if (k == at.second) c.copy(mask = value) else c })))
    }
    /** ◆ mask ke popup me: jagah ka nahi, mask ka keyframe. */
    fun toggleMaskKey() { if (aimMask.isEmpty()) host.message(s.prop(Prop.PHONE_LOCKED)) else setMask(MaskKeys.toggle(aimMask, local), whole = true) }
    fun toggleKey() {
        val at = target() ?: return host.message(s.keySelect)
        if (!inside) return host.message(s.keySelect)
        edit(timeline.withKeys(at) { Keys.toggle(it, local) })
    }
    var dragBase by remember { mutableStateOf<History?>(null) }
    var dragged by remember { mutableStateOf<Timeline?>(null) }

    // Speed sheet: kis clip ki, khulte waqt ki halat
    LaunchedEffect(selected, overlay) { tools.pace = null }
    fun cancelPace() { tools.pace?.let { onHistory(it.third) }; tools.pace = null }
    PanelBackHandler(tools.pace != null) { cancelPace() }
    fun openSpeed(i: Int) {
        val c = timeline.clips.getOrNull(i) ?: return
        if (c.source.substringAfterLast('.').lowercase() in PHOTOS) return host.message(s.onlyVideo)
        val start = TimelineModel.starts(timeline)[i]
        enter(time, start, c.duration)?.let(onSeek)
        tools.paceAll = false; tools.pace = Triple(0, i, current)
    }
    fun openOverlaySpeed(i: Int) {
        val o = timeline.overlays.getOrNull(i) ?: return
        enter(time, o.start, o.duration)?.let(onSeek)
        tools.paceAll = false; tools.pace = Triple(1, i, current)
    }
    /** Speed ki sheet khuli hai aur isi beech smooth file ban gayi (ya hati): `now` par hi aage badho. */
    fun <T : Any> paced(base: T, now: T?, remade: (T) -> String) = if (now != null && remade(now) != remade(base)) now else base
    /** Smooth: 0 = band, 1 = Faster, 2 = Better quality. */
    fun smoothPace(level: Int) {
        val (kind, i, base) = tools.pace ?: return
        val over = kind == 1
        val speed = (if (over) current.present.overlays.getOrNull(i)?.speed else current.present.clips.getOrNull(i)?.speed) ?: return
        val now = Remake.smoothness((if (over) current.present.overlays[i].remade else current.present.clips[i].remade))
        if (level == now) return
        if (playing) onPlay()
        remaker.toggle(Remake.SMOOTH, Remake.smooth(speed, level == 1), over, i, { current.present }, { pushNow(base.push(it)) }, swap = level > 0)
    }
    val paceBook = remember { PaceBook() }
    fun setOverlayPace(all: Boolean, change: (Overlay) -> Overlay) {
        val (_, i, base) = tools.pace ?: return
        var t = paceBook.from(base.present, current.present)
        // lambai badle to patti me jagah bhi dekho (`setOverlay`)
        for (k in t.overlays.indices) if (k == i || all && t.overlays[k].isVideo) t = TimelineModel.setOverlay(t, k, change(paced(t.overlays[k], current.present.overlays.getOrNull(k)) { it.remade }))
        onHistory(base.push(paceBook.made(t)))
    }
    fun setPace(all: Boolean, change: (Clip) -> Clip) {
        val (_, i, base) = tools.pace ?: return
        val t = paceBook.from(base.present, current.present)
        // Velocity ke jhatke speed ke saath: badli clip ke naye, baaki apni clip ke saath
        onHistory(base.push(paceBook.made(Velocity.carry(t, t.copy(clips = t.clips.mapIndexed { k, c -> if (k == i || all && c.source.substringAfterLast('.').lowercase() !in PHOTOS) change(paced(c, current.present.clips.getOrNull(k)) { it.remade }) else c })))))
    }
    fun soon() = host.message(s.comingSoon)
    fun videoOnly() = host.message(s.onlyVideo)
    // overlay ki sheet (Filters / Animation / Crop): `before` = khulte waqt ki halat, taaki Undo ek hi kadam ho
    var sheet by remember { mutableStateOf<Pair<OverlayTool, History>?>(null) }
    LaunchedEffect(overlay) { sheet = null }
    PanelBackHandler(sheet != null) { if (!wide) sheet?.let { onHistory(it.second) }; sheet = null }
    // video overlay ke tools: tasveer par batao ki ye video ke liye hai
    fun onVideo(run: (Overlay) -> Unit) { val o = timeline.overlays.getOrNull(overlay) ?: return; if (o.isVideo) run(o) else videoOnly() }
    fun setPicture(i: Int, o: Overlay) { val now = current.present; edit(now.copy(overlays = now.overlays.mapIndexed { k, it -> if (k == i) o else it })) }
    fun extractOverlay(o: Overlay) {
        if (o.speed != 1.0 || o.curve.isNotEmpty()) return host.message(s.extractSpeed)
        val now = current.present
        edit(Voices.add(now.copy(overlays = now.overlays.mapIndexed { k, it -> if (k == overlay) o.copy(volume = 0.0) else it }),
            Voice(o.source, o.start, o.duration, from = o.from, total = maxOf(o.total, o.from + o.duration), original = o.original, effects = o.effects, sound = o.sound)))
        host.message(s.extracted)
    }
    // Effects ki grid: 1 = clip, 2 = overlay; poora chunav ek hi undo
    var effects by remember { mutableStateOf<Pair<Int, History>?>(null) }
    LaunchedEffect(selected, overlay) { effects = null }
    PanelBackHandler(effects != null) { if (!wide) effects?.let { onHistory(it.second) }; effects = null }
    fun openEffects(kind: Int) {
        val (start, length) = if (kind == 2) timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (timeline.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(timeline)[selected] to it.duration }
        enter(time, start, length)?.let(onSeek)
        tools.effectsAll = false; effects = kind to current
    }
    /** Effect jin clips par lagega. */
    /** Body effect jin overlay par lagega (`aimed` ka overlay wala roop). */
    fun aimedOver(all: Boolean) = jobs.asClips(current.present.overlays.filterIndexed { i, _ -> all || i == overlay })
    fun aimed(all: Boolean) = current.present.clips.filterIndexed { i, _ -> all || i == selected }
    fun setEffect(id: String, all: Boolean) {
        val (kind, base) = effects ?: return
        val t = base.present
        val (start, length) = if (kind == 2) t.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (t.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(t)[selected] to it.duration }
        onHistory(base.push(if (kind == 2) t.copy(overlays = t.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(motion = if (id == "none") "" else id) else o })
        else t.copy(clips = t.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(motion = id) else c })))
        // chunte hi thoda chala kar dikhao
        replay = Triple(start, start + minOf(2.0, length) - 0.02, replay.third + 1)
    }
    // Animation ki grid: 1 = clip, 2 = overlay; ✓ tak ek hi undo, ✕ par sab wapas
    LaunchedEffect(selected, overlay) { tools.anims = null }
    fun cancelAnims() { tools.anims?.let { onHistory(it.second) }; tools.anims = null }
    PanelBackHandler(tools.anims != null) { cancelAnims() }
    fun openAnims(kind: Int) {
        val (start, length) = if (kind == 2) timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (timeline.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(timeline)[selected] to it.duration }
        enter(time, start, length)?.let(onSeek)
        tools.animsAll = false; tools.anims = kind to current
    }
    fun setAnim(animIn: String, animOut: String, all: Boolean, seconds: Double? = null) {
        val (kind, base) = tools.anims ?: return
        val t = base.present; val now = current.present   // popup khula rehte timeline badli ho to wo bachi rahe
        val (start, length) = if (kind == 2) now.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (now.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(now)[selected] to it.duration }
        val before = if (kind == 2) current.present.overlays.getOrNull(overlay)?.let { it.animIn to it.animOut } else current.present.clips.getOrNull(selected)?.let { it.animIn to it.animOut }
        // hisson me khulna aadhe second me dikhta hi nahi: pehli baar chunne par lamba
        val fresh = listOfNotNull(animIn.takeIf { it != before?.first }, animOut.takeIf { it != before?.second })
        val slow = if (seconds != null) null else if (fresh.any { it in Reveal.IDS || it in Drawing.IDS }) 1.5 else 1.0.takeIf { fresh.any { it in ShaderAnim.IDS } }
        fun long(was: Double) = seconds ?: slow?.takeIf { was == ClipAnim.SECONDS } ?: was
        onHistory(base.push(if (kind == 2) now.copy(overlays = now.overlays.live(t.overlays, { all || it == overlay }, { o, was -> o.copy(animIn = was.animIn, animOut = was.animOut, animSeconds = was.animSeconds) }) { it.copy(animIn = animIn, animOut = animOut, animSeconds = long(it.animSeconds)) })
        else now.copy(clips = now.clips.live(t.clips, { all || it == selected }, { c, was -> c.copy(animIn = was.animIn, animOut = was.animOut, animSeconds = was.animSeconds) }) { it.copy(animIn = animIn, animOut = animOut, animSeconds = long(it.animSeconds)) })))
        // jo badla wahi hissa chala kar dikhao
        val end = start + length
        val entry = animIn.startsWith("c_") || (if (seconds == null) animIn != before?.first else animIn.isNotEmpty())
        val from = if (entry) start else maxOf(start, end - ClipAnim.seconds(length, if (kind == 2) current.present.overlays.getOrNull(overlay)?.animSeconds ?: ClipAnim.SECONDS else current.present.clips.getOrNull(selected)?.animSeconds ?: ClipAnim.SECONDS) - 0.3)
        val shown = (if (kind == 2) current.present.overlays.getOrNull(overlay)?.animSeconds else current.present.clips.getOrNull(selected)?.animSeconds) ?: ClipAnim.SECONDS
        replay = Triple(from, minOf(from + if (animIn.startsWith("c_")) 2.0 else maxOf(1.0, ClipAnim.seconds(length, shown) + .3), end - 0.02), replay.third + 1)
    }
    fun openSheet(tool: OverlayTool) {
        val o = timeline.overlays.getOrNull(overlay) ?: return
        enter(time, o.start, o.duration)?.let(onSeek)
        tools.sheetAll = false; sheet = tool to current
    }
    fun setOverlay(o: Overlay, all: Boolean) {
        val (tool, base) = sheet ?: return
        val t = base.present
        onHistory(base.push(t.copy(overlays = t.overlays.mapIndexed { i, old ->
            when {
                i == overlay -> o
                !all -> old
                tool == OverlayTool.FILTERS -> old.copy(filter = o.filter)
                else -> old.copy(animIn = o.animIn, animOut = o.animOut)
            }
        })))
    }
    fun add(clips: List<Clip>) = edit(TimelineModel.append(current.present, clips))
    fun import() { scope.launch { val picked = host.choose(current.present); if (picked == null) tools.pick = true else add(picked) } }
    // Replace: nayi file, baaki sab (text, filter, crop...) wahi
    fun put(i: Int, new: Clip) {
        val now = current.present
        val old = now.clips.getOrNull(i) ?: return
        val photo = new.source.substringAfterLast('.').lowercase() in PHOTOS
        val room = if (photo || new.duration <= 0) old.duration else maxOf(TimelineModel.MIN, TimelineModel.round1(new.duration / old.speed))
        edit(TimelineModel.update(now, i, old.copy(source = new.source, original = "", effects = "", start = 0.0, duration = minOf(old.duration, room))))
    }
    fun replaceClip(i: Int) { if (!wide && current.present.made == BeatReel.MADE) { if (playing) onPlay(); tools.swapping = i to current; return }; scope.launch { val picked = host.choose(current.present, 1); if (picked == null) tools.swap = i else picked.firstOrNull()?.let { put(i, it) } } }
    // ---- Phone: aawaz aur samay ke tools (design M114–M143) ----
    // ---- Phone: text (design M1–M16, M151–M157) ----
    val draws = remember { DrawDesk() }
    PanelBackHandler(draws.open) { draws.base?.let(onHistory); draws.close() }
    val freeNow by rememberUpdatedState { onPicked(-1); onOverlay(-1) }
    val words = remember(link) { TextDesk(link, { voicePick = -1; fxs.leave(); freeNow() }) { from, to -> if (from < 0) { replay = Triple(-1.0, 0.0, replay.third + 1); stopAt = null } else replay = Triple(from, minOf(to, current.present.totalSeconds) - .02, replay.third + 1) } }
    writer[0] = words
    LaunchedEffect(selected, overlay, voicePick, fxs.pick, fxs.mode) { if (selected >= 0 || overlay >= 0 || voicePick >= 0 || fxs.pick >= 0 || fxs.mode) words.leave() }   // doosri cheez chuni
    PanelBackHandler(words.writing != null || words.mode) { words.back() }
    val work = remember(link) { WorkDesk(link) }
    PanelBackHandler(work.job != null) { work.closeWork(false) }
    PanelBackHandler(tools.swapping != null) { tools.swapping?.let { onHistory(it.second) }; tools.swapping = null }
    WorkDialogs(work, host, timeline, s)
    tools.swap?.let { i -> host.Picker(MediaKind.CLIP, timeline, { put(i, Clip(source = it, duration = 0.0)); tools.swap = null }, { tools.swap = null }) }
    if (tools.pick) host.Picker(MediaKind.CLIP, timeline, { add(listOf(Clip(source = it))); tools.pick = false }, { tools.pick = false })

    /** Clip wali sheet: chuni clip, ya playhead wali. */
    fun open(p: Panel, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        if (p != Panel.SOUND && p != Panel.CANVAS) {
            if (clip !in timeline.clips.indices) return
            onPicked(clip)
            val start = TimelineModel.starts(timeline)[clip]
            enter(time, start, timeline.clips[clip].duration)?.let(onSeek)
        }
        org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "open $p on clip #$clip")
        // pehle se khula ho (timeline se doosra jod dabaya): ab tak ka ek Undo, phir naye par
        val base = before?.takeIf { panel != null }?.let { b -> if (current.present == b.present) b else b.push(current.present) }?.also(onHistory) ?: current
        tools.lookAll = false; before = base; panel = p; panelFor = clip
    }
    fun cancel() { org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "cancel ${panel}"); before?.let(onHistory); panel = null }
    fun done() {
        org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "done $panel")
        before?.let { b -> onHistory(if (current.present == b.present) b else b.push(current.present)) }
        panel = null
    }
    PanelBackHandler(panel != null) { cancel() }
    // phone: popup khula rehte timeline se doosri cheez chuni: ab tak ka rakh kar band
    LaunchedEffect(selected) { if (!wide && (panel == Panel.FILTERS || panel == Panel.TRANSITION) && selected != panelFor) done() }
    LaunchedEffect(selected) { if (!wide && selected >= 0 && layers.open != 0) layers.close() }   // Overlay ki sheet khuli, aur main clip chuni

    // ---- phone ki clip-tool sheets ke badlav: `all` band karte hi baaki clip sheet khulne wali halat me ----
    /** Filter aur uski gehrai (`Filters.MIX`: 0 = poora, -1 = bilkul nahi). */
    fun setLook(filter: String, mix: Double, all: Boolean) {
        val base = before?.present ?: return
        val now = current.present
        val next = now.copy(clips = now.clips.mapIndexed { i, c ->
            if (i == selected || all) c.copy(filter = filter, adjust = if (mix == 0.0) c.adjust - Filters.MIX else c.adjust + (Filters.MIX to mix))
            else base.clips.getOrNull(i)?.let { c.copy(filter = it.filter, adjust = it.adjust) } ?: c
        })
        if (next != now) edit(next)
    }
    /** Transition aur uska samay (pehli clip se pehle kuchh nahi); phir utna hissa chala kar dikhao. */
    fun setJoin(transition: String, seconds: Double, all: Boolean) {
        val base = before?.present ?: return
        val now = current.present
        val next = now.copy(clips = now.clips.mapIndexed { i, c ->
            if (i == selected || all && i > 0) c.copy(transition = transition, transitionSeconds = seconds)
            else base.clips.getOrNull(i)?.let { c.copy(transition = it.transition, transitionSeconds = it.transitionSeconds) } ?: c
        })
        if (next == now) return
        edit(next); request++
    }
    fun setOverlayLook(filter: String, mix: Double, all: Boolean) {
        val (_, base) = sheet ?: return
        val now = current.present
        val next = now.copy(overlays = now.overlays.mapIndexed { i, o ->
            if (i == overlay || all) o.copy(filter = filter, adjust = if (mix == 0.0) o.adjust - Filters.MIX else o.adjust + (Filters.MIX to mix))
            else base.present.overlays.getOrNull(i)?.let { o.copy(filter = it.filter, adjust = it.adjust) } ?: o
        })
        if (next != now) onHistory(base.push(next))
    }
    /** Effect aur uski matra ek saath; `show` = naya chuna, thoda chala kar dikhao. */
    fun setFx(id: String, strength: Double, all: Boolean, show: Boolean) {
        val (kind, base) = effects ?: return
        val now = current.present
        val old = base.present
        val next = if (kind == 2) now.copy(overlays = now.overlays.mapIndexed { i, o ->
            if (all || i == overlay) o.copy(motion = if (id == "none") "" else id, strength = strength)
            else old.overlays.getOrNull(i)?.let { o.copy(motion = it.motion, strength = it.strength) } ?: o
        }) else now.copy(clips = now.clips.mapIndexed { i, c ->
            if (all || i == selected) c.copy(motion = id, strength = strength)
            else old.clips.getOrNull(i)?.let { c.copy(motion = it.motion, strength = it.strength) } ?: c
        })
        if (next != now) onHistory(base.push(next))
        if (!show) return
        val (start, length) = if (kind == 2) next.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (next.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(next)[selected] to it.duration }
        replay = Triple(start, start + minOf(2.0, length) - 0.02, replay.third + 1)
    }

    // Rotate ka poora parda: shuru ka haal yaad rahe, poora badlav ek hi undo
    PanelBackHandler(tools.cutting != 0) { tools.cutting = 0 }
    PanelBackHandler(tools.keying != 0) { tools.keying = 0 }
    fun openKey(kind: Int) {
        val source = (if (kind == 1) timeline.clips.getOrNull(selected)?.source else timeline.overlays.getOrNull(overlay)?.source) ?: return
        if (Stickers.isSticker(source)) return host.message(s.comingSoon)
        if (playing) onPlay()
        stopAt = null; tools.keying = kind
    }
    fun openRotate(crop: Boolean = false) {
        if (crop) { if (selected in timeline.clips.indices) { if (playing) onPlay(); stopAt = null; tools.cutting = 1 }; return }
        tools.cropping = crop
        val c = timeline.clips.getOrNull(selected) ?: return
        val start = TimelineModel.starts(timeline)[selected]
        enter(time, start, c.duration)?.let(onSeek)
        stopAt = null
        tools.spinAll = false; tools.turning = current
    }
    fun closeRotate(keep: Boolean) {
        val base = tools.turning ?: return
        if (playing) onPlay()
        stopAt = null; tools.turning = null
        onHistory(if (!keep || current.present == base.present) base else base.push(current.present))
    }
    PanelBackHandler(tools.turning != null) { closeRotate(false) }
    /** REC band: test chal raha tha to suchi wapas khule. */
    fun testStop() { val had = TestDesk.now != null; TestDesk.pick(null); org.droidhubworld.timeline.debug.EditorLog.stop(timeline); TestDesk.open = had && host.canTest }
    PanelBackHandler(full) { full = false }

    // voiceover ki record screen: toolbar ki jagah bada laal button
    val session = if (voice) rememberVoiceSession(host, timeline, time, playing, onPlay, onSeek, onRecording, ::edit) else null
    val recording = session?.recording == true
    fun leaveVoice() { session?.stop?.invoke(); onCloseVoice() }
    PanelBackHandler(voice) { if (recording) session?.stop?.invoke() else onCloseVoice() }

    if (tools.cutting != 0) PictureTarget(timeline, if (tools.cutting == 2) 1 to overlay else 0 to selected).takeIf { it.found }?.let { on ->
        CropStage(host, on, wide, { current.present }, ::edit) { tools.cutting = 0 }
        return
    }
    if (tools.keying != 0) PictureTarget(timeline, if (tools.keying == 2) 1 to overlay else 0 to selected).takeIf { it.found }?.let { on ->
        KeyStage(host, on, wide, { current.present }, ::edit) { tools.keying = 0 }
        return
    }

    val spun = tools.turning
    val spinning = timeline.clips.getOrNull(selected)
    // 0° par bhi chahiye taki ghumane se pehle hi naap taiyar ho
    val spinShape = rememberShape(host, timeline, spinning?.takeIf { spun != null }?.copy(rotate = 1))
    if (spun != null && spinning != null) {
        val start = TimelineModel.starts(timeline)[selected]
        val end = start + spinning.duration - 0.02
        // `all` = ghumav aur palat har clip par (jagah / zoom unka apna)
        fun spin(c: Clip, all: Boolean) {
            val t = spun.present
            val flips = Place.parse(c.place)
            onHistory(spun.push(t.copy(clips = t.clips.mapIndexed { i, o ->
                if (i == selected) c
                else if (all) o.copy(rotate = c.rotate, place = Place.parse(o.place).copy(flipX = flips.flipX, flipY = flips.flipY).write())
                else o
            })))
        }
        RotateScreen(tools.cropping, spinning, spinShape, timeline.format, playing, ((time - start) / spinning.duration).toFloat().coerceIn(0f, 1f),
            onPlay = {
                if (!playing) { if (time < start || time >= end - 0.05) onSeek(start); stopAt = end }
                onPlay()
            },
            onSeek = { onSeek(start + it * (end - start)) },
            onChange = { c -> spin(c, tools.spinAll) },
            onMenu = ::soon, onCancel = { closeRotate(false) }, onDone = { closeRotate(true) }, preview = preview,
            phone = if (wide) null else PhoneRotate(tools.spinAll, { tools.spinAll = it; spin(spinning, it) }, strip = {
                ClipStrip(host, host.resolve(timeline, spinning.source), spinning.start, spinning.duration * spinning.speed, ((time - start) / spinning.duration).toFloat().coerceIn(0f, 1f), "${kotlin.math.round((time - start).coerceAtLeast(0.0) * 10) / 10}s", playing,
                    { if (!playing) { if (time < start || time >= end - 0.05) onSeek(start); stopAt = end }; onPlay() }) { onSeek(start + it * (end - start)) }
            }) { scope.launch { levelled(host, host.resolve(timeline, spinning.source), TimelineModel.sourceTime(spinning, (time - start).coerceIn(0.0, spinning.duration)), s)?.let { spin(spinning.copy(rotate = it), tools.spinAll) } } })
        return
    }

    val panelBody: @Composable (Panel) -> Unit = { opened ->
        MobilePanel(opened, host, timeline, selected, time, playing, onSeek,
            { if (opened == Panel.TRANSITION && !playing) request++ else onPlay() }, ::edit,
            onTransition = { id -> setTransition { it.copy(transition = id) } }, onSoon = ::soon,
            onSeconds = { v -> if (timeline.clips.getOrNull(selected)?.transitionSeconds != v) setTransition { it.copy(transitionSeconds = v) } },
            onReset = { setTransition { it.copy(transition = "", transitionSeconds = Transitions.SECONDS) } },
            onCancel = ::cancel, onDone = ::done, modifier = Modifier.fillMaxSize(), voice = voicePick, onVoiceRemoved = { voicePick = -1 })
    }
    // ---- desktop ka menu aur timeline ke upar ki patti ----
    val overlayPicked = overlay in timeline.overlays.indices
    // phone: chunne se playhead nahi hilta, isliye chuni clip playhead ke neeche na bhi ho sakti hai: tab doosri clip na kate
    val clipHere = wide || overlayPicked || selected !in timeline.clips.indices || TimelineModel.sceneAt(timeline, time) == selected
    fun splitNow() {
        if (words.picked != null) return words.split(cutAt(words::canSplit))
        if (fxPicked) return edit(FxTrack.split(timeline, fxs.pick, cutAt { FxTrack.canSplit(timeline, fxs.pick, it) }))
        if (!clipHere && voicePick !in timeline.voices.indices) return
        if (overlayPicked) edit(TimelineModel.splitOverlay(timeline, overlay, cutAt { TimelineModel.canSplitOverlay(timeline, overlay, it) }))
        else if (voicePick in timeline.voices.indices) edit(Voices.split(timeline, voicePick, cutAt { Voices.canSplit(timeline, voicePick, it) }))
        else edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) }))
    }
    val canSplitNow = if (words.picked != null) words.canSplit(time) else if (fxPicked) FxTrack.canSplit(timeline, fxs.pick, time) else if (overlayPicked) TimelineModel.canSplitOverlay(timeline, overlay, time) else if (voicePick in timeline.voices.indices) Voices.canSplit(timeline, voicePick, time) else clipHere && TimelineModel.canSplit(timeline, time)
    val clipPicked = selected in timeline.clips.indices
    val everything = allPicked && timeline.clips.isNotEmpty()
    // desktop: chuna hua text / effect / transition / preset (tab clip, overlay, awaaz kuchh chuna nahi hota)
    val free = !everything && !overlayPicked && !clipPicked && voicePick !in timeline.voices.indices
    val part = if (wide && free) DeskLayout.part?.takeIf { it.on(timeline) } else null
    if (wide) {
        LaunchedEffect(free) { if (!free) DeskLayout.part = null }
        DisposableEffect(Unit) { onDispose { DeskLayout.part = null; BeatCache.every = 1; BeatCache.tune(0.5f) } }
    }
    fun pickPart(p: Picked) {
        allPicked = false; voicePick = -1; onOverlay(-1); onPicked(-1)
        tools.dim = null; tools.pace = null; tools.masking = null; tools.loud = null; tools.anims = null; effects = null; sheet = null; tools.fxSheet = 0
        DeskLayout.part = p; DeskLayout.inspector = true
    }
    /** Timeline par us cheez par click: playhead wahan na ho to le jao, taaki preview me dikhe. */
    fun showPart(p: Picked) {
        pickPart(p)
        val c = current.present.clips.getOrNull(p.clip) ?: return
        val first = TimelineModel.starts(current.present)[p.clip]
        val look = if (p.part == Part.TEXT) c.texts.getOrNull(p.line)?.style else null
        val from = first + (look?.from ?: 0.0); val till = first + (look?.till?.takeIf { it > 0 } ?: c.duration)
        if (p.part == Part.TRANSITION) onSeek(first + 0.01) else if (time < from || time >= till) onSeek(from + 0.01)
    }
    val canDelete = words.picked != null || part?.full(timeline) == true || everything || overlayPicked || voicePick in timeline.voices.indices || clipPicked && timeline.clips.size > 1
    fun deleteNow() {
        if (words.picked != null) return words.remove()
        if (fxPicked) { edit(FxTrack.remove(timeline, fxs.pick)); fxs.pick = -1; return }
        if (part != null) { if (part.full(timeline)) { edit(part.remove()(timeline)); DeskLayout.part = null }; return }
        if (everything) {
            // ek bhi patti par tala ho to kuchh na hatao: aadha hatna sabse bura
            if (timeline.videoLocked || timeline.overlays.any { it.locked } || timeline.voices.any { it.locked }) return host.message(s.deskNotes.substringBefore('|'))
            edit(timeline.copy(clips = emptyList(), overlays = emptyList(), voices = emptyList(), captions = emptyList())); allPicked = false
        }
        else if (overlayPicked) { edit(TimelineModel.deleteOverlay(timeline, overlay)); onOverlay(-1) }
        else if (voicePick in timeline.voices.indices) { edit(Voices.delete(timeline, voicePick)); voicePick = -1 }
        else if (clipPicked) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
    }
    fun duplicateVoice() {
        val copy = Voices.duplicate(timeline, voicePick)
        if (copy == null) host.message(s.noRoom) else { edit(copy); voicePick = copy.voices.lastIndex }
    }
    fun duplicateNow() {
        if (words.picked != null) return words.copyLine()
        if (fxPicked) { edit(FxTrack.duplicate(timeline, fxs.pick)); fxs.pick = timeline.fx.size; return }
        if (part != null) {
            // naya text thoda neeche, wahi chuna hua
            if (part.part == Part.TEXT) timeline.clips[part.clip].let { c ->
                val all = TextRich.pin(c.texts, timeline.format)
                val copy = all[part.line].styled { it.copy(x = it.x ?: .5, y = ((it.y ?: .5) + .08).let { y -> if (y > .95) .1 else y }) }
                edit(TimelineModel.update(timeline, part.clip, c.copy(texts = all + copy))); DeskLayout.part = part.copy(line = all.size)
            }
            return
        }
        if (everything) edit(Pieces.all(timeline).paste(timeline, timeline.clips.size, timeline.totalSeconds))
        else if (overlayPicked) { edit(TimelineModel.duplicateOverlay(timeline, overlay)); onOverlay(timeline.overlays.size) }
        else if (voicePick in timeline.voices.indices) duplicateVoice()
        else if (clipPicked) edit(TimelineModel.duplicate(timeline, selected))
    }
    // ---- cut / copy / paste (doosre project me bhi chale: file ka poora path saath) ----
    fun copyNow() {
        if (part != null) return soon()
        val taken = if (everything) Pieces.all(timeline) else if (overlayPicked) Pieces.overlay(timeline, overlay) else if (voicePick in timeline.voices.indices) Pieces.voice(timeline, voicePick) else Pieces.clip(timeline, selected)
        if (taken.isEmpty) return
        EditClipboard.put(taken) { host.resolve(timeline, it) }
        if (!wide) host.message(s.prop(Prop.COPIED))
    }
    /** Playhead wala pal rok do: chune overlay ka, warna playhead wali clip ka. */
    fun freezeNow() {
        val at = if (overlayPicked) 1 to overlay else 0 to if (!wide && clipPicked) selected else TimelineModel.sceneAt(timeline, time)
        // phone: chuni cheez playhead ke neeche na ho to pehle us par jao
        val time = (if (wide) null else timeline.span(at)?.let { enter(time, it.first, it.second) })?.also(onSeek) ?: time
        val (source, second) = Freeze.moment(timeline, at, time)?.takeIf { video(it.first) } ?: return videoOnly()
        val path = host.resolve(timeline, source) ?: return
        if (playing) onPlay()
        val before = timeline
        scope.launch {
            val still = host.still(path, second)
            if (current.present != before) return@launch   // is beech kuch aur badal gaya
            val (next, index) = still?.let { Freeze.put(before, at, time, it) } ?: return@launch host.message(if (still == null) s.prop(Prop.FZ_FAILED) else s.noRoom)
            edit(next)
            if (at.first == 1) onOverlay(index) else onPicked(index)
            val length = if (at.first == 1) next.overlays[index].duration else next.clips[index].duration
            host.message(s.prop(Prop.FZ_DONE).replace("%s", length.toString().removeSuffix(".0")))
        }
    }
    /** Playhead wala asli frame (bina effect, text ke) phone ki gallery me photo bankar. */
    fun saveFrameNow() {
        val (source, second) = Freeze.photo(timeline, if (overlayPicked) overlay else -1, time) ?: return host.message(s.emptyHint)
        if (playing) onPlay()
        scope.launch {
            val saved = host.resolve(timeline, source)?.let { host.saveFrame(it, second) } == true
            host.message(s.prop(if (saved) Prop.FRAME_SAVED else Prop.FRAME_FAILED))
        }
    }
    fun pasteNow() {
        val now = current.present
        val taken = EditClipboard.take { host.resolve(now, it) }
        if (taken.isEmpty) return
        if (taken.clips.isEmpty() && now.clips.isEmpty()) return host.message(s.emptyHint)
        val index = if (clipPicked) selected + 1 else insertAt(now, time)
        val next = taken.paste(now, index, time)
        if (next == now) return host.message(s.noRoom)
        edit(next)
        when {
            taken.clips.isNotEmpty() -> { onOverlay(-1); onPicked(index); onSeek(TimelineModel.starts(next)[index]) }
            next.overlays.size > now.overlays.size -> onOverlay(next.overlays.lastIndex)
            else -> { onPicked(-1); onOverlay(-1); voicePick = next.voices.lastIndex }
        }
    }
    /** Baaki cheezein bhi saath khiskein, chahe "jude" band ho. */
    fun rippleNow() {
        if (part != null || !clipPicked || everything || overlayPicked || voicePick >= 0) return deleteNow()
        edit(TimelineModel.delete(timeline.copy(linked = true), selected).copy(linked = timeline.linked)); onPicked(-1)
    }
    fun setExport(chosen: ExportSettings) {   // har badlav turant preview par; undo me nahi. 9:16 / 16:9 chunne par poora timeline usi roop me
        val code = chosen.encode()
        // phone: naya ratio = timeline bhi usi roop me (`stage`); sirf bitrate jaisa badla ho to roop na chhede
        val format = if (wide) chosen.format(timeline.format) else if (chosen.ratio != ExportSettings.parse(timeline.export).ratio) chosen.stage(timeline.format) else timeline.format
        if (timeline.export != code || timeline.format != format) onHistory(current.copy(present = timeline.copy(export = code, format = format)))
    }
    fun setVoice(i: Int, v: Voice) { val now = current.present; edit(now.copy(voices = now.voices.mapIndexed { k, o -> if (k == i) v else o })) }
    fun newScene() { edit(timeline.copy(clips = timeline.clips + Clip())) }
    /** Phone: clip ke tools ki khuli sheet (design M101–M150). 0 = koi nahi. */
    fun toolNow(): Int {
        if (wide || voice) return 0
        val clip = selected in timeline.clips.indices
        val over = overlay in timeline.overlays.indices
        return when {
            panel == Panel.FILTERS && clip -> 1
            panel == Panel.TRANSITION && clip -> 2
            sheet?.first == OverlayTool.FILTERS && over -> 3
            effects?.first == 1 && clip -> 4
            effects?.first == 2 && over -> 5
            tools.dim != null && (over || clip) -> if (tools.adjusting) 6 else 7
            tools.masking != null && aim != null -> 8
            tools.loud != null -> 9
            tools.pace != null -> 10
            work.job != null -> 11 + work.job!!.work.ordinal
            words.speaking in timeline.words.indices -> 58
            words.writing?.popup == true -> 17
            audio.open != 0 -> 18 + audio.open
            layers.open != 0 -> 20 + layers.open
            pro.open != 0 -> 22 + pro.open
            fxs.base != null -> 31
            fxs.aim != null -> 36
            fxs.keying != null -> 57
            tools.swapping != null -> 59
            draws.open -> 35
            tools.anims != null && (over || clip) -> 32
            else -> 0
        }
    }
    /** Filters / Presets / Adjust wala popup khula hai? */
    fun looking() = toolNow().let { it == 1 || it == 3 || it == 6 && tools.adjusting || it == 22 + PRO_MORE && tools.look != null || it == 31 && fxs.look }
    /** Phone: popup kis cheez par chal raha hai (`MINI_*`, kaunsi); null = poora project. */
    fun workingOn(): Pair<Int, Int>? = when (toolNow()) {
        in 1..8, 10, 21, 22, 32 -> aim
        9 -> tools.loud?.let { (when (it.first) { 0 -> MINI_CLIP; 1 -> MINI_OVERLAY; else -> MINI_VOICE }) to it.second }
        in 11..16 -> work.job?.takeIf { it.work != Work.ORDER }?.let { (when (it.kind) { 0 -> MINI_CLIP; 1 -> MINI_VOICE; else -> MINI_OVERLAY }) to it.index }
        17 -> words.writing?.takeIf { it.word >= 0 }?.let { MINI_WORD to it.word }
        else -> aim.takeIf { pro.open == PRO_KEYS || pro.open == PRO_MORE || pro.open == PRO_TRACKS || pro.open == PRO_LAYERS }
    }
    val popupOpen = !wide && toolNow() != 0
    /** ▶ kitna hissa chalaye: transition ke aas-paas, ya chuni cheez; null = poora project. */
    fun loopPart(): Pair<Double, Double>? {
        if (!popupOpen) return null
        if (toolNow() == 2) return if (selected > 0) Transitions.window(timeline, selected, .5) else timeline.span(0 to selected)?.let { it.first to it.first + it.second }
        return workingOn()?.let { timeline.miniSpan(it) }?.let { it.first to it.first + it.second }
    }
    // loop shuru par laut raha ho to player pal bhar ruka hota hai: tab bhi dabana = roko
    fun playPart() { val part = loopPart(); if (loop.on && !playing) loop.stop() else if (playing || part == null) onPlay() else { stopAt = null; loop.start(part, time) } }
    LaunchedEffect(time, playing) { loop.tick(loopPart(), time, playing) }
    LaunchedEffect(popupOpen, toolNow(), workingOn()) { loop.stop() }
    // ---- Draw tool ----
    fun cancelDraw() { draws.base?.let(onHistory); draws.close() }
    /** `at` = purani drawing (overlay) dobara badlo, -1 = nayi. */
    fun openDraw(at: Int) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        val o = timeline.overlays.getOrNull(at)
        if (o == null) { voicePick = -1; fxs.pick = -1; onPicked(-1); onOverlay(-1); return draws.begin(current) }
        enter(time, o.start, o.duration)?.let(onSeek)
        val was = current.present
        scope.launch {
            val saved = host.resolve(was, o.source)?.let { host.readText(Drawing.notes(it)) }?.let(Drawing::parse) ?: return@launch host.message(s.prop(Prop.DRAW_NAMES).split(',')[8])
            if (current.present != was) return@launch
            draws.begin(current, at, saved)
            onHistory(current.copy(present = was.copy(overlays = was.overlays.mapIndexed { i, x -> if (i == at) x.copy(hidden = true) else x })))   // banate waqt purani upar na dikhe
        }
    }
    /** Drawing ki files banao aur timeline par rakho; kuchh na bana ho to jaisa tha. */
    fun finishDraw() {
        val base = draws.base ?: return
        if (draws.busy) return
        val at = draws.editing; val was = draws.was; val inks = draws.inks; val inside = draws.inside; val t = base.present; val here = time
        val (w, h) = FrameSize.of(t.format)
        draws.busy = true
        scope.launch {
            val made = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { drawn(inks, w, h, inside)?.let { d -> Triple(org.droidhubworld.timeline.preview.pngBytes(d.picture), org.droidhubworld.timeline.preview.pngBytes(d.map), d.box) } }
            if (made == null) { onHistory(if (at >= 0) base.push(TimelineModel.deleteOverlay(t, at)) else base); if (at >= 0) onOverlay(-1); return@launch draws.close() }
            val (picture, map, box) = made
            val id = List(10) { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")   // har baar nayi file: Undo purani dikhaye
            val path = host.saveDrawing(Drawing.file(id, inside), picture, map, Drawing.write(Drawing.Saved(box, inside, inks)))
            if (path == null) { draws.busy = false; return@launch host.message(s.prop(Prop.DRAW_NAMES).split(',')[8]) }
            val x = box.x + box.w / 2; val y = box.y + box.h / 2
            if (at >= 0) {
                // khiskayi ya badi ki hui drawing wahin rahe
                val next = TimelineModel.setOverlay(t, at, t.overlays[at].let { o ->
                    if (was == null || inside || Drawing.isInside(o.source)) o.copy(source = path, x = x, y = y, width = box.w, animOut = o.animOut.ifEmpty { if (inside) "fade" else "" })
                    else { val k = o.width / was.w; o.copy(source = path, x = o.x + (x - was.x - was.w / 2) * k, y = o.y + (y - was.y - was.h / 2) * k, width = box.w * k) } })
                onHistory(base.push(next)); draws.close()
            } else {
                val added = TimelineModel.addOverlay(t, path, here, box.w); val k = added.overlays.lastIndex
                onHistory(base.push(TimelineModel.setOverlay(added, k, added.overlays[k].copy(x = x, y = y, animIn = Drawing.ORDER, animSeconds = 1.5, animOut = if (inside) "fade" else ""))))
                draws.close(); onOverlay(k); onPicked(-1)
            }
        }
    }
    /** Khuli tool sheet ko ✓ ki tarah band karo (upar ke button dabane par). */
    fun finishTool() {
        if (toolNow() == 0) return words.leave()
        if (panel != null) done()
        sheet = null; effects = null; tools.dim = null; tools.masking = null; tools.loud = null; tools.pace = null; tools.anims = null; tools.swapping = null; fxs.base = null; fxs.keying = null; fxs.aim = null
        words.leave()
        if (draws.open) finishDraw()
        audio.close(); layers.close(); pro.close()
        if (work.job?.work == Work.ORDER) work.finishOrder() else if (work.job != null) work.closeWork(true)
    }
    /** Phone: Sound / Voiceover sheet. */
    fun openAudio(kind: Int, tab: Int = 0) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        audio.show(kind, current, voicePick, tab)
        onPicked(-1); onOverlay(-1)
    }
    /** Popup ne khud jo cheez chuni (kuch chuna nahi tha): band hote hi chhod do, warna main menu ki jagah clip ke tool dikhte hain. */
    var lent by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(pro.open, layers.open) { val was = lent; if (pro.open == 0 && layers.open == 0 && was != null) { lent = null; if (aim == was) { onPicked(-1); onOverlay(-1) } } }
    /** Phone: Overlay / Sticker sheet, `tab` par. */
    fun openLayers(kind: Int, tab: Int) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        timeline.overlays.getOrNull(overlay)?.let { enter(time, it.start, it.duration)?.let(onSeek) }
        lent = if (aim != null) null else layerAt(timeline, -1, kind == LAYER_STICKER).takeIf { it >= 0 }?.let { 1 to it }
        layers.show(kind, current, tab)
        onPicked(-1)
    }
    /** Phone: Captions, Background, Ratio, Keyframe, Multi-track ya Beats ki sheet, `tab` par. */
    fun openPro(kind: Int, tab: Int = 0) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        lent = if (aim != null) null else when (kind) { PRO_KEYS, PRO_MORE -> 0 to TimelineModel.sceneAt(timeline, time); PRO_TRACKS -> timeline.overlays.indexOfLast { it.shows(time) }.let { if (it >= 0) 1 to it else 0 to TimelineModel.sceneAt(timeline, time) }; else -> null }
        if (playing) onPlay()
        voicePick = -1
        // keyframe chuni cheez par lagte hain; kuch na chuna ho to playhead wali clip
        if (kind == PRO_KEYS && aim == null || kind == PRO_MORE && (aim == null || aim.first == AIM_WORD)) onPicked(TimelineModel.sceneAt(timeline, time))
        else if (kind == PRO_KEYS || kind == PRO_MORE) enter(time, aimStart, aimLength)?.let(onSeek)
        else if (kind == PRO_TRACKS && aim == null) timeline.overlays.indexOfLast { it.shows(time) }.let { if (it >= 0) onOverlay(it) else onPicked(TimelineModel.sceneAt(timeline, time)) }
        else if (kind != PRO_KEYS && kind != PRO_TRACKS && kind != PRO_MORE && kind != PRO_LAYERS) { onPicked(-1); onOverlay(-1) }
        pro.show(kind, current, tab)
    }
    suspend fun collagePiece(t: Timeline, c: Clip) = Collage.Piece(c, host.resolve(t, c.source)?.let { frameShape(host, it, c.start) } ?: (9f / 16))
    fun collageLink() = ProLink(host, current, { pushNow(it) }, timeNow, onSeek, null, {}, {}, {}, {})
    /** Collage kholo: pehle template chuno, phir preview ke block bharo. `picked` pehle se ho (Home) to usi ginti ka grid. Collage `onto` par banta hai, ✕ par abhi wali timeline wapas. */
    fun openCollage(picked: List<Clip> = emptyList(), onto: Timeline = current.present) {
        if (picked.size > Collage.MOST) host.message(s.prop(Prop.COLLAGE_NAMES).split(',')[7])
        if (playing) onPlay()
        scope.launch {
            val pieces = picked.take(Collage.MOST).map { collagePiece(onto, it) }
            pro.grid = Collage.GRIDS.indexOfFirst { it.size == pieces.size.coerceAtLeast(2) }.takeIf { pieces.isNotEmpty() } ?: -1
            pro.pieces = pieces; pro.shape = ""; pro.gap = .01; pro.from = if (onto.clips.isEmpty()) 0.0 else time; pro.span = 0.0 to 0.0
            finishTool(); voicePick = -1; onPicked(-1); onOverlay(-1)
            pro.onto = onto
            pro.show(PRO_COLLAGE, current, 0)
            if (pieces.isNotEmpty()) collageLink().collage(pro)
        }
    }
    /** Preview ka block `k` dabaya: chooser, jitne block utni cheezein; bhare hue pehle se chune. */
    fun fillBlock(k: Int) {
        val n = pro.cells.size; val grid = pro.grid; val had = pro.pieces; val here = had.take(n).filterNotNull()
        scope.launch {
            // ek hi cheez do block me ho to utne block chooser me nahi ginte
            val chosen = here.map { it.clip.source }.distinct()
            val got = host.choose(current.present, n - (here.size - chosen.size), chosen, had.filterNotNull().map { it.clip.source }.distinct(), had.getOrNull(k)?.clip?.source) ?: return@launch
            if (got.isEmpty() || pro.open != PRO_COLLAGE || pro.grid != grid) return@launch   // Cancel
            val answer = got.map { c -> here.firstOrNull { it.clip.source == c.source } ?: collagePiece(current.present, c) }
            pro.pieces = Collage.settle(had, n, k, answer) { a, b -> a.clip.source == b.clip.source }
            collageLink().collage(pro)
        }
    }
    /** Home ka demo roop (`Looks`): "id|shabd". Tasveer ka aakar yahin pata chalta hai, isliye sajawat editor khulte hi; Undo par saadi clips. */
    fun makeLook(ask: String) {
        val id = ask.substringBefore('|')
        scope.launch {
            val pieces = timeline.clips.map { c -> Collage.Piece(c, host.resolve(timeline, c.source)?.let { frameShape(host, it, c.start) } ?: (9f / 16)) }
            // "recipe:<Kind>|shabd|second": tutorial dekhkar bana roop (`Recipes`)
            val recipe = Recipes.Kind.entries.firstOrNull { id == RECIPE + it.name }
            if (recipe == null && pieces.size < (Looks.ALL.firstOrNull { it.id == id }?.least ?: 1)) host.message(s.prop(Prop.COLLAGE_NAMES).split(',')[6])
            val said = ask.substringAfter('|', "")
            val built = if (recipe == null) Looks.build(id, pieces, said, timeline.format)
                else Recipes.build(recipe, pieces, said.substringBeforeLast('|'), said.substringAfterLast('|').toDoubleOrNull() ?: 5.0, timeline.format).let { b -> val end = b.totalSeconds
                    b.copy(voices = timeline.voices.filter { it.start < end - .1 }.map { it.copy(duration = minOf(it.duration, end - it.start)) }, shelf = timeline.shelf, export = timeline.export, clips = if (timeline.voices.isEmpty()) b.clips else b.clips.map { it.copy(volume = 0.0, preMute = 1.0) }) }
            // tasveer frame me aate hi camera ki awaaz
            val click = if (recipe == Recipes.Kind.FRAME && built.clips.size > 1) host.sounds().firstOrNull { org.droidhubworld.timeline.ui.mobile.CLICK in it.path } else null
            val ready = if (click == null) built else built.copy(voices = built.voices + Voice(click.path, start = built.clips[0].duration, duration = minOf(click.seconds, built.clips[1].duration), total = click.seconds, lane = (built.voices.maxOfOrNull { it.lane } ?: -1) + 1))
            jobs.look(ready) {
                val next = current.push(ready); pushNow(next)
                // haath se likha naam: seedha Draw, "andar video" chalu, moti kalam
                if (id == "write") { draws.begin(next); draws.inside = true; draws.size = .09f; draws.tab = 0; draws.brush = "pen" }
            }
        }
    }
    // Home ke template se khula ho to uska panel saamne (phone par preset laga hua hi dikhta hai)
    LaunchedEffect(Unit) {
        val ask = StartPanel.take()
        if (ask?.startsWith(StartPanel.LOOK) == true) makeLook(ask.removePrefix(StartPanel.LOOK)) else when (ask) {
            StartPanel.CAPTIONS -> if (wide) DeskLayout.open(Dock.TEXT, 1) else openPro(PRO_CAPTIONS)
            StartPanel.PEOPLE -> jobs.people()
            StartPanel.PRESETS -> if (wide) DeskLayout.open(Dock.PRESETS, 1)
            StartPanel.COLLAGE -> if (!wide) openCollage(timeline.clips, timeline.copy(clips = emptyList()))
        }
    }
    val dismiss = remember { DismissStack() }
    // phone aur desktop dono yahi tukde lagate hain (sirf jagah alag)
    val stage: @Composable BoxScope.() -> Unit = {
                preview(Modifier.fillMaxSize())
                words.posing = pro.base.takeIf { pro.open == PRO_KEYS }
                if (tools.masking == null) TextStage(words, timeline, time)
                if (draws.open || words.drop >= 0) {
                    val at = TimelineModel.sceneAt(timeline, time); val c = timeline.clips.getOrNull(at)
                    val path = c?.let { host.resolve(timeline, it.source) }
                    val under = if (c != null && !video(c.source)) rememberPicture(host, path) else rememberFrame(host, path, c?.let { TimelineModel.sourceTime(it, (time - TimelineModel.starts(timeline)[at]).coerceAtLeast(0.0)) } ?: 0.0, full = true)
                    if (words.drop >= 0 || draws.dropping) {
                        if (words.drop < 0) DrawStage(draws, timeline, under)
                        // text dikhta rahe; rang wahi jo parde par us jagah clip ka hai (kaat, zoom, filter ke baad)
                        val local = c?.let { time - TimelineModel.starts(timeline)[at] } ?: 0.0; val shape = rememberShape(host, timeline, c)
                        Dropper(under, "", false, { hex -> if (words.drop >= 0) words.paint(words.drop, hex) else { draws.color = hex; draws.erase = false } }, Modifier.matchParentSize().zIndex(.5f), clear = true, where = { p, box ->
                            val area = androidx.compose.ui.geometry.Size(box.width.toFloat(), box.height.toFloat()); val ratio = FrameSize.ratio(timeline.format)
                            val frame = org.droidhubworld.timeline.ui.mobile.fitted(org.droidhubworld.timeline.ui.mobile.fitted(area, ExportSettings.parse(timeline.export).shape(timeline.format)), ratio)
                            if (c == null || under == null) null else Framing.spot(c, shape ?: (under.width.toFloat() / under.height), frame.width, frame.height, Keys.value(Keys.parse(c.keys), local))
                                .inverse(p.x - (area.width - frame.width) / 2, p.y - (area.height - frame.height) / 2).let { (u, v) -> androidx.compose.ui.geometry.Offset((u * under.width).toFloat(), (v * under.height).toFloat()) }
                        }, shown = { ink -> ink.through(c?.let { Effects.color(Filters.look(it), it.motion, local, it.strength) }) })
                    }
                    else DrawStage(draws, timeline, under)
                }
                if (looking()) org.droidhubworld.timeline.ui.mobile.CompareButton(s.prop(Prop.LOOK_COMPARE), Modifier.align(Alignment.BottomStart).zIndex(2f).padding(10.dp))
                // export aur ⋮ preview ke upar daayen (alag patti nahi)
                // koi bhi popup khula to dono upar sarak kar chhip jate hain, band hote hi wapas (user, 29 disambar): preview poora dikhe
                val clear = !voice && !full && panel == null && toolNow() == 0 && !tools.exportOpen && !dismiss.outsideCloses
                if (!wide) TopSlide(clear, Modifier.align(Alignment.TopEnd).zIndex(1f)) {   // chuni clip ki ungli wali parat ke upar, warna button dabte hi nahi
                    fun after(run: (() -> Unit)?): (() -> Unit)? = run?.let { { finishTool(); it() } }
                    MobileTopBar(after(onSave), current.dirty, canExport, { finishTool(); if (playing) onPlay(); tools.ratioOnly = false; tools.exportOpen = true }, after(onNew), autoSave, onAutoSave, onBack = after(onBack), onMedia = after { scope.launch { host.manageMedia(current.present).takeIf { it.isNotEmpty() }?.let { add(it) } } },
                        onTemplate = if (host.canTemplate && timeline.clips.isNotEmpty()) after { if (playing) onPlay(); TemplateAsk.open = current.present } else null,
                        onFrame = if (host.canSaveFrame && timeline.clips.isNotEmpty()) after(::saveFrameNow) else null,
                        onRec = { if (org.droidhubworld.timeline.debug.EditorLog.recording) testStop() else if (host.canTest) { finishTool(); if (playing) onPlay(); TestDesk.open = true } else org.droidhubworld.timeline.debug.EditorLog.start(timeline) })
                }
                // popup ke bahar (preview par) dabane se sabse upar wala popup band
                if (dismiss.outsideCloses && !draws.open && words.writing == null && !audio.recording && layers.open == 0 && !pro.touching && !pro.dropping) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
                if (pro.dropping || wide && DeskLayout.dropping) {
                    fun colored(hex: String) = current.present.let { t -> t.copy(canvas = CanvasBack.color(hex, CanvasBack.parse(CanvasBack.switched(t.canvas, true))?.opacity ?: 100)) }
                    val starts = TimelineModel.starts(timeline)
                    val at = starts.indexOfLast { it <= time + 1e-6 }.coerceAtLeast(0)
                    val dropClip = timeline.clips.getOrNull(at)
                    val dropPath = dropClip?.let { host.resolve(timeline, it.source) }
                    val dropFrame = if (dropClip != null && !Overlay(dropClip.source).isVideo) rememberPicture(host, dropPath)
                        else rememberFrame(host, dropPath, dropClip?.let { TimelineModel.sourceTime(it, (time - starts[at]).coerceAtLeast(0.0)) } ?: 0.0, full = true)
                    Dropper(dropFrame, if (wide) s.prop(Prop.DROPPER_HINT) else "", wide, { hex ->
                        if (wide) { edit(colored(hex)); rememberColor(host, hex); DeskLayout.dropping = false }
                        else pro.base?.let { onHistory(it.push(colored(hex))) }
                    }, Modifier.matchParentSize())
                }
                val shot = aim?.let { (kind, i) ->
                    if (kind == AIM_WORD) null else if (kind == 1) rememberOverlayPicture(host, timeline, timeline.overlays[i].source)
                    else rememberFrame(host, host.resolve(timeline, timeline.clips[i].source), timeline.clips[i].start)
                }
                val aimKey = Keys.value(Keys.parse(aimKeys), local)
                /** Chuni cheez ki poori tasveer frame par kahan hai (`key` = us pal ka keyframe). */
                fun spot(w: Float, h: Float, key: Key = aimKey): Framing.Spot {
                    // text: frame jitna dabba, beech text par (mask aur keyframe isi ke hisaab se)
                    if (aim?.first == AIM_WORD) return Words.pivot(timeline, aim.second).let { (x, y) -> Framing.Spot(((x + key.x) * w).toFloat(), ((y + key.y) * h).toFloat(), w * key.scale.toFloat(), h * key.scale.toFloat(), key.turn.toFloat()) }
                    val ratio = shot?.let { it.width.toFloat() / it.height } ?: (w / h)
                    return if (aim?.first == 1) Framing.spot(timeline.overlays[aim.second], ratio, w, h, key) else Framing.spot(timeline.clips[aim!!.second], ratio, w, h, key)
                }
                /** Uska dikhne wala (kata) hissa, frame ki unchai 1 maan kar. */
                fun boxed(key: Key = aimKey) = Framing.box(spot(FrameSize.ratio(timeline.format), 1f, key), if (aim?.first == AIM_WORD) null else if (aim?.first == 1) timeline.overlays[aim.second].crop else timeline.clips[aim!!.second].crop)
                /** Keyframe ka khiskav kahan tak: cheez charon taraf poori bahar ja sake. */
                fun keyRoom(key: Key): Pair<ClosedFloatingPointRange<Double>, ClosedFloatingPointRange<Double>> {
                    val (w, h) = FrameSize.within(timeline.format, 1600f)
                    val at = spot(w, h, key.copy(x = 0.0, y = 0.0))
                    val (x, y) = Framing.reach(at.w, at.h, at.turn.toDouble(), w, h)
                    val dx = (at.cx / w).toDouble(); val dy = (at.cy / h).toDouble()
                    return (x.start - dx..x.endInclusive - dx) to (y.start - dy..y.endInclusive - dy)
                }
                // desktop: Inspector ka Mask tab khula ho to rekhayein; har khinchna apna ek Undo
                val masks = if (wide) aimMask.isNotEmpty() && DeskLayout.inspector && DeskLayout.inspect == Inspect.MASK && !playing && !voice && panel == null else tools.masking != null
                if (pro.open == PRO_COVER) CoverStage(pro, timeline.format)
                if (pro.open == PRO_COLLAGE && !playing && (pro.span.second == 0.0 || time in pro.span.first..pro.span.first + pro.span.second)) CollageStage(pro, timeline.format, ExportSettings.parse(timeline.export).shape(timeline.format)) { fillBlock(it) }
                if (!playing && (pro.open == PRO_RATIO || pro.open == PRO_BEATS || pro.open == PRO_COLLAGE)) ToolFrame(ExportSettings.parse(timeline.export).shape(timeline.format))
                else if ((toolNow() in 1..16 || pro.open == PRO_KEYS) && aim?.first == 0 && !playing) ToolFrame(FrameSize.ratio(timeline.format), boxed())
                if (masks && !aimOff && aim != null && (shot != null || aim.first == AIM_WORD)) MaskGuide(MaskKeys.now(aimMask, local), timeline.format, { w, h -> spot(w, h) }, { setMask(it) }, Modifier.matchParentSize(), onStart = { if (wide) tools.masking = aim to current }, phone = !wide, keyed = MaskKeys.moving(aimMask)) { PhoneFeel.buzz(host) }
                else if (aimOff) Unit
                // Overlay sheet ka Mask tab: preview par rekhayein khincho
                else if (layers.masking && aim?.first == 1 && !playing && shot != null) MaskGuide(MaskKeys.now(aimMask, local), timeline.format, { w, h -> spot(w, h) },
                    { v -> layers.base?.let { onHistory(it.push(timeline.copy(overlays = timeline.overlays.mapIndexed { k, o -> if (k == overlay) o.copy(mask = MaskKeys.put(aimMask, local, v)) else o }))) } },
                    Modifier.matchParentSize(), phone = true, keyed = MaskKeys.moving(aimMask)) { PhoneFeel.buzz(host) }
                else if (toolNow() != 0 && !pro.touching) Unit   // sheet khuli: preview par ungli ke kaam band
                else if (aim != null && aim.first != AIM_WORD && (aimKeys.isNotEmpty() || pro.open == PRO_KEYS) && inside && !playing && !voice && panel == null) {
                    val hold = remember { KeyHold() }
                    KeyDrag(timeline.format,
                    onStart = { dragBase = pro.base ?: current; dragged = current.present; hold.start(Keys.value(Keys.parse(aimKeys), local)) },
                    onDrag = { dx, dy, zoom, turn ->
                        val base = dragBase
                        val t = dragged
                        if (base != null && t != null) {
                            val to = hold.move(dx, dy, zoom, turn, ::keyRoom, if (wide) null else Size(FrameSize.ratio(timeline.format), 1f), { k -> boxed(k) }) { PhoneFeel.buzz(host) }
                            val next = t.withKeys(aim) { keys -> Keys.set(keys, local) { it.copy(x = to.x, y = to.y, scale = to.scale, turn = to.turn) } }
                            dragged = next
                            onHistory(base.push(next))
                        }
                    }, modifier = Modifier.matchParentSize(), onEnd = hold::end)
                    StageGuide(FrameSize.ratio(timeline.format), wide, hold.snap, if (hold.active) kotlin.math.round(hold.held.scale * 100).toInt() else null,
                        kotlin.math.round(hold.held.turn).toInt(), frame = aim.first == 0, box = boxed(aimKey))
                }
                // chuni main clip: preview par seedha pinch (zoom in / out) aur khinch (khiskav); beech par chipakta hai, rekhayen dikhti hain
                // phone: chuni clip abhi dikh rahi ho tabhi (playhead kahin aur ho to anjaane me chhupi clip na badle)
                else if (aim != null && aim.first == 0 && !playing && !voice && panel == null && (wide || tools.masking == null && TimelineModel.sceneAt(timeline, time) == aim.second)) {
                    val stage = FrameSize.ratio(timeline.format)
                    var snap by remember { mutableStateOf(0) }   // 1 = beech khada, 2 = beech aada, 4 = zoom 1x
                    var loose by remember { mutableStateOf(Offset.Zero) }
                    var looseZoom by remember { mutableStateOf(1.0) }   // bina chipke wala zoom: warna 1x se dheere nikal hi nahi pate
                    var looseTurn by remember { mutableStateOf(0.0) }
                    var felt by remember { mutableStateOf(-1) }   // pichhle pal ke flags (-1 = gesture abhi shuru)
                    var pinching by remember { mutableStateOf(false) }
                    KeyDrag(timeline.format,
                        onStart = { pinching = true; dragBase = current; dragged = current.present; felt = -1; looseZoom = timeline.clips[aim.second].zoom; looseTurn = timeline.clips[aim.second].rotate.toDouble(); loose = Place.parse(timeline.clips[aim.second].place).let { Offset(it.x.toFloat(), it.y.toFloat()) } },
                        onDrag = { dx, dy, pinch, twist ->
                            val base = dragBase; val t = dragged
                            val c = t?.clips?.getOrNull(aim.second)
                            if (base != null && t != null && c != null) {
                                looseZoom = (looseZoom * pinch).coerceIn(0.3, 4.0)
                                var z = looseZoom
                                var flags = 0
                                if (z in 0.975..1.025) { z = 1.0; flags = flags or 4 }
                                val mw = shot?.let { it.width.toFloat() / it.height } ?: stage
                                looseTurn += twist
                                val (angle, straight) = Snap.turn(looseTurn)
                                if (straight) flags = flags or Snap.TURN
                                val rot = if (twist == 0f && angle.toInt() == c.rotate) c.rotate else Place.wrap(kotlin.math.round(angle)).toInt()
                                // azaad khiskav (Inspector ka Position)
                                val put = Place.parse(c.place)
                                val (offX, offY) = Framing.pan(c, mw, stage, 1f)
                                // bina chipke wali jagah alag yaad: dheere khinchne par bhi beech se nikal sake
                                loose = Offset((loose.x + dx).coerceIn(-1.5f, 1.5f), (loose.y + dy).coerceIn(-1.5f, 1.5f))
                                fun free(at: Float, pan: Double, bit: Int) = if (kotlin.math.abs(at + pan) < 0.015) { flags = flags or bit; -pan } else at.toDouble()
                                // phone bhi azaad (user ki recording): beech aur frame ke charon kinaron par chipke
                                val place = if (wide) put.copy(x = free(loose.x, offX, 1), y = free(loose.y, offY, 2)) else {
                                    val at = Framing.box(Framing.spot(c.copy(zoom = z, rotate = rot, place = put.copy(x = loose.x.toDouble(), y = loose.y.toDouble()).write()), mw, stage, 1f), c.crop)
                                    val (by, marks) = Snap.box(at.cx, at.cy, at.w, at.h, kotlin.math.round(at.turn.toDouble() * 100) / 100, Size(stage, 1f)); flags = flags or marks
                                    put.copy(x = loose.x + by.x.toDouble() / stage, y = loose.y + by.y.toDouble())
                                }
                                snap = flags
                                // naya guide mila, ya zoom frame ke andar / bahar gaya: halka vibration
                                if (felt >= 0 && (flags and felt.inv() != 0 || (c.zoom - 1) * (z - 1) < 0)) PhoneFeel.buzz(host)
                                felt = flags
                                val next = TimelineModel.update(t, aim.second, c.copy(zoom = z, place = place.write(), rotate = rot, follow = if (!wide && (dx != 0f || dy != 0f)) "" else c.follow))
                                dragged = next
                                onHistory(base.push(next))
                            }
                        }, modifier = Modifier.matchParentSize(), onEnd = { snap = 0; pinching = false })
                    StageGuide(stage, wide, snap, if (pinching) kotlin.math.round(timeline.clips[aim.second].zoom * 100).toInt() else null, Place.wrap(timeline.clips[aim.second].rotate.toDouble()).toInt(), box = if (wide) null else boxed(Key(0.0))) {
                        if (wide) Box(Modifier.aspectRatio(stage)) {
                            val turned = aim.second
                            RotateHandle(timeline.clips[turned].rotate, onStart = { dragBase = current; dragged = current.present }, onTurn = { v ->
                                val base = dragBase; val t = dragged; val c = t?.clips?.getOrNull(turned)
                                if (base != null && t != null && c != null && c.rotate != v) { val next = TimelineModel.update(t, turned, c.copy(rotate = v)); dragged = next; onHistory(base.push(next)) }
                            })
                        }
                    }
                }
                if (aim != null && aimKeys.isNotEmpty() && !aimOff && !playing && !voice && panel == null && (pro.open == PRO_KEYS || wide && DeskLayout.inspector && DeskLayout.inspect == Inspect.MOTION))
                    MotionPath(aimKeys, aimLength, FrameSize.ratio(timeline.format), { w, h, key -> spot(w, h, key) }, Modifier.matchParentSize(), if (wide) Ed.Head else Mo.Pick)
                if (loop.on && popupOpen) StageTag("↻ " + s.prop(if (toolNow() == 2) Prop.LOOP_JOIN else Prop.LOOP_CLIP), Modifier.align(Alignment.BottomStart).padding(12.dp))
                // khali project: beech me jodne ka card (design ki empty screen)
                if (timeline.clips.isEmpty() && !voice && wide) Column(Modifier.align(Alignment.Center).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EdIcon(Icon.Clapper, 44.dp, Ed.Dim)
                    Text(s.deskNotes.split('|')[4], color = Ed.Text, fontSize = 14.sp)
                    Text(s.deskNotes.split('|')[5], color = Ed.Dim, fontSize = 12.sp)
                }
                else if (timeline.clips.isEmpty() && !voice && (pro.open != PRO_COLLAGE || pro.grid < 0)) EmptyCard(Modifier.align(Alignment.Center), ::import)
                // upar baayen naam, neeche daayen video ka roop
                if (!wide) TopSlide(!voice && !full && panel == null && toolNow() == 0 && !tools.exportOpen && !dismiss.outsideCloses, Modifier.align(Alignment.TopStart)) { BrandPill(Modifier) }
                var tip by remember { mutableStateOf(host.recall("tip.pinch") == null) }
                if (tip && !voice && !full && !wide && panel == null && toolNow() == 0 && !playing && timeline.clips.isNotEmpty()) Row(Modifier.align(Alignment.BottomCenter).padding(horizontal = 56.dp, vertical = 8.dp).glass(RoundedCornerShape(12.dp))
                    .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.prop(Prop.PHONE_PINCH_TIP), Modifier.weight(1f, fill = false).padding(vertical = 8.dp), color = Color.White, fontSize = 11.sp, lineHeight = 14.sp)
                    Text("✕", Modifier.clickable { tip = false; host.keep("tip.pinch", "1") }.padding(10.dp), color = Color.White, fontSize = 13.sp)
                }
                if (!voice && !full && !wide) Text(ExportSettings.parse(timeline.export).ratio.ifEmpty { timeline.format }, Modifier.align(Alignment.BottomEnd).padding(12.dp).glass(RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp), color = Color(0xFFE4E4E7), fontSize = 11.sp, lineHeight = 14.sp)
                if (voice) { if (wide) org.droidhubworld.timeline.ui.desktop.library.DeskPrompter(host, prompter, recording) else TeleprompterCard(prompter, recording) }
                else if (!wide && audio.prompting) TeleprompterCard(prompter, audio.recording)
                // poori screen se lautne ka button; baaki samay ye chalane wali patti me hai
                if (!voice && full && !wide) FullBar(time, timeline.totalSeconds, playing, onPlay, onSeek) { full = false }
    }
    val quickBar: @Composable () -> Unit = {
                LaunchedEffect(host) { org.droidhubworld.timeline.ui.mobile.Saved.load(host) }
                SmallText { BoxWithConstraints(Modifier.fillMaxWidth()) {
                // tang phone par nishaan paas-paas
                val tight = maxWidth < 380.dp
                val size = if (tight) 18.dp else 21.dp
                val tool = toolNow()
                Row(Modifier.fillMaxWidth().padding(horizontal = if (tight) 2.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // popup khula ho to play sirf us hisse ko baar-baar chalata hai (`loopPart`)
                    IconBtn(if (playing || loop.on) Icon.Pause else Icon.Play, ::playPart, timeline.clips.isNotEmpty(), size = size + 3.dp, tint = Mo.Text)
                    // popup khula ho to sirf chalane ka button (aur jahan kaam ka ho wahan ◆): badlav popup ke ✕ / Done se
                    if (tool == 0) IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty(), size = size, tint = Mo.Text)
                    if (tool == 0) IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty(), size = size, tint = Mo.Text)
                    if (tool == 0) IconBtn(Icon.Cut, ::splitNow, canSplitNow, size = size, tint = Mo.Text)   // tool sheet me nahi (design)
                    Spacer(Modifier.weight(1f))
                    // sheet me keyframe / jod band (opacity me keyframe chalta hai: wahi badalta hai)
                    if (tool == 8) IconBtn(if (inside && MaskKeys.times(aimMask).any { kotlin.math.abs(it - local) <= Keys.NEAR }) Icon.KeyframeOff else Icon.Keyframe, ::toggleMaskKey, inside && aimMask.isNotEmpty(), size = size, tint = Mo.Pick)
                    else if (!voice && (tool == 0 || tool == 7 || layers.fading || pro.open == PRO_KEYS && pro.tab != KEY_VOLUME)) IconBtn(if (inside && Keys.at(aimKeys, local) >= 0) Icon.KeyframeOff else Icon.Keyframe, ::toggleKey, aim != null, size = size, tint = Mo.Text)   // clip chune bina band
                    // text / sticker / awaaz main track ke saath chalen ya nahi; koi clip / overlay chuna ho tabhi dikhta hai
                    if (tool != 0 && pro.open != PRO_BEATS) Spacer(Modifier.size(size + 12.dp))   // ◆ apni jagah se na hile
                    else if (!voice && (aim != null || pro.open == PRO_BEATS)) IconBtn(if (timeline.linked) Icon.Chained else Icon.Link, { edit(timeline.copy(linked = !timeline.linked)); host.message(if (timeline.linked) s.unlinkedHint else s.linkedHint) }, size = size, tint = if (timeline.linked) Mo.Pick else Mo.Dim)
                    if (!voice && tool == 0 && inside && Keys.between(aimKeys, local) >= 0) IconBtn(Icon.Curve, { openPro(PRO_KEYS) }, size = size, tint = Mo.Text)
                    if (!voice) { if (tool == 0) IconBtn(Icon.Full, { full = !full }, size = size, tint = Mo.Text) else Spacer(Modifier.size(size + 12.dp)) }
                    val clockNow by rememberUpdatedState(time)
                    TimeLabel(remember { { clockNow } }, timeline.totalSeconds, zoom >= FRAME_ZOOM, Modifier.padding(start = 2.dp), tight)
                } } }
    }
    /** Reverse, Replace, Rearrange... apni shuru wali halat par likhte hain: timeline badalte hi unka kaam rakh kar band, warna ye badlav mit jaye. */
    fun freeWork() { if (work.job != null) finishTool() }
    fun trackCalls() = TrackCalls(
        zoom = onZoom, seek = onSeek, select = onSelect, commit = { freeWork(); edit(it) }, moved = onPicked,   // chunne se playhead nahi hilta
        text = { i -> if (toolNow() != 0) finishTool()
            if (timeline.clips.getOrNull(i)?.texts?.any { it.text.isNotBlank() } == true) words.pickIn(i) else words.openText() },
        word = { i -> if (toolNow() != 0) finishTool(); words.pick(i) }, sound = { finishTool(); openAudio(AUDIO_SOUND) }, transition = { i -> if (panel == null) finishTool(); open(Panel.TRANSITION, i) }, add = { finishTool(); import() }, overlay = { finishTool(); choosePicture(-1) },   // popup khula ho to pehle uska kaam rakh kar band: ginti badalne par wo galat cheez na badle
        pickOverlay = onOverlay,
        caption = { i -> timeline.captions.getOrNull(i)?.let { if (pro.open != PRO_CAPTIONS) finishTool(); onSeek(it.start + .01); openPro(PRO_CAPTIONS, CP_EDIT_TAB); pro.line = i } },
        voice = { i -> voicePick = if (voicePick == i) -1 else i; if (voicePick >= 0) { onPicked(-1); onOverlay(-1) } },
        moveVoice = { i, start -> freeWork(); edit(Voices.move(current.present, i, start)) }, trimVoice = { i, v -> freeWork(); setVoice(i, v) },
        graph = { at -> if (pro.open == 0) { finishTool(); openPro(PRO_KEYS, KEY_GRAPHS) } else if (pro.open == PRO_KEYS) pro.tab = KEY_GRAPHS; onSeek(at) },
        cover = { finishTool(); openPro(PRO_COVER) },
        fx = { i, tap -> fxs.pick = i; if (i >= 0 && tap) fxs.mode = true; if (i >= 0) { voicePick = -1; onPicked(-1); onOverlay(-1) } },
    )
    val tracks: @Composable (Modifier) -> Unit = { m ->
                // samay badalne par MobileTimeline dobara na bane: samay lambda se, aur kaam hamesha wahi `TrackCalls`
                val clockNow by rememberUpdatedState(time)
                val timeOf = remember { { clockNow } }
                val calls = rememberCalls(trackCalls())
                CompositionLocalProvider(LocalMarkKind provides (if (tools.masking != null) 1 else if (pro.open == PRO_KEYS && pro.tab == KEY_VOLUME) 2 else 0)) { Box(m) { MobileTimeline(host, timeline, timeOf, selected, zoom, overlay, voicePick, playing, calls, Modifier.fillMaxSize(), fxs.pick, words.writing?.word ?: -1,
                    if (words.writing != null) LOOK_TEXT else if (pro.open == PRO_CAPTIONS) LOOK_CAPTIONS else if (audio.open != 0 || pro.open == PRO_BEATS) LOOK_SOUND else 0, onlyRows = if (fxs.mode) ONLY_FX else if (words.mode && !wide) ONLY_TEXT else 0)
                    if (!wide && words.picked != null && toolNow() == 0) FxStrip(words.canSplit(time), timeline.words.size > 1, onOrder = words::restack, onLeft = { words.trim(true, time) }, onSplit = ::splitNow, onRight = { words.trim(false, time) },
                        onCopy = words::copyLine, onDelete = words::remove, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
                    if (fxPicked && toolNow() == 0) FxStrip(FxTrack.canSplit(timeline, fxs.pick, time), timeline.fx.size > 1,
                        onOrder = { val (next, at) = FxTrack.restack(timeline, fxs.pick); edit(next); fxs.pick = at },
                        onLeft = { edit(FxTrack.trim(timeline, fxs.pick, true, time)) }, onSplit = ::splitNow, onRight = { edit(FxTrack.trim(timeline, fxs.pick, false, time)) },
                        onCopy = ::duplicateNow, onDelete = ::deleteNow, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)) } }
    }
    // doosri cheez chuni (usi kism ki bhi): uski patti shuru se; popup se laut kar wahin
    val bar = remember(overlay, selected, voicePick, fxs.pick, words.writing?.word) { androidx.compose.foundation.ScrollState(0) }
    val kindNow = if (overlayPicked) 2 else if (voicePick >= 0) 1 else 0
    val indexNow = if (overlayPicked) overlay else if (voicePick >= 0) voicePick else selected
    // aam function (composable nahi): warna Compose har lambda ke liye tulna ka code yahin jodta hai
    /** Main clip <-> overlay; tasveer ka anupaat aur file ki lambai pehle pata karni padti hai. */
    fun swapTrack() {
        val (kind, i) = target()?.takeIf { it.first != AIM_WORD } ?: return
        if (kind == 0 && !Layers.canLift(timeline, i)) return host.message(s.prop(Prop.MAIN_LAST))
        if (playing) onPlay()
        val source = if (kind == 1) timeline.overlays[i].source else timeline.clips[i].source
        val at = if (kind == 1) timeline.overlays[i].from else timeline.clips[i].start
        val was = current.present
        scope.launch {
            val path = host.resolve(was, source)
            val shape = path?.let { frameShape(host, it, at) } ?: FrameSize.ratio(was.format)
            val total = if (kind == 0 && path != null && Overlay(source).isVideo) host.clipsFrom(listOf(path)).firstOrNull()?.duration?.takeIf { d -> d >= was.clips[i].let { it.start + it.duration * it.speed } - .1 } ?: 0.0 else 0.0
            if (current.present != was) return@launch   // is beech user ne kuchh badal diya
            val (next, index) = (if (kind == 1) Layers.toMain(was, i, shape) else Layers.toOverlay(was, i, shape, total)) ?: return@launch
            edit(next)
            if (kind == 1) { onOverlay(-1); onPicked(index); if (time < TimelineModel.starts(next)[index] || time >= TimelineModel.starts(next)[index] + next.clips[index].duration) onSeek(TimelineModel.starts(next)[index]) }
            else { onPicked(-1); onOverlay(index); if (!next.overlays[index].shows(time)) onSeek(next.overlays[index].start); if (Layers.loses(was.clips[i])) host.message(s.prop(Prop.OVER_LOST)) }
        }
    }
    fun toolRun() = ToolRun(
        delete = ::deleteNow, canDelete = canDelete, duplicate = ::duplicateNow, copy = ::copyNow, paste = ::pasteNow, freeze = ::freezeNow,
        filters = { if (overlayPicked) openSheet(OverlayTool.FILTERS) else open(Panel.FILTERS) }, effects = { if (fxPicked) { if (playing) onPlay(); fxs.deep = false; fxs.open(current, time) } else openEffects(if (overlayPicked) 2 else 1) }, adjust = ::openAdjust, opacity = ::openOpacity,
        animations = { openAnims(if (overlayPicked) 2 else 1) }, background = { openKey(if (overlayPicked) 2 else 1) }, mask = ::openMask, transition = { open(Panel.TRANSITION) }, canJoin = selected > 0,
        fade = { openLoud(1.takeIf { kindNow == 2 } ?: if (kindNow == 1) 2 else 0, indexNow); tools.loudFade = true },
        volume = { tools.loudFade = false; openLoud(when (kindNow) { 1 -> 2; 2 -> 1; else -> 0 }, indexNow) }, work = { work.openWork(it, kindNow, indexNow) },
        speed = { if (overlayPicked) onVideo { openOverlaySpeed(overlay) } else openSpeed(selected) }, steady = { remake(Remake.STEADY) }, track = { jobs.track(overlay, time) },
        crop = { if (overlayPicked) { if (playing) onPlay(); tools.cutting = 2 } else openRotate(crop = true) }, rotate = ::openRotate, replace = { if (overlayPicked) replaceOverlay(overlay) else if (current.present.made == BeatReel.MADE) replaceClip(selected) else work.openWork(Work.REPLACE, 0, selected) },
        muted = timeline.voices.getOrNull(voicePick)?.muted == true, mute = { edit(timeline.copy(voices = timeline.voices.mapIndexed { k, v -> if (k == voicePick) v.copy(muted = !v.muted) else v })) },
        text = { titles, _ -> if (titles) words.openText(TAB_TEMPLATE) else words.enterMode() }, swap = ::swapTrack, addFx = { if (playing) onPlay(); onPicked(-1); onOverlay(-1); voicePick = -1; fxs.pick = -1; fxs.deep = false; if (fxs.mode) fxs.open(current, time) else fxs.mode = true }, draw = { again -> openDraw(if (again) overlay else -1) }, collage = { openCollage() }, pro = ::openPro, audio = ::openAudio, layers = ::openLayers,
    )
    val popupNow: @Composable () -> Pair<Int, @Composable () -> Unit> = {
                val picture = timeline.overlays.getOrNull(overlay)
                val popup: Pair<Int, @Composable () -> Unit> = if (session != null && !wide) 0 to { VoiceControls(recording, session.seconds, prompter.shown,
                    onPrompter = { prompter.shown = !prompter.shown; prompter.settings = false },
                    onStart = session.start, onStop = session.stop, onDone = ::leaveVoice) }
                else if (wide && tools.dim != null && tools.adjusting && (picture != null || selected in timeline.clips.indices)) 1 to { val values = picture?.adjust ?: timeline.clips[selected].adjust
                    AdjustSheet(values, tools.dimAll, { id, v -> setAdjust(if (v == 0.0) values - id else values + (id to v), tools.dimAll) },
                        { tools.dimAll = it; setAdjust(values, it) }, { tools.dim = null }, if (picture != null) Adjust.IDS - Adjust.DETAIL else Adjust.IDS) }
                else if (wide && tools.loud != null) 2 to loudSheet@{ val (kind, i, _) = tools.loud ?: return@loudSheet   // ✓ se loud null ho jaye to popup bachi recomposition me na girey
                    val now = when (kind) {
                        0 -> timeline.clips.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        1 -> timeline.overlays.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        else -> timeline.voices.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    }
                    if (now != null) VolumeSheet(now.first, now.second, now.third, tools.loudAll,
                        { tools.loudAll = it; if (it) setLoud(now.first, now.second, now.third, true) else setLoud(now.first, now.second, now.third, false) },
                        { v, up, down -> setLoud(v, up, down, tools.loudAll) }, ::cancelLoud, { tools.loud = null }) }
                else if (wide && tools.pace?.first == 1 && tools.pace!!.second in timeline.overlays.indices) 3 to paceOver@{ val (_, i, base) = tools.pace ?: return@paceOver
                    val over = timeline.overlays[i]
                    val same = { o: Overlay -> if (over.curve.isEmpty()) TimelineModel.withSpeed(o, over.speed) else TimelineModel.withCurve(o, over.curve) }
                    SpeedSheet(over.speed, over.curve, base.present.overlays[i].duration, over.duration, tools.paceAll,
                        { tools.paceAll = it; setOverlayPace(it, same) },
                        { v -> setOverlayPace(tools.paceAll) { TimelineModel.withSpeed(it, v) } }, { v -> setOverlayPace(tools.paceAll) { TimelineModel.withCurve(it, v) } },
                        ::cancelPace, { tools.pace = null }) }
                else if (wide && tools.pace?.first == 0 && tools.pace!!.second in timeline.clips.indices) 4 to paceClip@{ val (_, i, base) = tools.pace ?: return@paceClip
                    val clip = timeline.clips[i]
                    SpeedSheet(clip.speed, clip.curve, base.present.clips[i].duration, clip.duration, tools.paceAll,
                        // sab par: is clip ki speed / curve baaki sab par
                        { tools.paceAll = it; if (it) setPace(true) { c -> if (clip.curve.isEmpty()) TimelineModel.withSpeed(c, clip.speed) else TimelineModel.withCurve(c, clip.curve) } else setPace(false) { c -> if (clip.curve.isEmpty()) TimelineModel.withSpeed(c, clip.speed) else TimelineModel.withCurve(c, clip.curve) } },
                        { v -> setPace(tools.paceAll) { TimelineModel.withSpeed(it, v) } }, { v -> setPace(tools.paceAll) { TimelineModel.withCurve(it, v) } },
                        ::cancelPace, { tools.pace = null }) }
                else if (wide && tools.anims?.first == 1 && selected in timeline.clips.indices) 5 to { val clip = timeline.clips[selected]
                    AnimationSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.animIn, clip.animOut, tools.animsAll,
                        { tools.animsAll = it; setAnim(clip.animIn, clip.animOut, it) }, { i, o -> setAnim(i, o, tools.animsAll) }, { host.message(s.comingSoon) }, ::cancelAnims, { tools.anims = null }) }
                else if (wide && tools.anims?.first == 2 && picture != null) 6 to { AnimationSheet(rememberOverlayPicture(host, timeline, picture.source), picture.animIn, picture.animOut, tools.animsAll,
                    { tools.animsAll = it; setAnim(picture.animIn, picture.animOut, it) }, { i, o -> setAnim(i, o, tools.animsAll) }, { host.message(s.comingSoon) }, ::cancelAnims, { tools.anims = null }) }
                else if (wide && effects?.first == 1 && selected in timeline.clips.indices) 7 to { val clip = timeline.clips[selected]
                    EffectsSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.motion, tools.effectsAll,
                        { tools.effectsAll = it; setEffect(clip.motion, it) }, { id -> jobs.body(id, aimed(tools.effectsAll)) { setEffect(id, tools.effectsAll) } }, { host.message(s.comingSoon) }, { effects = null }, body = true) }
                else if (wide && effects?.first == 2 && picture != null) 8 to { EffectsSheet(rememberOverlayPicture(host, timeline, picture.source), picture.motion, tools.effectsAll,
                    { tools.effectsAll = it; setEffect(picture.motion.ifEmpty { "none" }, it) }, { setEffect(it, tools.effectsAll) }, { host.message(s.comingSoon) }, { effects = null }) }
                else if (wide && sheet != null && picture != null) 9 to overlaySheet@{ val shown = sheet ?: return@overlaySheet; OverlaySheet(shown.first, picture, rememberOverlayPicture(host, timeline, picture.source), tools.sheetAll,
                    { tools.sheetAll = it; setOverlay(picture, it) }, { setOverlay(it, tools.sheetAll) },
                    { sheet = null }) }
                else if (wide && tools.dim != null && !tools.adjusting && (picture != null || selected in timeline.clips.indices)) 10 to { val value = (picture?.opacity ?: timeline.clips[selected].opacity) * Keys.value(Keys.parse(aimKeys), local).alpha
                    OpacitySheet(value.toFloat(), tools.dimAll, { setOpacity((it * 100).toInt() / 100.0, tools.dimAll) }, { tools.dimAll = it; setOpacity(value, it) }, { tools.dim = null }) }
                else if (tools.fxSheet == 2 && voicePick in timeline.voices.indices) 11 to { VoiceFxSheet(timeline.voices[voicePick].let { AudioFx.voice(it.original, it.effects) },
                    { id -> if (timeline.voices[voicePick].let { AudioFx.voice(it.original, it.effects) } == id) hear(1, voicePick) else sound(1) { it.copy(voice = id) } }, { tools.fxSheet = 0 }) }
                else if (tools.fxSheet == 1 && selected in timeline.clips.indices) 12 to { VoiceFxSheet(timeline.clips[selected].let { AudioFx.voice(it.original, it.effects) },
                    { id -> if (timeline.clips[selected].let { AudioFx.voice(it.original, it.effects) } == id) hear(0, selected) else sound(0) { it.copy(voice = id) } }, { tools.fxSheet = 0 }) }
                else if (tools.fxSheet == 3 && picture != null) 13 to { VoiceFxSheet(AudioFx.voice(picture.original, picture.effects),
                    { id -> if (AudioFx.voice(picture.original, picture.effects) == id) hear(2, overlay) else sound(2) { it.copy(voice = id) } }, { tools.fxSheet = 0 }) }
                else if (tools.exportOpen && !(wide && !tools.ratioOnly)) 14 to { ExportSheet(ExportSettings.parse(timeline.export), timeline.totalSeconds, host.maxExportHeight(), ::setExport, { tools.exportOpen = false }, { tools.exportOpen = false
                        org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)")
                        onExport() }, Modifier.fillMaxSize(), tools.ratioOnly) }
                else if (words.picked != null || words.mode && !wide) 24 to { TextToolbar(bar, words, { words.leave(); openPro(PRO_CAPTIONS) }, onKeys = { openPro(PRO_KEYS) }, onMask = ::openMask, onTrack = { words.picked?.let { if (playing) onPlay(); jobs.trackWord(it.word, time) } }, onSpeak = { words.picked?.let { if (playing) onPlay(); words.speaking = it.word } }) { words.leave() } }
                else if (fxPicked || fxs.mode && !wide) 23 to { FxToolbar(bar, toolRun(), fxPicked, timeline.fx.getOrNull(fxs.pick)?.isLook == true, { tune -> if (playing) onPlay(); fxs.openLook(current, time, tune) }, timeline.fx.getOrNull(fxs.pick), { if (playing) onPlay(); fxs.deep = true; fxs.open(current, time) }, { fxs.aim = current },
                    if (timeline.overlays.isEmpty() && timeline.words.isEmpty()) null else ({ val k = fxs.pick; openPro(PRO_LAYERS); pro.spot = Layers.Spot(Layers.Kind.FX, k) }), { if (playing) onPlay(); fxs.keying = current }) { if (fxs.mode) fxs.leave() else fxs.pick = -1 } }
                else if (voicePick in timeline.voices.indices) 18 to { VoiceToolbar(bar, toolRun(), timeline.voices.getOrNull(voicePick)?.let { timeline.shelf[it.file] } == null) { voicePick = -1 } }
                else if (picture != null) 19 to { OverlayToolbar(bar, toolRun(), Stickers.isSticker(picture.source), picture.isVideo, Drawing.isDrawing(picture.source)) { onOverlay(-1) } }
                else if (selected < 0) 20 to { MainToolbar(toolRun(), timeline.clips.isNotEmpty()) }
                else if (timeline.clips.getOrNull(selected)?.source?.let(::video) == false) 21 to { ClipToolbar(bar, toolRun(), photo = true) { onPicked(-1) } }
                else 22 to { ClipToolbar(bar, toolRun(), photo = false) { onPicked(-1) } }
                popup
    }
    val toolPopup: @Composable () -> Unit = {
        val popup = popupNow()
        PopupHost(popup.first, popup.first in setOf(0, 18, 19, 20, 21, 22, 23, 24), popup.second)
    }
    /** Filters, Presets, Adjust: ek popup ke teen tab. Kitne bhi tab badlo, ✕ sab wapas aur Done ek hi Undo. */
    fun lookBase() = tools.look ?: when (toolNow()) { 1 -> before; 3 -> sheet?.second; 6 -> tools.dim; else -> pro.base }
    fun lookShut() { when (toolNow()) { 1 -> panel = null; 3 -> sheet = null; 6 -> tools.dim = null; else -> pro.close() } }
    fun lookOut(keep: Boolean) { val base = lookBase(); val now = current.present; lookShut(); tools.look = null; if (base != null) onHistory(if (!keep || now == base.present) base else base.push(now)) }
    fun lookTab(to: Int) { val base = lookBase(); lookShut(); tools.look = base; when (to) { 0 -> if (overlay in timeline.overlays.indices) openSheet(OverlayTool.FILTERS) else open(Panel.FILTERS); 1 -> openPro(PRO_MORE, org.droidhubworld.timeline.ui.mobile.MORE_PRESETS); else -> openAdjust() } }
    val looking = looking()
    LaunchedEffect(looking) { if (!looking) tools.look = null }
    val lookHead: @Composable () -> Unit = { org.droidhubworld.timeline.ui.mobile.LookHead(listOf(s.filterLabel, s.prop(Prop.MO_TABS).substringBefore(','), s.adjust), when (toolNow()) { 1, 3 -> 0; 6 -> 2; else -> 1 }, ::lookTab) }
    /** Phone ki clip-tool sheet (`toolNow` wala number). ✕ = khulne se pehle ka haal, ✓ = rakho. */
    val toolSheet: @Composable (Int) -> Unit = { kind -> CompositionLocalProvider(org.droidhubworld.timeline.ui.mobile.LocalLookHead provides lookHead.takeIf { looking }) {
        val clip = timeline.clips.getOrNull(selected)
        val over = timeline.overlays.getOrNull(overlay)
        fun percent(part: Float) = (part * 100).roundToInt() / 100.0
        when (kind) {
            21, 22 -> PhoneLayerSheet(layers, LayerLink(host, history, onHistory, time, overlay, onOverlay, onSeek, ::choosePicture, eyedropper = { openKey(2) },
                moreAnimations = { layers.close(); openAnims(2) }, replay = { from, to -> replay = Triple(from, to, replay.third + 1) }, soon = ::soon))
            35 -> PhoneDrawSheet(draws, host, ::cancelDraw, ::finishDraw)
            32 -> {
                val at = tools.anims?.first
                val now = if (at == 1) clip?.let { it.animIn to it.animOut } else over?.let { it.animIn to it.animOut }
                if (now != null) PhoneAnimationSheet(if (at == 1) faced(rememberFrame(host, clip?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0), clip) else faced(rememberOverlayPicture(host, timeline, over!!.source), over),
                    now.first, now.second, tools.animsAll, onAll = { tools.animsAll = it; setAnim(now.first, now.second, it) }, onPick = { i, o -> setAnim(i, o, tools.animsAll) }, onCancel = ::cancelAnims, onDone = { tools.anims = null },
                    seconds = if (at == 1) clip!!.animSeconds else over!!.animSeconds, onSeconds = { setAnim(now.first, now.second, tools.animsAll, it) }, drawing = at != 1 && Drawing.isDrawing(over!!.source))
            }
            31 -> FxSheet(fxs, history, onHistory, time, rememberFrame(host, timeline.clips.getOrNull(TimelineModel.sceneAt(timeline, time))?.let { host.resolve(timeline, it.source) }, 0.0), ::soon, onClose = { back -> replay = Triple(0.0, 0.0, 0); stopAt = null; if (isPlaying) { onPlay(); scope.launch { delay(120); if (!isPlaying) seekTo(back) } } else onSeek(back) }   // shuru hone wala hi ho to wo bhi ruke; player ka aakhri pal der se aata hai, isliye rukne ke baad hi laut kar
               ) { f -> replay = Triple(f.start, minOf(f.start + minOf(3.0, f.duration), timeline.totalSeconds) - .02, replay.third + 1) }
            58 -> timeline.words.getOrNull(words.speaking)?.let { w -> SpeakSheet(host, w.item.text.replace('\n', ' ').trim(), { file, long ->
                val t = current.present; val room = (t.totalSeconds - w.start).coerceAtLeast(TimelineModel.MIN); edit(Voices.add(t, Voice(file, w.start, minOf(long, room), total = long))) }, { words.speaking = -1 }) }
            59 -> tools.swapping?.let { (i, base) -> SwapSheet(host, base, i, timeline, onHistory, {
                val a = TimelineModel.starts(current.present).getOrNull(i) ?: 0.0; val d = current.present.clips.getOrNull(i)?.duration ?: 0.0; replay = Triple(a, a + d - .02, replay.third + 1) }) { tools.swapping = null } }
            57 -> FxKeySheet(fxs, history, onHistory, time, onSeek)
            36 -> FxAimSheet(fxs, history, onHistory, rememberFrame(host, timeline.clips.getOrNull(TimelineModel.sceneAt(timeline, time))?.let { host.resolve(timeline, it.source) }, 0.0))
            in 23..30, 22 + PRO_COLLAGE, 22 + PRO_COVER -> PhoneProSheet(pro, ProLink(host, history, onHistory, time, onSeek, aim?.takeIf { it.first != AIM_WORD || pro.open == PRO_KEYS }, onClip = { i -> onOverlay(-1); onPicked(i) }, onOverlay, addLayer = { choosePicture(-1) }, ::soon, jobs, ::lookOut), kind - 22)
            19, 20 -> {
                val link = AudioLink(host, history, onHistory, time, playing, onPlay, onSeek, onRecording, prompter) { k -> hear(1, k) }
                if (kind == 19) PhoneVoiceoverSheet(audio, link)
                else PhoneSoundSheet(audio, link) { k -> audio.close(); voicePick = k }
            }
            1 -> if (clip != null) {
                val mix = clip.adjust[Filters.MIX] ?: 0.0
                PhoneFilterSheet(faced(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip), clip.filter, (1 + mix).toFloat(), tools.lookAll,
                    onAll = { tools.lookAll = it; setLook(clip.filter, mix, it) }, onPick = { setLook(it, mix, tools.lookAll) },
                    onStrength = { setLook(clip.filter, percent(it - 1), tools.lookAll) }, onCancel = { lookOut(false) }, onDone = { lookOut(true) })
            }
            2 -> if (clip != null) PhoneTransitionSheet(clip, timeline.clips.getOrNull(selected - 1)?.let { rememberFrame(host, host.resolve(timeline, it.source), TimelineModel.sourceTime(it, (it.duration - .1).coerceAtLeast(0.0))) }, rememberFrame(host, host.resolve(timeline, clip.source), clip.start), selected == 0, tools.lookAll,
                onAll = { tools.lookAll = it; setJoin(clip.transition, clip.transitionSeconds, it) },
                onPick = { setJoin(it, clip.transitionSeconds, tools.lookAll) }, onSeconds = { setJoin(clip.transition, it, tools.lookAll) },
                onCancel = { if (panel != null) cancel() }, onDone = { if (panel != null) done() })
            3 -> if (over != null) {
                val mix = over.adjust[Filters.MIX] ?: 0.0
                PhoneFilterSheet(faced(rememberOverlayPicture(host, timeline, over.source), over), over.filter, (1 + mix).toFloat(), tools.sheetAll,
                    onAll = { tools.sheetAll = it; setOverlayLook(over.filter, mix, it) }, onPick = { setOverlayLook(it, mix, tools.sheetAll) },
                    onStrength = { setOverlayLook(over.filter, percent(it - 1), tools.sheetAll) }, onCancel = { lookOut(false) }, onDone = { lookOut(true) })
            }
            4, 5 -> {
                val now = if (kind == 4) clip?.let { it.motion to it.strength } else over?.let { it.motion to it.strength }
                if (now != null) {
                    val picture = if (kind == 4) faced(rememberFrame(host, clip?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0), clip)
                        else faced(rememberOverlayPicture(host, timeline, over!!.source), over)
                    PhoneEffectsSheet(picture, now.first, now.second.toFloat(), tools.effectsAll,
                        onAll = { all -> tools.effectsAll = all; jobs.body(now.first, if (kind == 4) aimed(all) else aimedOver(all)) { setFx(now.first, now.second, all, show = false) } },
                        onPick = { id -> jobs.body(id, if (kind == 4) aimed(tools.effectsAll) else aimedOver(tools.effectsAll)) { setFx(id, now.second, tools.effectsAll, show = true) } },
                        onStrength = { setFx(now.first, percent(it), tools.effectsAll, show = false) },
                        onSoon = ::soon, onCancel = { effects?.let { onHistory(it.second) }; effects = null }, onDone = { effects = null })
                }
            }
            6 -> if (over != null || clip != null) {
                val values = over?.adjust ?: clip!!.adjust
                val ids = if (over != null) Adjust.OVER else Adjust.PHONE   // Motion blur ka apna popup hai
                PhoneAdjustSheet(values, ids, tools.dimAll, onAll = { tools.dimAll = it; setAdjust(values, it, over?.grade ?: clip!!.grade) }, onSmartReset = { setAdjust(values - ids.toSet(), tools.dimAll, Grade.parse(over?.grade ?: clip!!.grade).let { g -> g.copy(curves = g.curves.take(1) + List(3) { emptyList() }) }.write()) }, grade = Grade.parse(over?.grade ?: clip!!.grade), onGrade = { setGrade(it.write(), tools.dimAll) }, onSmart = ::smart,
                    onValue = { id, v -> setAdjust(if (v == 0.0) values - id else values + (id to v), tools.dimAll) },
                    onReset = { setAdjust(values - ids.toSet(), tools.dimAll) },
                    onCancel = { lookOut(false) }, onDone = { lookOut(true) }, hsl = true, onHslReset = { setAdjust(values.filterKeys { !Hsl.owns(it) }, tools.dimAll) }, onBlurReset = { setAdjust(values - MotionBlur.KEYS.toSet(), tools.dimAll) })
            }
            7 -> if (over != null || clip != null) {
                val value = (over?.opacity ?: clip!!.opacity) * Keys.value(Keys.parse(aimKeys), local).alpha
                PhoneOpacitySheet(value, onValue = { setOpacity(it, false) },
                    onCancel = { tools.dim?.let(onHistory); tools.dim = null }, onDone = { tools.dim = null })
            }
            17 -> PhoneTextPopup(words, timeline, host)
            8 -> PhoneMaskSheet(MaskKeys.now(aimMask, local), { setMask(it) }, if (MaskKeys.between(aimMask, local) >= 0) ({ MaskEase(aimMask, local) { setMask(it, whole = true) } }) else null, onCancel = { tools.masking?.second?.let(onHistory); tools.masking = null }, onDone = { tools.masking = null })
            9 -> tools.loud?.let { (kind, i, _) ->
                val now = when (kind) {
                    0 -> timeline.clips.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    1 -> timeline.overlays.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    else -> timeline.voices.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                }
                if (now != null) PhoneVolumeSheet(now.first, now.second, now.third, tools.loudAll,
                    onAll = { tools.loudAll = it; setLoud(now.first, now.second, now.third, it) },
                    onChange = { v, up, down -> setLoud(v, up, down, tools.loudAll) }, onCancel = ::cancelLoud, onDone = { tools.loud = null }, fade = tools.loudFade)
            }
            10 -> tools.pace?.let { (kind, i, base) ->
                if (kind == 1) timeline.overlays.getOrNull(i)?.let { o ->
                    val same = { it: Overlay -> if (o.curve.isEmpty()) TimelineModel.withSpeed(it, o.speed) else TimelineModel.withCurve(it, o.curve) }
                    val tape = SoundTune.parse(o.sound).tape
                    PhoneSpeedSheet(o.speed, o.curve, paceBook.from(base.present, timeline).overlays.getOrNull(i)?.duration ?: o.duration, o.duration, tools.paceAll, tape = tape, smooth = Remake.smoothness(o.remade), onSmooth = ::smoothPace, onTape = { on -> setOverlayPace(tools.paceAll) { x -> same(x).tape(on) } },
                        onAll = { tools.paceAll = it; setOverlayPace(it) { x -> same(x).tape(tape) } }, onSpeed = { v -> setOverlayPace(tools.paceAll) { TimelineModel.withSpeed(it, v).tape(tape) } },
                        onCurve = { v -> setOverlayPace(tools.paceAll) { TimelineModel.withCurve(it, v).tape(tape) } }, onCancel = ::cancelPace, onDone = { tools.pace = null }, head = if (aimLength > 0) local / aimLength else 0.0, onBig = { tools.paceBig = it })
                } else timeline.clips.getOrNull(i)?.let { c ->
                    val same = { it: Clip -> if (c.curve.isEmpty()) TimelineModel.withSpeed(it, c.speed) else TimelineModel.withCurve(it, c.curve) }
                    val tape = SoundTune.parse(c.sound).tape
                    PhoneSpeedSheet(c.speed, c.curve, paceBook.from(base.present, timeline).clips.getOrNull(i)?.duration ?: c.duration, c.duration, tools.paceAll, tape = tape, smooth = Remake.smoothness(c.remade), onSmooth = ::smoothPace, onTape = { on -> setPace(tools.paceAll) { x -> same(x).tape(on) } },
                        onAll = { tools.paceAll = it; setPace(it) { x -> same(x).tape(tape) } }, onSpeed = { v -> setPace(tools.paceAll) { TimelineModel.withSpeed(it, v).tape(tape) } },
                        onCurve = { v -> setPace(tools.paceAll) { TimelineModel.withCurve(it, v).tape(tape) } }, velocity = true, onCancel = ::cancelPace, onDone = { tools.pace = null }, head = if (aimLength > 0) local / aimLength else 0.0, onBig = { tools.paceBig = it })
                }
            }
            in 11..16 -> PhoneWorkSheet(work, kind, host, timeline, remaker, ::soon)
        }
    } }
    // tool ka bada parda (transition, text, sound...): niche se chadhta, band hone par utarta
    val panelLayer: @Composable () -> Unit = {
        var shownPanel by remember { mutableStateOf(panel) }
        if (panel != null) shownPanel = panel
            androidx.compose.animation.AnimatedVisibility(panel != null && (wide || panel == Panel.SOUND || panel == Panel.CANVAS), Modifier.fillMaxSize(), enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))) {
                val opened = shownPanel
                if (opened != null) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Mo.Bg).pointerInput(Unit) { /* peeche ke timeline tak touch nahi jata; drag consume nahi karte, warna andar ka scroll beech me ruk jata hai */ }) {
                    // transitions ki sheet ka play bhi sirf utna hi hissa chalata hai
                    panelBody(opened)
                }
            }
    }
    // Effects patti par click: pehle wo clip chuni jaye, tab uski sheet khule
    LaunchedEffect(tools.wantEffects, selected) { if (tools.wantEffects >= 0 && tools.wantEffects == selected) { openEffects(1); tools.wantEffects = -1 } }
    fun closeSheets() { tools.dim = null; tools.pace = null; tools.masking = null; tools.loud = null; tools.anims = null; effects = null; sheet = null; tools.fxSheet = 0 }
    fun deselectAll() { DeskLayout.part = null; closeSheets(); allPicked = false; voicePick = -1; if (overlay >= 0) onOverlay(-1); if (selected >= 0) onPicked(-1) }
    CompositionLocalProvider(LocalDismiss provides dismiss, LocalLogTimeline provides timeline) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Mo.Bg)) {
        if (wide) {
            val popup = popupNow()
            // record ka dabba timeline par, aur baayen panel me purani recordings
            fun voiceNow() { if (DeskLayout.media) DeskLayout.open(Dock.VOICE); onVoiceover() }
            val openExportNow = { if (playing) onPlay(); tools.ratioOnly = false; tools.exportOpen = true }
            val actions = DeskTrackActions(
                zoom = onZoom, seek = onSeek,
                select = { i -> DeskLayout.part = null; allPicked = false; voicePick = -1; if (i != selected) onSelect(i); if (i != selected && i in timeline.clips.indices) onSeek(TimelineModel.starts(timeline)[i]) },
                commit = ::edit, moved = onPicked,
                pickOverlay = { i -> DeskLayout.part = null; onOverlay(i); if (i >= 0) voicePick = -1; if (i != overlay && i in timeline.overlays.indices) onSeek(timeline.overlays[i].start) },
                pickVoice = { i -> voicePick = i; onPicked(-1); onOverlay(-1) }, moveVoice = { i, start -> edit(Voices.move(current.present, i, start)) },
                trimVoice = ::setVoice,
                text = { i, line -> showPart(Picked(Part.TEXT, i, line = line)) }, preset = { i -> showPart(Picked(Part.PRESET, i)) }, caption = { i -> captionLine = i },
                // khali jod: baayen transitions khulte hain, card dabate hi usi par lagta hai
                transition = { i -> if (timeline.clips[i].transition.isEmpty()) DeskLayout.open(Dock.TRANSITIONS); showPart(Picked(Part.TRANSITION, i)) },
                add = ::import, addOverlay = { choosePicture(-1) }, soon = ::soon,
                flag = { t -> onForce(current.push(t)) }, effects = { i -> val at = Picked(Part.EFFECT, i); showPart(if (at.on(timeline)) at else at.copy(part = Part.PRESET)) },
                addVoice = { if (timeline.clips.isEmpty()) host.message(s.emptyHint) else voiceNow() }, addSound = { DeskLayout.open(Dock.AUDIO) }, clear = ::deselectAll,
            )
            val commands = DeskCommands(
                import = ::import, export = openExportNow, ratio = { if (playing) onPlay(); tools.ratioOnly = true; tools.exportOpen = true },
                canvas = { if (playing) onPlay(); DeskLayout.back = true; DeskLayout.inspector = true }, undo = { onForce(history.undo()) }, redo = { onForce(history.redo()) },
                split = ::splitNow, delete = ::deleteNow, duplicate = ::duplicateNow, newScene = ::newScene, key = ::toggleKey,
                crop = { val o = timeline.overlays.getOrNull(overlay); if (o == null) openRotate(crop = true) else if (Stickers.isSticker(o.source)) soon() else { if (playing) onPlay(); tools.cutting = 2 } },
                linked = { edit(timeline.copy(linked = !timeline.linked)); host.message(if (timeline.linked) s.unlinkedHint else s.linkedHint) },
                // Inspector ke tab: phone wali sheet nahi khulti
                curve = { if (playing) onPlay(); closeSheets(); DeskLayout.open(Inspect.MOTION) },
                voiceover = ::voiceNow, addOverlay = { choosePicture(-1) }, adjust = { closeSheets(); DeskLayout.open(Inspect.ADJUST) },
                speed = { closeSheets(); DeskLayout.open(Inspect.SPEED) }, mask = { closeSheets(); DeskLayout.open(Inspect.MASK) }, closeSheets = { closeSheets(); DeskLayout.inspect = Inspect.BASIC },
                background = { openKey(if (overlayPicked) 2 else 1) }, cleanup = { if (overlayPicked) onVideo { cleanUp(2) } else cleanUp(0) },
                voiceFx = { if (!host.canMakeFiles) soon() else if (overlayPicked) onVideo { tools.fxSheet = 3 } else tools.fxSheet = 1 },
                reverse = { if (overlayPicked) onVideo { remake(Remake.REVERSE) } else remake(Remake.REVERSE) }, remake = ::remake, jobs = jobs,
                xml = { save -> scope.launch { val made = save("timeline.fcpxml", org.droidhubworld.timeline.model.Fcpxml.write(current.present, project?.name.orEmpty()) { host.resolve(current.present, it) }); host.message(if (made == null) s.prop(Prop.SNAP_FAILED) else "${s.prop(Prop.SNAP_SAVED)}: $made") } }, pickLut = { done -> scope.launch { org.droidhubworld.timeline.ui.desktop.inspector.pickLut(host, s)?.let(done) } }, say = { host.message(it) }, pick = ::pickPart,
                sound = { change -> if (!host.canMakeFiles) soon() else if (voicePick in current.present.voices.indices) sound(1, change) else if (overlayPicked) onVideo { sound(2, change) } else sound(0, change) },
                deselect = ::deselectAll, now = { current.present },
                play = onPlay, full = { full = !full }, push = onHistory, edit = ::edit, soon = ::soon, tracks = actions,
                cut = { copyNow(); if (part == null) deleteNow() }, copy = ::copyNow, paste = ::pasteNow, ripple = ::rippleNow,
                selectAll = { deselectAll(); allPicked = true }, setRatio = { r -> scope.launch { ratioFor(host, timeline, r)?.let { setExport(ExportSettings.parse(timeline.export).copy(ratio = it)) } } },
                detach = { if (overlayPicked) onVideo(::extractOverlay) else if (timeline.clips.getOrNull(selected)?.source?.substringAfterLast('.')?.lowercase() in PHOTOS) videoOnly() else extract() },
                freeze = ::freezeNow, replace = { if (overlayPicked) replaceOverlay(overlay) else if (clipPicked) replaceClip(selected) },
                replay = { from, to -> replay = Triple(from, to, replay.third + 1) },
            )
            val state = DeskState(
                history, time, selected, overlay, voicePick, zoom, playing, full && !voice, recording, voice, canExport, project,
                canSplit = canSplitNow, canDelete = canDelete, canKey = aim != null, onKey = inside && Keys.at(aimKeys, local) >= 0,
                canCurve = inside && Keys.between(aimKeys, local) >= 0,
                all = everything, canPaste = !EditClipboard.isEmpty, panel = panel != null, part = part,
            )
            if (tools.exportOpen && !tools.ratioOnly) DeskExport(ExportSettings.parse(timeline.export), timeline.totalSeconds, host.maxExportHeight(), timeline.format, state.project,
                ::setExport, { tools.exportOpen = false }, { tools.exportOpen = false
                    org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)")
                    onExport() }, host) {
                rememberFrame(host, timeline.clips.firstOrNull()?.let { host.resolve(timeline, it.source) }, timeline.clips.firstOrNull()?.start ?: 0.0)
                    ?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) }
            }
            DesktopEditor(host, state, commands, stage, popup.first, popup.second, panelLayer, session?.let { org.droidhubworld.timeline.ui.desktop.library.DeskVoice(it, prompter, ::leaveVoice) })
            if (tools.stickers != null) Dialog(onDismissRequest = { tools.stickers = null }) {
                StickerSheet(host, ::placeSticker, { tools.stickers = null }, { val which = tools.stickers ?: -1; tools.stickers = null; choosePicture(which) }, Modifier.width(420.dp).height(640.dp))
            }
            return@BoxWithConstraints
        }
        // sheet khuli ho to preview chhota (transitions ki sheet ko thodi zyada jagah)
        val tool = toolNow()
        val cap = if (sheet != null) 0.5f else if (tools.fxSheet != 0 || effects != null || tools.anims != null || tools.loud != null) 0.5f else if (tools.pace != null) 0.42f else if (tools.masking != null) 0.55f else if (tools.exportOpen) (if (tools.ratioOnly) 0.55f else 0.3f) else if (panel == Panel.TRANSITION) 0.48f else if (voice) 0.46f else if (tools.dim != null) (if (tools.adjusting) 0.42f else 0.5f) else 1f
        PhoneLayout(full, voice, recording || audio.recording, cap, stage, quickBar, tracks, toolPopup, panelLayer, tool, toolSheet, popupHeight(tool, adding = when (tool) { 6, 8, 22 + PRO_KEYS -> org.droidhubworld.timeline.ui.mobile.AdjustAt.tall; 10 -> tools.paceBig; 21, 22 -> layers.tab == 0; 22 + PRO_COLLAGE -> pro.tab == 0; else -> fxs.pick < 0 }), { dismiss.dismissTop() }) {
        val slideIn = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
        val slideOut = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
        // script likhne ki poori sheet (tool sheet ke upar)
        if (prompter.editing && audio.open != 0) ScriptEditor(prompter)
        if (tools.stickers != null || panel == Panel.TEXT) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
        // Titles: Sticker jaisi badi sheet (92% height)
        AnimatedVisibility(panel == Panel.TEXT, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Mo.Bg).pointerInput(Unit) { }) { panelBody(Panel.TEXT) }
        }
        AnimatedVisibility(tools.stickers != null, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            StickerSheet(host, ::placeSticker, { tools.stickers = null }, { val which = tools.stickers ?: -1; tools.stickers = null; choosePicture(which) }, Modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)))
        }
        MediaChooser(host)
        TemplateMaker(host)
        if (org.droidhubworld.timeline.debug.EditorLog.recording) TestCard(host, Modifier.align(Alignment.TopCenter).padding(start = 12.dp, end = 12.dp, top = 56.dp), ::testStop)
        TestList(host) { t -> TestDesk.pick(t); org.droidhubworld.timeline.debug.EditorLog.start(timeline); if (t != null) org.droidhubworld.timeline.debug.EditorLog.event("TEST", "${t.id}: ${t.name.en} (${t.where.en})") }
        }
    }
    }
}
