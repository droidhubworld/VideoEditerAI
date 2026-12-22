package org.droidhubworld.timeline.ui.editor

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

private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/** Phone ke aawaz / samay wale tool; kram wahi jo `toolNow()` me 11 se aage. */
private enum class Work { CLEAN, VOICE, EXTRACT, REVERSE, REPLACE, ORDER }
/** Khula tool. `kind`: 0 clip, 1 voiceover, 2 overlay. `base` = khulte waqt ki halat: har badlav usi par, isliye Undo ek hi kadam. */
private data class ToolJob(val work: Work, val kind: Int, val index: Int, val base: History)

/** Phone par khula text tool: kis clip ki kaunsi line; `base` = khulte waqt ki halat. */
private data class TextJob(val clip: Int, val line: Int, val base: History, val titles: Boolean)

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
    val onSeek = args.onSeek
    val onSelect = args.onSelect
    val onPicked = args.onPicked
    val onPlay = args.onPlay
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
    var panel by remember { mutableStateOf<Panel?>(null) }
    var before by remember { mutableStateOf<History?>(null) }   // sheet khulte waqt ki halat
    var lookAll by remember { mutableStateOf(false) }   // phone ki Filters / Transitions sheet ka "Apply to All"
    var full by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    fun edit(r: Timeline) = onHistory(current.push(r))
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
            val picked = host.pickClips(current.present)
            if (picked == null) pickPicture = replace else picked.firstOrNull()?.let { place(it.source, replace, it.duration) }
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
    var captionLine by remember { mutableStateOf(-1) }
    var voicePick by remember { mutableStateOf(-1) }   // chuna voiceover (-1 = koi nahi)
    val audio = remember { SoundDesk() }   // phone ki Sound / Voiceover sheet
    val layers = remember { LayerDesk() }   // phone ki Overlay / Sticker sheet
    val pro = remember { ProDesk() }   // phone ki Captions, Background, Ratio, Keyframe, Multi-track, Beats sheet
    LaunchedEffect(selected, overlay) { if (selected >= 0 || overlay >= 0) voicePick = -1 }
    var allPicked by remember { mutableStateOf(false) }   // desktop: "Select all"
    LaunchedEffect(selected, overlay, voicePick) { if (selected >= 0 || overlay >= 0 || voicePick >= 0) allPicked = false }
    PanelBackHandler(voicePick >= 0) { voicePick = -1 }
    if (captionLine >= 0) CaptionEdit(timeline, captionLine, ::edit) { captionLine = -1 }
    pickPicture?.let { which -> host.Picker(MediaKind.CLIP, timeline, { place(it, which); pickPicture = null }, { pickPicture = null }) }
    // transition chunte hi (ya samay badalte hi) utne hi samay ka preview chalao
    var request by remember { mutableStateOf(0) }
    var replay by remember { mutableStateOf(Triple(0.0, 0.0, 0)) }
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
    // animation chunte hi wahi hissa chala kar dikhao
    LaunchedEffect(replay.third) {
        if (replay.third == 0) return@LaunchedEffect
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
    var reversing by remember { mutableStateOf(-1) }   // -1 = nahi chal raha, warna pratishat
    var reverseJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var cleaned by remember { mutableStateOf(-1) }   // -1 = nahi chal raha, warna pratishat
    var cleanJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    var fxSheet by remember { mutableStateOf(0) }   // Voice effects: 0 = band, 1 = clip, 2 = voiceover
    var busyVoice by remember { mutableStateOf(false) }   // progress ka naam: effect ya cleanup
    PanelBackHandler(fxSheet != 0) { fxSheet = 0 }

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

    fun reverse() {
        if (!host.canReverse) return host.message(s.comingSoon)
        val i = selected
        val c = timeline.clips.getOrNull(i) ?: return
        val path = host.resolve(timeline, c.source) ?: return
        if (reversing >= 0) return
        if (playing) onPlay()
        reversing = 0
        reverseJob = scope.launch {
            try {
                val made = host.reverse(path, c.start, c.duration * c.speed) { reversing = it }
                val now = current.present
                val old = now.clips.getOrNull(i)
                if (made == null) host.message(s.reverseFailed)
                else if (old?.source == c.source) edit(TimelineModel.update(now, i, old.copy(source = made, start = 0.0, original = "", effects = "")))
            } finally { reversing = -1 }
        }
    }
    if (reversing >= 0) BusyDialog(s.reversingTitle, s.reversingNote, reversing) { reverseJob?.cancel() }
    // Opacity: clip ho ya overlay. `dim` = sheet khulte waqt ki halat; har badlav usi par, isliye Undo ek hi kadam
    var dim by remember { mutableStateOf<History?>(null) }
    var dimAll by remember { mutableStateOf(false) }
    var adjusting by remember { mutableStateOf(false) }   // yahi card Adjust ka bhi
    val onOverlayPick = overlay >= 0
    LaunchedEffect(selected, overlay) { if (dim != null) { if (selected < 0 && overlay < 0) dim = null else { dim = current; dimAll = false } } }
    PanelBackHandler(dim != null) { if (!wide) dim?.let(onHistory); dim = null }
    fun setOpacity(value: Double, all: Boolean) {
        val base = dim ?: return
        val t = base.present
        if (!all) {
            val at = if (onOverlayPick) 1 to overlay else 0 to selected
            val (start, long) = t.span(at) ?: return
            onHistory(base.push(t.withOpacity(at, value, (time - start).coerceIn(0.0, long))))
            return
        }
        onHistory(base.push(
            if (onOverlayPick) t.copy(overlays = t.overlays.map { it.copy(opacity = value) }) else t.copy(clips = t.clips.map { it.copy(opacity = value) })))
    }
    fun setAdjust(map: Map<String, Double>, all: Boolean) {
        val base = dim ?: return
        val t = base.present
        if (onOverlayPick) { onHistory(base.push(t.copy(overlays = t.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(adjust = map) else o }))); return }
        onHistory(base.push(t.copy(clips = t.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(adjust = map) else c })))
    }
    // playhead kisi beat ke bahut paas ho to cut theek beat par
    fun cutAt(can: (Double) -> Boolean) = Beats.snap(time, if (wide) BeatCache.all(host, timeline) else PhoneFeel.stops(host, timeline)).takeIf(can) ?: time
    fun openAdjust() {
        val span = timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration }
            ?: timeline.clips.getOrNull(selected)?.let { TimelineModel.starts(timeline)[selected] to it.duration } ?: return
        if (time < span.first || time >= span.first + span.second) onSeek(span.first)
        dimAll = false; adjusting = true
        dim = current
    }
    fun openOpacity() {
        adjusting = false
        // jiska badal rahe ho wo dikhe: playhead uske andar lao
        val span = timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration }
            ?: timeline.clips.getOrNull(selected)?.let { TimelineModel.starts(timeline)[selected] to it.duration } ?: return
        if (time < span.first || time >= span.first + span.second) onSeek(span.first)
        dimAll = false
        dim = current
    }
    // Volume sheet: (0 = clip, 1 = video overlay, 2 = voiceover), kaunsa, khulte waqt ki halat
    var loud by remember { mutableStateOf<Triple<Int, Int, History>?>(null) }
    var loudAll by remember { mutableStateOf(false) }
    LaunchedEffect(selected, overlay, voicePick) { loud = null }
    fun cancelLoud() { loud?.let { onHistory(it.third) }; loud = null }
    PanelBackHandler(loud != null) { cancelLoud() }
    fun openLoud(kind: Int, i: Int) {
        val span = when (kind) {
            0 -> timeline.clips.getOrNull(i)?.let { TimelineModel.starts(timeline)[i] to it.duration }
            1 -> timeline.overlays.getOrNull(i)?.let { it.start to it.duration }
            else -> timeline.voices.getOrNull(i)?.let { it.start to it.duration }
        } ?: return
        if (time < span.first || time >= span.first + span.second) onSeek(span.first)
        loudAll = false; loud = Triple(kind, i, current)
    }
    fun setLoud(volume: Double, fadeIn: Double, fadeOut: Double, all: Boolean) {
        val (kind, i, base) = loud ?: return
        val t = base.present
        onHistory(base.push(when (kind) {
            0 -> t.copy(clips = t.clips.mapIndexed { k, c -> if (all || k == i) c.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) else c })
            1 -> t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == i || all && o.isVideo) o.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) else o })
            else -> t.copy(voices = t.voices.mapIndexed { k, v -> if (all || k == i) v.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) else v })
        }))
    }
    // ---- Mask aur keyframe ----
    // nishana: (1 = overlay, 0 = clip), kaunsa
    fun target(): Pair<Int, Int>? = if (overlay in timeline.overlays.indices) 1 to overlay else if (selected in timeline.clips.indices) 0 to selected else null
    val aim = target()
    val aimStart = aim?.let { (kind, i) -> if (kind == 1) timeline.overlays[i].start else TimelineModel.starts(timeline)[i] } ?: 0.0
    val aimLength = aim?.let { (kind, i) -> if (kind == 1) timeline.overlays[i].duration else timeline.clips[i].duration } ?: 0.0
    val aimKeys = aim?.let { (kind, i) -> if (kind == 1) timeline.overlays[i].keys else timeline.clips[i].keys }.orEmpty()
    val aimMask = aim?.let { (kind, i) -> if (kind == 1) timeline.overlays[i].mask else timeline.clips[i].mask }.orEmpty()
    val aimOff = aim?.let { (kind, i) -> if (kind == 1) timeline.overlays[i].off else timeline.clips[i].off } ?: false   // Inspector OFF: preview par kuchh na khinche
    val local = (time - aimStart).coerceIn(0.0, aimLength)
    val inside = aim != null && time >= aimStart - 1e-6 && time <= aimStart + aimLength + 1e-6
    // khuli sheet: (nishana, khulte waqt ki halat); curve me pehle keyframe ka number bhi
    var masking by remember { mutableStateOf<Pair<Pair<Int, Int>, History>?>(null) }
    var exportOpen by remember { mutableStateOf(false) }
    var ratioOnly by remember { mutableStateOf(false) }   // main menu ka "Aspect ratio": sirf ratio chunna
    LaunchedEffect(selected, overlay) { masking = null }
    PanelBackHandler(masking != null || exportOpen) { exportOpen = false; masking?.second?.let(onHistory); masking = null }
    fun openMask() { target()?.let { if (playing) onPlay(); if (!inside) onSeek(aimStart); masking = it to current } }
    fun setMask(value: String) {
        val (at, base) = masking ?: return
        val t = base.present
        onHistory(base.push(if (at.first == 1) t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == at.second) o.copy(mask = value) else o })
            else t.copy(clips = t.clips.mapIndexed { k, c -> if (k == at.second) c.copy(mask = value) else c })))
    }
    fun toggleKey() {
        val at = target() ?: return host.message(s.keySelect)
        if (!inside) return host.message(s.keySelect)
        edit(timeline.withKeys(at) { Keys.toggle(it, local) })
    }
    var dragBase by remember { mutableStateOf<History?>(null) }
    var dragged by remember { mutableStateOf<Timeline?>(null) }

    // Speed sheet: kis clip ki, khulte waqt ki halat
    var pace by remember { mutableStateOf<Triple<Int, Int, History>?>(null) }   // (0 = clip, 1 = video overlay), kaunsa
    var paceAll by remember { mutableStateOf(false) }
    LaunchedEffect(selected, overlay) { pace = null }
    fun cancelPace() { pace?.let { onHistory(it.third) }; pace = null }
    PanelBackHandler(pace != null) { cancelPace() }
    fun openSpeed(i: Int) {
        val c = timeline.clips.getOrNull(i) ?: return
        if (c.source.substringAfterLast('.').lowercase() in PHOTOS) return host.message(s.onlyVideo)
        val start = TimelineModel.starts(timeline)[i]
        if (time < start || time >= start + c.duration) onSeek(start)
        paceAll = false; pace = Triple(0, i, current)
    }
    fun openOverlaySpeed(i: Int) {
        val o = timeline.overlays.getOrNull(i) ?: return
        if (time < o.start || time >= o.start + o.duration) onSeek(o.start)
        paceAll = false; pace = Triple(1, i, current)
    }
    fun setOverlayPace(all: Boolean, change: (Overlay) -> Overlay) {
        val (_, i, base) = pace ?: return
        var t = base.present
        // lambai badle to patti me jagah bhi dekho (`setOverlay`)
        for (k in t.overlays.indices) if (k == i || all && t.overlays[k].isVideo) t = TimelineModel.setOverlay(t, k, change(t.overlays[k]))
        onHistory(base.push(t))
    }
    fun setPace(all: Boolean, change: (Clip) -> Clip) {
        val (_, i, base) = pace ?: return
        val t = base.present
        onHistory(base.push(t.copy(clips = t.clips.mapIndexed { k, c -> if (k == i || all && c.source.substringAfterLast('.').lowercase() !in PHOTOS) change(c) else c })))
    }
    fun soon() = host.message(s.comingSoon)
    fun videoOnly() = host.message(s.onlyVideo)
    // overlay ki sheet (Filters / Animation / Crop): `before` = khulte waqt ki halat, taaki Undo ek hi kadam ho
    var sheet by remember { mutableStateOf<Pair<OverlayTool, History>?>(null) }
    var sheetAll by remember { mutableStateOf(false) }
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
    fun reverseOverlay(o: Overlay) {
        if (!host.canReverse) return host.message(s.comingSoon)
        val i = overlay
        val path = host.resolve(timeline, o.source) ?: return
        if (reversing >= 0) return
        if (playing) onPlay()
        reversing = 0
        reverseJob = scope.launch {
            try {
                val length = o.duration * o.speed
                val made = host.reverse(path, o.from, length) { reversing = it }
                val old = current.present.overlays.getOrNull(i)
                if (made == null) host.message(s.reverseFailed)
                else if (old?.source == o.source) setPicture(i, old.copy(source = made, from = 0.0, total = length, original = "", effects = ""))
            } finally { reversing = -1 }
        }
    }
    // Effects ki grid: 1 = clip, 2 = overlay; poora chunav ek hi undo
    var effects by remember { mutableStateOf<Pair<Int, History>?>(null) }
    var effectsAll by remember { mutableStateOf(false) }
    LaunchedEffect(selected, overlay) { effects = null }
    PanelBackHandler(effects != null) { if (!wide) effects?.let { onHistory(it.second) }; effects = null }
    var wantEffects by remember { mutableStateOf(-1) }
    fun openEffects(kind: Int) {
        val (start, length) = if (kind == 2) timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (timeline.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(timeline)[selected] to it.duration }
        if (time < start || time >= start + length) onSeek(start)
        effectsAll = false; effects = kind to current
    }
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
    var anims by remember { mutableStateOf<Pair<Int, History>?>(null) }
    var animsAll by remember { mutableStateOf(false) }
    LaunchedEffect(selected, overlay) { anims = null }
    fun cancelAnims() { anims?.let { onHistory(it.second) }; anims = null }
    PanelBackHandler(anims != null) { cancelAnims() }
    fun openAnims(kind: Int) {
        val (start, length) = if (kind == 2) timeline.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (timeline.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(timeline)[selected] to it.duration }
        if (time < start || time >= start + length) onSeek(start)
        animsAll = false; anims = kind to current
    }
    fun setAnim(animIn: String, animOut: String, all: Boolean) {
        val (kind, base) = anims ?: return
        val t = base.present
        val (start, length) = if (kind == 2) t.overlays.getOrNull(overlay)?.let { it.start to it.duration } ?: return
        else (t.clips.getOrNull(selected) ?: return).let { TimelineModel.starts(t)[selected] to it.duration }
        val before = if (kind == 2) current.present.overlays.getOrNull(overlay)?.let { it.animIn to it.animOut } else current.present.clips.getOrNull(selected)?.let { it.animIn to it.animOut }
        onHistory(base.push(if (kind == 2) t.copy(overlays = t.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(animIn = animIn, animOut = animOut) else o })
        else t.copy(clips = t.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(animIn = animIn, animOut = animOut) else c })))
        // jo badla wahi hissa chala kar dikhao
        val end = start + length
        val entry = animIn.startsWith("c_") || animIn != before?.first
        val from = if (entry) start else maxOf(start, end - ClipAnim.seconds(length) - 0.3)
        replay = Triple(from, minOf(from + if (animIn.startsWith("c_")) 2.0 else 1.0, end - 0.02), replay.third + 1)
    }
    fun openSheet(tool: OverlayTool) {
        val o = timeline.overlays.getOrNull(overlay) ?: return
        if (time < o.start || time >= o.start + o.duration) onSeek(o.start)
        sheetAll = false; sheet = tool to current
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
    fun import() { scope.launch { val picked = host.pickClips(current.present); if (picked == null) pick = true else add(picked) } }
    // Replace: nayi file, baaki sab (text, filter, crop...) wahi
    var swap by remember { mutableStateOf<Int?>(null) }
    fun put(i: Int, new: Clip) {
        val now = current.present
        val old = now.clips.getOrNull(i) ?: return
        val photo = new.source.substringAfterLast('.').lowercase() in PHOTOS
        val room = if (photo || new.duration <= 0) old.duration else maxOf(TimelineModel.MIN, TimelineModel.round1(new.duration / old.speed))
        edit(TimelineModel.update(now, i, old.copy(source = new.source, original = "", effects = "", start = 0.0, duration = minOf(old.duration, room))))
    }
    fun replaceClip(i: Int) { scope.launch { val picked = host.pickClips(current.present); if (picked == null) swap = i else picked.firstOrNull()?.let { put(i, it) } } }
    // ---- Phone: aawaz aur samay ke tools (design M114–M143) ----
    // ---- Phone: text (design M1–M16, M151–M157) ----
    var writing by remember { mutableStateOf<TextJob?>(null) }
    var writeAll by remember { mutableStateOf(false) }   // "Apply to All"
    var dragged0 by remember { mutableStateOf<Timeline?>(null) }   // preview par khinchna shuru hote waqt
    val yourText = s.shelf(Shelf.YOUR_TEXT)
    fun newText(at: Double = .5) = TextItem(yourText, "#FFFFFF", "fade", look = TextLook(x = .5, y = at).write())
    fun putText(next: Timeline) { val open = writing ?: return; onHistory(if (next == open.base.present) open.base else open.base.push(next)) }
    /** `from` ka roop (jagah chhod kar) `to` par. */
    fun sameLook(from: TextItem, to: TextItem) = to.copy(color = from.color, size = from.size, anim = from.anim,
        look = to.style.let { at -> from.style.copy(x = at.x, y = at.y, turn = at.turn, from = at.from, till = at.till).write() })
    fun spread(t: Timeline, item: TextItem) = t.copy(clips = t.clips.map { c -> c.copy(texts = c.texts.map { if (it.text.isEmpty()) it else sameLook(item, it) }) })
    /** Chuni line badlo; line na ho to nayi banao. */
    fun editText(change: (TextItem) -> TextItem) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val at = if (open.line in c.texts.indices) open.line else c.texts.size
        val lines = if (open.line in c.texts.indices) c.texts else c.texts + newText()
        val item = change(lines[at])
        var next = TimelineModel.update(t, open.clip, c.copy(texts = lines.mapIndexed { k, o -> if (k == at) item else o }))
        if (writeAll) next = spread(next, item)
        writing = open.copy(line = at)
        putText(next)
    }
    /** "Apply to All" band ho to baaki clips khulne se pehle jaise. */
    fun writeEverywhere(all: Boolean) {
        val open = writing ?: return
        writeAll = all
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val item = c.texts.getOrNull(open.line) ?: return
        putText(if (all) spread(t, item) else TimelineModel.update(open.base.present, open.clip, c))
    }
    fun addLine() {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val y = .5 + .09 * (c.texts.size % 5)
        writing = open.copy(line = c.texts.size)
        putText(TimelineModel.update(t, open.clip, c.copy(texts = TextRich.pin(c.texts, t.format) + newText(y))))
    }
    /** Namuna: chuni line par uska roop (matn apna rahe); kai line wala ho to clip ki saari line wahi. */
    fun useTemplate(style: TitleStyle, words: List<String>) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val old = c.texts.getOrNull(open.line)
        val mine = old?.text?.takeIf { it.isNotBlank() && it != yourText }
        val lines: List<TextItem>
        val at: Int
        if (style.lines.size == 1) {
            val line = style.lines[0].copy(text = mine ?: words.first())
            at = if (old != null) open.line else c.texts.size
            lines = if (old != null) c.texts.mapIndexed { k, o -> if (k == open.line) line else o } else c.texts + line
        } else {
            lines = style.lines.zip(words) { line, text -> line.copy(text = text) }
            at = 0
        }
        writing = open.copy(line = at)
        putText(TimelineModel.update(t, open.clip, c.copy(texts = lines)))
    }
    fun resetText() {
        val open = writing ?: return
        val was = open.base.present.clips.getOrNull(open.clip) ?: return
        putText(TimelineModel.update(open.base.present, open.clip, was))
        if (open.line !in was.texts.indices) writing = open.copy(line = was.texts.indexOfFirst { it.text.isNotEmpty() })
    }
    fun closeText(keep: Boolean) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip)
        if (!keep) onHistory(open.base)
        // saara matn mita diya to wo line bhi nahi (khali line sunehri lakeer banti hai)
        else if (c != null && c.texts.getOrNull(open.line)?.text?.isBlank() == true)
            putText(TimelineModel.update(t, open.clip, c.copy(texts = c.texts.filterIndexed { k, _ -> k != open.line })))
        writing = null
    }
    PanelBackHandler(writing != null) { closeText(false) }
    /** `add` = nayi line; warna clip ki pehli likhi line. */
    fun openText(titles: Boolean, add: Boolean, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        val t = current.present
        val c = t.clips.getOrNull(clip) ?: return
        if (playing) onPlay()
        onPicked(clip)
        val start = TimelineModel.starts(t)[clip]
        if (time < start || time >= start + c.duration) onSeek(start)
        val first = c.texts.indexOfFirst { it.text.isNotEmpty() }
        writeAll = false
        writing = TextJob(clip, if (add) -1 else first, current, titles)
        if (add || first < 0 && !titles) addLine()
    }
    var job by remember { mutableStateOf<ToolJob?>(null) }
    var busy by remember { mutableStateOf(-1) }   // -1 = koi kaam nahi, warna pratishat
    var busyJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var everyOne by remember { mutableStateOf(false) }   // "Apply to All"
    var compared by remember { mutableStateOf<History?>(null) }   // "Compare": saaf aawaz wali halat, asli sunte waqt
    var soundOff by remember { mutableStateOf(false) }   // Extract / Reverse: video ki aawaz band
    var original by remember { mutableStateOf(false) }   // Reverse: asli kram dikhana
    val flipped = remember { mutableMapOf<Int, String>() }   // Reverse: clip -> ulti file
    var media by remember { mutableStateOf<String?>(null) }   // Replace: chuna hua
    var mediaLength by remember { mutableStateOf(0.0) }
    var keepEffects by remember { mutableStateOf(true) }
    var keepAudio by remember { mutableStateOf(true) }
    var browsing by remember { mutableStateOf(false) }
    var library by remember { mutableStateOf<List<String>>(emptyList()) }
    var arranged by remember { mutableStateOf<Timeline?>(null) }   // Rearrange: abhi ka kram
    var order by remember { mutableStateOf<List<Int>>(emptyList()) }
    fun video(source: String) = source.substringAfterLast('.').lowercase() !in PHOTOS
    /** (source, asli file, laga hua) */
    fun soundOf(t: Timeline, kind: Int, i: Int): Triple<String, String, String>? = when (kind) {
        1 -> t.voices.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
        2 -> t.overlays.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
        else -> t.clips.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
    }
    fun withSound(t: Timeline, kind: Int, i: Int, to: String, keep: String, wanted: String): Timeline {
        val was = soundOf(t, kind, i)?.let { AudioFx.parse(it.second, it.third) } ?: return t
        return when (kind) {
            1 -> Voices.retime(t, i, was.tempo, AudioFx.parse(keep, wanted).tempo, to, keep, wanted)
            2 -> t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == i) o.copy(source = to, original = keep, effects = wanted) else o })
            else -> TimelineModel.update(t, i, t.clips[i].copy(source = to, original = keep, effects = wanted))
        }
    }
    fun fxOf(t: Timeline, kind: Int, i: Int) = soundOf(t, kind, i)?.let { AudioFx.parse(it.second, it.third) } ?: AudioFx.Fx()
    fun closeWork(keep: Boolean) {
        busyJob?.cancel(); busy = -1
        job?.let { if (!keep) onHistory(it.base) else compared?.let(onHistory) }
        compared = null; job = null; browsing = false; arranged = null
    }
    PanelBackHandler(job != null) { closeWork(false) }
    /** Aawaz par `change` lagao (`all` = is tarah ki har cheez par); nayi file banne tak progress. */
    fun retune(all: Boolean, change: (AudioFx.Fx) -> AudioFx.Fx) {
        val open = job ?: return
        if (busy >= 0) return
        if (!host.canMakeFiles) return host.message(s.comingSoon)
        compared?.let(onHistory)
        val start = compared?.present ?: current.present
        compared = null
        val targets = if (!all) listOf(open.index) else when (open.kind) {
            1 -> start.voices.indices.toList()
            2 -> start.overlays.indices.filter { start.overlays[it].isVideo }
            else -> start.clips.indices.filter { video(start.clips[it].source) }
        }
        if (playing) onPlay()
        stopAt = null
        busy = 0
        busyJob = scope.launch {
            try {
                var t = start
                for ((n, k) in targets.withIndex()) {
                    val (source, was, effects) = soundOf(t, open.kind, k) ?: continue
                    val now = AudioFx.parse(was, effects)
                    val next = change(now)
                    if (next == now) continue
                    val from = was.ifEmpty { source }
                    val wanted = next.write()
                    val to = if (wanted.isEmpty()) from else host.resolve(t, from)?.let { host.processAudio(it, wanted) { p -> busy = (n * 100 + p) / targets.size } }
                    if (to == null) { host.message(s.cleanupFailed); return@launch }
                    t = withSound(t, open.kind, k, to, if (wanted.isEmpty()) "" else from, wanted)
                }
                if (job == open) { onHistory(if (t == open.base.present) open.base else open.base.push(t)); hear(open.kind, open.index) }
            } finally { busy = -1 }
        }
    }
    /** "Apply to All": chuni cheez ki setting sab par; hatane par baaki pehle jaisi. */
    fun spreadSound(all: Boolean) {
        val open = job ?: return
        everyOne = all
        val mine = fxOf(current.present, open.kind, open.index)
        if (all) retune(true) { if (open.work == Work.CLEAN) it.copy(clean = mine.clean, highpass = mine.highpass, enhance = mine.enhance) else it.copy(voice = mine.voice, pitch = mine.pitch) }
        else soundOf(current.present, open.kind, open.index)?.let { onHistory(open.base.push(withSound(open.base.present, open.kind, open.index, it.first, it.second, it.third))) }
    }
    fun compare() {
        val open = job ?: return
        val held = compared
        if (held != null) { onHistory(held); compared = null }
        else soundOf(current.present, open.kind, open.index)?.takeIf { it.second.isNotEmpty() }?.let {
            compared = current
            onHistory(open.base.push(withSound(current.present, open.kind, open.index, it.second, "", "")))
        }
        hear(open.kind, open.index)
    }
    /** `base` me video ki aawaz alag voiceover patti par; `off` = video chup. */
    fun pulled(base: Timeline, kind: Int, i: Int, off: Boolean): Timeline = if (kind == 2) {
        val o = base.overlays[i]
        Voices.add(base.copy(overlays = base.overlays.mapIndexed { k, it -> if (k == i && off) o.copy(volume = 0.0) else it }),
            Voice(o.source, o.start, o.duration, from = o.from, total = maxOf(o.total, o.from + o.duration), original = o.original, effects = o.effects, sound = o.sound))
    } else {
        val c = base.clips[i]
        val muted = if (off) TimelineModel.update(base, i, c.copy(volume = 0.0)) else base
        Voices.add(muted, Voice(c.source, TimelineModel.starts(base)[i], c.duration, from = c.start, total = c.start + c.duration, original = c.original, effects = c.effects, sound = c.sound))
    }
    /** Reverse ki halat dikhao: ulti (ya asli) file aur aawaz. */
    fun showFlip(all: Boolean, asBefore: Boolean, off: Boolean) {
        val open = job ?: return
        everyOne = all; original = asBefore; soundOff = off
        var t = open.base.present
        val targets = if (all && open.kind == 0) flipped.keys.toList() else listOf(open.index)
        for (k in targets) {
            val made = flipped[k].takeUnless { asBefore }
            if (open.kind == 2) t = t.copy(overlays = t.overlays.mapIndexed { j, o ->
                if (j != k) o else (if (made == null) o else o.copy(source = made, from = 0.0, total = o.duration * o.speed, original = "", effects = "")).let { if (off) it.copy(volume = 0.0) else it } })
            else t.clips.getOrNull(k)?.let { c ->
                val next = if (made == null) c else c.copy(source = made, start = 0.0, original = "", effects = "")
                t = TimelineModel.update(t, k, if (off) next.copy(volume = 0.0) else next)
            }
        }
        onHistory(if (t == open.base.present) open.base else open.base.push(t))
    }
    /** Jo ulti file abhi nahi bani, banao, phir dikhao. */
    fun flip(all: Boolean) {
        val open = job ?: return
        if (busy >= 0) return
        val t = open.base.present
        val targets = if (all && open.kind == 0) t.clips.indices.filter { video(t.clips[it].source) } else listOf(open.index)
        val todo = targets.filter { it !in flipped }
        if (todo.isEmpty()) return showFlip(all, false, soundOff)
        busy = 0
        busyJob = scope.launch {
            try {
                for ((n, k) in todo.withIndex()) {
                    val source = if (open.kind == 2) t.overlays.getOrNull(k)?.source else t.clips.getOrNull(k)?.source
                    val span = if (open.kind == 2) t.overlays.getOrNull(k)?.let { it.from to it.duration * it.speed } else t.clips.getOrNull(k)?.let { it.start to it.duration * it.speed }
                    val path = source?.let { host.resolve(t, it) }
                    val made = if (path == null || span == null) null else host.reverse(path, span.first, span.second) { p -> busy = (n * 100 + p) / todo.size }
                    if (made == null) { host.message(s.reverseFailed); if (flipped.isEmpty()) closeWork(false); return@launch }
                    flipped[k] = made
                }
                if (job == open) showFlip(all, false, soundOff)
            } finally { busy = -1 }
        }
    }
    /** Replace: chuni hui file clip me; "Keep effects" / "Keep audio" ke hisaab se. */
    fun swapMedia(source: String? = media, seconds: Double = mediaLength, effects: Boolean = keepEffects, audio: Boolean = keepAudio) {
        val open = job ?: return
        media = source; mediaLength = seconds; keepEffects = effects; keepAudio = audio
        if (source == null) return
        val t = open.base.present
        val old = t.clips.getOrNull(open.index) ?: return
        val speed = if (effects) old.speed else 1.0
        val room = if (!video(source) || seconds <= 0) old.duration else maxOf(TimelineModel.MIN, TimelineModel.round1(seconds / speed))
        var new = old.copy(source = source, original = "", effects = "", start = 0.0, duration = minOf(old.duration, room))
        if (!effects) Clip().let { plain ->
            new = new.copy(filter = plain.filter, motion = "none", adjust = plain.adjust, grade = plain.grade, transition = plain.transition, mask = plain.mask, opacity = plain.opacity, crop = null, curve = "", speed = 1.0, keys = "")
        }
        // purani aawaz: speed badli ho to alag nahi ho sakti
        val carry = audio && video(old.source) && old.volume > 0 && old.speed == 1.0 && old.curve.isEmpty()
        if (audio && video(old.source) && (old.speed != 1.0 || old.curve.isNotEmpty())) host.message(s.extractSpeed)
        var next = TimelineModel.update(t, open.index, if (carry) new.copy(volume = 0.0) else new)
        if (carry) next = Voices.add(next, Voice(old.source, TimelineModel.starts(t)[open.index], new.duration, from = old.start, total = old.start + old.duration, original = old.original, effects = old.effects))
        onHistory(open.base.push(next))
    }
    /** Rearrange: ek clip ko `from` se `to` par. */
    fun shift(from: Int, to: Int) {
        val open = job ?: return
        val now = arranged ?: open.base.present
        if (from !in order.indices || to !in order.indices || from == to) return
        val next = TimelineModel.move(now, from, to)
        arranged = next; order = order.toMutableList().also { it.add(to, it.removeAt(from)) }
        onHistory(if (next == open.base.present) open.base else open.base.push(next))
    }
    fun sortClips() {
        val open = job ?: return
        val names = open.base.present.clips.map { it.source.substringAfterLast('/').lowercase() }
        var now = arranged ?: open.base.present
        val ids = order.toMutableList()
        for ((to, id) in names.indices.sortedBy { names[it] }.withIndex()) {
            val from = ids.indexOf(id)
            if (from != to) { now = TimelineModel.move(now, from, to); ids.add(to, ids.removeAt(from)) }
        }
        arranged = now; order = ids
        onHistory(if (now == open.base.present) open.base else open.base.push(now))
    }
    fun finishOrder() {
        val open = job ?: return
        val at = order.indexOf(open.index)
        closeWork(true)
        if (at >= 0 && at != selected) onPicked(at)
    }
    fun openWork(work: Work, kind: Int, i: Int) {
        val t = current.present
        if (playing) onPlay()
        val span = when (kind) {
            1 -> t.voices.getOrNull(i)?.let { it.start to it.duration }
            2 -> t.overlays.getOrNull(i)?.let { it.start to it.duration }
            else -> t.clips.getOrNull(i)?.let { TimelineModel.starts(t)[i] to it.duration }
        } ?: return
        if (work != Work.ORDER && (time < span.first || time >= span.first + span.second)) onSeek(span.first)
        everyOne = false; compared = null; original = false; soundOff = false; flipped.clear(); busy = -1
        media = null; mediaLength = 0.0; keepEffects = true; keepAudio = true; arranged = null
        val open = ToolJob(work, kind, i, current)
        when (work) {
            Work.CLEAN -> {
                if (!host.canMakeFiles) return host.message(s.comingSoon)
                job = open
                if (fxOf(t, kind, i).clean == null) retune(false) { it.copy(clean = AudioFx.STRENGTH) }
            }
            Work.VOICE -> { if (!host.canMakeFiles) return host.message(s.comingSoon); job = open }
            Work.EXTRACT -> {
                val fast = if (kind == 2) t.overlays[i].let { it.speed != 1.0 || it.curve.isNotEmpty() } else t.clips[i].let { it.speed != 1.0 || it.curve.isNotEmpty() }
                if (kind == 0 && !video(t.clips[i].source)) return videoOnly()
                if (fast) return host.message(s.extractSpeed)
                job = open; soundOff = true
                onHistory(current.push(pulled(t, kind, i, true)))
            }
            Work.REVERSE -> {
                if (!host.canReverse) return host.message(s.comingSoon)
                if (kind == 0 && !video(t.clips[i].source)) return videoOnly()
                job = open; flip(false)
            }
            Work.REPLACE -> job = open
            Work.ORDER -> { order = t.clips.indices.toList(); job = open }
        }
    }
    LaunchedEffect(job?.work) { library = if (job?.work == Work.REPLACE) host.mediaLibrary(timeline) else emptyList() }
    if (browsing) host.Picker(MediaKind.CLIP, timeline, { browsing = false; swapMedia(it, 0.0) }, { browsing = false })
    if (busy >= 0) job?.let { open ->
        BusyDialog(if (open.work == Work.REVERSE) s.reversingTitle else if (open.work == Work.VOICE) s.voiceFxTitle else s.cleaningTitle,
            if (open.work == Work.REVERSE) s.reversingNote else s.cleaningNote, busy) {
            busyJob?.cancel(); busy = -1
            if (open.work == Work.REVERSE && flipped.isEmpty()) closeWork(false)
        }
    }
    swap?.let { i -> host.Picker(MediaKind.CLIP, timeline, { put(i, Clip(source = it, duration = 0.0)); swap = null }, { swap = null }) }
    if (pick) host.Picker(MediaKind.CLIP, timeline, { add(listOf(Clip(source = it))); pick = false }, { pick = false })

    /** Clip wali sheet: chuni clip, ya playhead wali. */
    fun open(p: Panel, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        if (p != Panel.SOUND && p != Panel.CANVAS) {
            if (clip !in timeline.clips.indices) return
            onPicked(clip)
            val start = TimelineModel.starts(timeline)[clip]
            if (time < start || time >= start + timeline.clips[clip].duration) onSeek(start)
        }
        org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "open $p on clip #$clip")
        lookAll = false; before = current; panel = p
    }
    fun cancel() { org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "cancel ${panel}"); before?.let(onHistory); panel = null }
    fun done() {
        org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "done $panel")
        before?.let { b -> onHistory(if (current.present == b.present) b else b.push(current.present)) }
        panel = null
    }
    PanelBackHandler(panel != null) { cancel() }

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
    var turning by remember { mutableStateOf<History?>(null) }
    var spinAll by remember { mutableStateOf(false) }   // phone: Rotate / Flip sab par
    var cropping by remember { mutableStateOf(false) }   // yahi parda Crop ka bhi
    var cutting by remember { mutableStateOf(0) }   // Crop screen: 0 = band, 1 = clip, 2 = overlay
    PanelBackHandler(cutting != 0) { cutting = 0 }
    var keying by remember { mutableStateOf(0) }   // Remove background screen: 0 = band, 1 = clip, 2 = overlay
    PanelBackHandler(keying != 0) { keying = 0 }
    fun openKey(kind: Int) {
        val source = (if (kind == 1) timeline.clips.getOrNull(selected)?.source else timeline.overlays.getOrNull(overlay)?.source) ?: return
        if (Stickers.isSticker(source)) return host.message(s.comingSoon)
        if (playing) onPlay()
        stopAt = null; keying = kind
    }
    fun openRotate(crop: Boolean = false) {
        if (crop) { if (selected in timeline.clips.indices) { if (playing) onPlay(); stopAt = null; cutting = 1 }; return }
        cropping = crop
        val c = timeline.clips.getOrNull(selected) ?: return
        val start = TimelineModel.starts(timeline)[selected]
        if (time < start || time >= start + c.duration) onSeek(start)
        stopAt = null
        spinAll = false; turning = current
    }
    fun closeRotate(keep: Boolean) {
        val base = turning ?: return
        if (playing) onPlay()
        stopAt = null; turning = null
        onHistory(if (!keep || current.present == base.present) base else base.push(current.present))
    }
    PanelBackHandler(turning != null) { closeRotate(false) }
    PanelBackHandler(full) { full = false }

    // voiceover ki record screen: toolbar ki jagah bada laal button
    val session = if (voice) rememberVoiceSession(host, timeline, time, playing, onPlay, onSeek, onRecording, ::edit) else null
    val recording = session?.recording == true
    fun leaveVoice() { session?.stop?.invoke(); onCloseVoice() }
    PanelBackHandler(voice) { if (recording) session?.stop?.invoke() else onCloseVoice() }

    if (cutting != 0) {
        val clip = timeline.clips.getOrNull(selected).takeIf { cutting == 1 }
        val over = timeline.overlays.getOrNull(overlay).takeIf { cutting == 2 }
        if (clip != null || over != null) {
            val source = clip?.source ?: over!!.source
            val photo = source.substringAfterLast('.').lowercase() in PHOTOS
            val speed = clip?.speed ?: over!!.speed
            CropScreen(host, host.resolve(timeline, source), !photo && !Stickers.isSticker(source), clip?.start ?: over!!.from, (clip?.duration ?: over!!.duration) * speed, speed,
                if (clip != null) clip.crop else over!!.crop, onCancel = { cutting = 0 },
                onDone = { rect ->
                    // purana chutki wala zoom / khiskav ab is dabbe me hi aa gaya
                    if (clip != null && rect != clip.crop) edit(TimelineModel.update(timeline, selected, clip.copy(crop = rect, zoom = 1.0, panX = 0.5, panY = 0.5)))
                    if (over != null && rect != over.crop) edit(timeline.copy(overlays = timeline.overlays.mapIndexed { i, o -> if (i == overlay) over.copy(crop = rect, zoom = 1.0, panX = 0.5, panY = 0.5) else o }))
                    cutting = 0
                }, phone = if (wide) null else PhoneCrop(fill = clip != null && clip.crop != null && clip.zoom > 1.001, canFill = clip != null, turn = clip?.rotate ?: 0, format = timeline.format) { rect, times, all ->
                    val now = current.present
                    if (clip != null) {
                        val zoom = times ?: clip.zoom
                        if (all || rect != clip.crop || zoom != clip.zoom) edit(now.copy(clips = now.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(crop = rect, zoom = zoom, panX = 0.5, panY = 0.5) else c }))
                    } else if (over != null && (all || rect != over.crop)) edit(now.copy(overlays = now.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(crop = rect, zoom = 1.0, panX = 0.5, panY = 0.5) else o }))
                    cutting = 0
                })
            return
        }
    }

    if (keying != 0) {
        val clip = timeline.clips.getOrNull(selected).takeIf { keying == 1 }
        val over = timeline.overlays.getOrNull(overlay).takeIf { keying == 2 }
        if (clip != null || over != null) {
            val source = clip?.source ?: over!!.source
            val speed = clip?.speed ?: over!!.speed
            KeyScreen(host, host.resolve(timeline, source), source.substringAfterLast('.').lowercase() !in PHOTOS, clip?.start ?: over!!.from,
                (clip?.duration ?: over!!.duration) * speed, speed, clip?.chroma ?: over!!.chroma, onCancel = { keying = 0 },
                onDone = { chroma ->
                    if (clip != null && chroma != clip.chroma) edit(TimelineModel.update(timeline, selected, clip.copy(chroma = chroma)))
                    if (over != null && chroma != over.chroma) edit(timeline.copy(overlays = timeline.overlays.mapIndexed { i, o -> if (i == overlay) over.copy(chroma = chroma) else o }))
                    keying = 0
                }, phone = !wide, onDoneAll = { chroma ->
                    val now = current.present
                    val next = if (clip != null) now.copy(clips = now.clips.map { it.copy(chroma = chroma) })
                        else now.copy(overlays = now.overlays.map { if (Stickers.isSticker(it.source)) it else it.copy(chroma = chroma) })
                    if (next != now) edit(next)
                    keying = 0
                })
            return
        }
    }

    val spun = turning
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
        RotateScreen(cropping, spinning, spinShape, timeline.format, playing, ((time - start) / spinning.duration).toFloat().coerceIn(0f, 1f),
            onPlay = {
                if (!playing) { if (time < start || time >= end - 0.05) onSeek(start); stopAt = end }
                onPlay()
            },
            onSeek = { onSeek(start + it * (end - start)) },
            onChange = { c -> spin(c, spinAll) },
            onMenu = ::soon, onCancel = { closeRotate(false) }, onDone = { closeRotate(true) }, preview = preview,
            phone = if (wide) null else PhoneRotate(spinAll, { spinAll = it; spin(spinning, it) }, ::soon))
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
    fun splitNow() {
        if (overlayPicked) edit(TimelineModel.splitOverlay(timeline, overlay, cutAt { TimelineModel.canSplitOverlay(timeline, overlay, it) }))
        else if (voicePick in timeline.voices.indices) edit(Voices.split(timeline, voicePick, cutAt { Voices.canSplit(timeline, voicePick, it) }))
        else edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) }))
    }
    val canSplitNow = if (overlayPicked) TimelineModel.canSplitOverlay(timeline, overlay, time) else if (voicePick in timeline.voices.indices) Voices.canSplit(timeline, voicePick, time) else TimelineModel.canSplit(timeline, time)
    val clipPicked = selected in timeline.clips.indices
    val everything = allPicked && timeline.clips.isNotEmpty()
    // desktop: chuna hua text / effect / transition / preset (tab clip, overlay, awaaz kuchh chuna nahi hota)
    val free = !everything && !overlayPicked && !clipPicked && voicePick !in timeline.voices.indices
    val part = if (wide && free) DeskLayout.part?.takeIf { it.on(timeline) } else null
    if (wide) {
        LaunchedEffect(free) { if (!free) DeskLayout.part = null }
        DisposableEffect(Unit) { onDispose { DeskLayout.part = null; BeatCache.every = 1 } }
    }
    fun pickPart(p: Picked) {
        allPicked = false; voicePick = -1; onOverlay(-1); onPicked(-1)
        dim = null; pace = null; masking = null; loud = null; anims = null; effects = null; sheet = null; fxSheet = 0
        DeskLayout.part = p; DeskLayout.inspector = true
    }
    /** Timeline par us cheez par click: playhead wahan na ho to le jao, taaki preview me dikhe. */
    fun showPart(p: Picked) {
        pickPart(p)
        val c = current.present.clips.getOrNull(p.clip) ?: return
        val first = TimelineModel.starts(current.present)[p.clip]
        val look = if (p.part == Part.TEXT) c.texts.getOrNull(p.line)?.style else null
        val from = first + (look?.from ?: 0.0); val till = first + (look?.till?.takeIf { it > 0 } ?: c.duration)
        if (p.part == Part.TRANSITION) onSeek(first + Transitions.seconds(c) / 2) else if (time < from || time >= till) onSeek(from + 0.01)
    }
    val canDelete = part?.full(timeline) == true || everything || overlayPicked || voicePick in timeline.voices.indices || clipPicked && timeline.clips.size > 1
    fun deleteNow() {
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
        val at = if (overlayPicked) 1 to overlay else 0 to TimelineModel.sceneAt(timeline, time)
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
        val format = chosen.format(timeline.format)
        if (timeline.export != code || timeline.format != format) onHistory(current.copy(present = timeline.copy(export = code, format = format)))
    }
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
            dim != null && (over || clip) -> if (adjusting) 6 else 7
            masking != null && aim != null -> 8
            loud != null -> 9
            pace != null -> 10
            job != null -> 11 + job!!.work.ordinal
            writing != null -> if (writing!!.titles) 18 else 17
            audio.open != 0 -> 18 + audio.open
            layers.open != 0 -> 20 + layers.open
            pro.open != 0 -> 22 + pro.open
            else -> 0
        }
    }
    /** Khuli tool sheet ko ✓ ki tarah band karo (upar ke button dabane par). */
    fun finishTool() {
        if (toolNow() == 0) return
        if (panel != null) done()
        sheet = null; effects = null; dim = null; masking = null; loud = null; pace = null
        closeText(true)
        audio.close(); layers.close(); pro.close()
        if (job?.work == Work.ORDER) finishOrder() else if (job != null) closeWork(true)
    }
    /** Phone: Sound / Voiceover sheet. */
    fun openAudio(kind: Int, tab: Int = 0) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        audio.show(kind, current, voicePick, tab)
        onPicked(-1); onOverlay(-1)
    }
    /** Phone: Overlay / Sticker sheet, `tab` par. */
    fun openLayers(kind: Int, tab: Int) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        timeline.overlays.getOrNull(overlay)?.let { if (!it.shows(time)) onSeek(it.start) }
        layers.show(kind, current, tab)
        onPicked(-1)
    }
    /** Phone: Captions, Background, Ratio, Keyframe, Multi-track ya Beats ki sheet, `tab` par. */
    fun openPro(kind: Int, tab: Int = 0) {
        if (timeline.clips.isEmpty()) return host.message(s.emptyHint)
        if (playing) onPlay()
        voicePick = -1
        // keyframe chuni cheez par lagte hain; kuch na chuna ho to playhead wali clip
        if ((kind == PRO_KEYS || kind == PRO_MORE) && aim == null) onPicked(TimelineModel.sceneAt(timeline, time))
        else if (kind == PRO_KEYS && !inside) onSeek(aimStart)
        else if (kind == PRO_TRACKS && aim == null) timeline.overlays.indexOfLast { it.shows(time) }.let { if (it >= 0) onOverlay(it) else onPicked(TimelineModel.sceneAt(timeline, time)) }
        else if (kind != PRO_KEYS && kind != PRO_TRACKS && kind != PRO_MORE) { onPicked(-1); onOverlay(-1) }
        pro.show(kind, current, tab)
    }
    val dismiss = remember { DismissStack() }
    // phone aur desktop dono yahi tukde lagate hain (sirf jagah alag)
    val stage: @Composable BoxScope.() -> Unit = {
                preview(Modifier.fillMaxSize())
                writing?.let { open -> timeline.clips.getOrNull(open.clip)?.let { c ->
                    TextHandles(c.texts, open.line, timeline.format, ExportSettings.parse(timeline.export).shape(timeline.format), Modifier.matchParentSize(),
                        onStart = { k -> writing = open.copy(line = k); dragged0 = current.present },
                        onChange = { dx, dy, grow, turn ->
                            val t = dragged0
                            val was = t?.clips?.getOrNull(open.clip)
                            val k = writing?.line ?: -1
                            if (t != null && was != null && k in was.texts.indices) {
                                val lines = TextRich.pin(was.texts, t.format).mapIndexed { i, o ->
                                    if (i != k) o else o.copy(size = (o.size * grow).toInt().coerceIn(24, 320)).styled {
                                        it.copy(x = ((it.x ?: .5) + dx).coerceIn(-.2, 1.2), y = ((it.y ?: .5) + dy).coerceIn(-.2, 1.2), turn = it.turn + turn)
                                    }
                                }
                                putText(TimelineModel.update(t, open.clip, was.copy(texts = lines)))
                            }
                        }, onOutside = { closeText(true) })
                } }
                // export aur ⋮ preview ke upar daayen (alag patti nahi)
                if (!voice && (panel == null || toolNow() != 0) && !full && !wide) Box(Modifier.align(Alignment.TopEnd)) {
                    fun after(run: (() -> Unit)?): (() -> Unit)? = run?.let { { finishTool(); it() } }
                    MobileTopBar(after(onSave), current.dirty, canExport, { finishTool(); if (playing) onPlay(); ratioOnly = false; exportOpen = true }, after(onNew), autoSave, onAutoSave, onBack = after(onBack),
                        onRec = { if (org.droidhubworld.timeline.debug.EditorLog.recording) org.droidhubworld.timeline.debug.EditorLog.stop(timeline) else org.droidhubworld.timeline.debug.EditorLog.start(timeline) })
                }
                // popup ke bahar (preview par) dabane se sabse upar wala popup band; tool sheet ke saath upar ki patti (Export, ⋮) chalti rahe
                if (dismiss.outsideCloses && writing == null && !audio.recording && layers.open == 0 && !pro.touching && !pro.dropping) Box(Modifier.matchParentSize().padding(top = if (toolNow() != 0) 60.dp else 0.dp).pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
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
                    if (kind == 1) rememberOverlayPicture(host, timeline, timeline.overlays[i].source)
                    else rememberFrame(host, host.resolve(timeline, timeline.clips[i].source), timeline.clips[i].start)
                }
                val aimKey = Keys.value(Keys.parse(aimKeys), local)
                /** Chuni cheez ki poori tasveer frame par kahan hai (`key` = us pal ka keyframe). */
                fun spot(w: Float, h: Float, key: Key = aimKey): Framing.Spot {
                    val ratio = shot?.let { it.width.toFloat() / it.height } ?: (w / h)
                    return if (aim?.first == 1) Framing.spot(timeline.overlays[aim.second], ratio, w, h, key) else Framing.spot(timeline.clips[aim!!.second], ratio, w, h, key)
                }
                // desktop: Inspector ka Mask tab khula ho to rekhayein; har khinchna apna ek Undo
                val masks = if (wide) aimMask.isNotEmpty() && DeskLayout.inspector && DeskLayout.inspect == Inspect.MASK && !playing && !voice && panel == null else masking != null
                if (!playing && (pro.open == PRO_RATIO || pro.open == PRO_BEATS)) ToolFrame(ExportSettings.parse(timeline.export).shape(timeline.format))
                else if ((toolNow() in 1..16 || pro.open == PRO_KEYS) && aim?.first == 0 && !playing) ToolFrame(if (timeline.format == "16:9") 16f / 9f else 9f / 16f)
                if (masks && !aimOff && aim != null && shot != null) MaskGuide(aimMask, timeline.format, { w, h -> spot(w, h) }, ::setMask, Modifier.matchParentSize(), onStart = { if (wide) masking = aim to current }, phone = !wide)
                else if (aimOff) Unit
                // Overlay sheet ka Mask tab: preview par rekhayein khincho
                else if (layers.masking && aim?.first == 1 && !playing && shot != null) MaskGuide(aimMask, timeline.format, { w, h -> spot(w, h) },
                    { v -> layers.base?.let { onHistory(it.push(timeline.copy(overlays = timeline.overlays.mapIndexed { k, o -> if (k == overlay) o.copy(mask = v) else o }))) } },
                    Modifier.matchParentSize(), phone = true)
                else if (toolNow() != 0 && !pro.touching) Unit   // sheet khuli: preview par ungli ke kaam band
                else if (aim != null && (aimKeys.isNotEmpty() || pro.open == PRO_KEYS) && inside && !playing && !voice && panel == null) KeyDrag(timeline.format,
                    onStart = { dragBase = pro.base ?: current; dragged = current.present },
                    onDrag = { dx, dy, zoom, turn ->
                        val base = dragBase
                        val t = dragged
                        if (base != null && t != null) {
                            val next = t.withKeys(aim) { keys ->
                                Keys.set(keys, local) {
                                    it.copy(x = (it.x + dx).coerceIn(-0.9, 0.9), y = (it.y + dy).coerceIn(-0.9, 0.9), scale = (it.scale * zoom).coerceIn(0.35, 3.0), turn = it.turn + turn)
                                }
                            }
                            dragged = next
                            onHistory(base.push(next))
                        }
                    }, modifier = Modifier.matchParentSize())
                // chuni main clip: preview par seedha pinch (zoom in / out) aur khinch (khiskav); beech par chipakta hai, rekhayen dikhti hain
                else if (aim != null && aim.first == 0 && !playing && !voice && panel == null && (wide || masking == null)) {
                    val stage = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
                    var snap by remember { mutableStateOf(0) }   // 1 = beech khada, 2 = beech aada, 4 = zoom 1x
                    var loose by remember { mutableStateOf(Offset.Zero) }
                    var looseZoom by remember { mutableStateOf(1.0) }   // bina chipke wala zoom: warna 1x se dheere nikal hi nahi pate
                    var felt by remember { mutableStateOf(-1) }   // pichhle pal ke flags (-1 = gesture abhi shuru)
                    var pinching by remember { mutableStateOf(false) }
                    KeyDrag(timeline.format,
                        onStart = { pinching = true; dragBase = current; dragged = current.present; felt = -1; looseZoom = timeline.clips[aim.second].zoom; loose = Place.parse(timeline.clips[aim.second].place).let { Offset(it.x.toFloat(), it.y.toFloat()) } },
                        onDrag = { dx, dy, pinch, _ ->
                            val base = dragBase; val t = dragged
                            val c = t?.clips?.getOrNull(aim.second)
                            if (base != null && t != null && c != null) {
                                looseZoom = (looseZoom * pinch).coerceIn(0.3, 4.0)
                                var z = looseZoom
                                var flags = 0
                                if (z in 0.975..1.025) { z = 1.0; flags = flags or 4 }
                                val mw = shot?.let { it.width.toFloat() / it.height } ?: stage
                                val rot = c.rotate
                                val (bw, bh) = Framing.media(stage, 1f, if (c.panX != 0.5 || c.panY != 0.5 || rot != 0) mw else stage)
                                val (spareX, spareY) = Framing.spare(stage, 1f, bw, bh, rot, z.toFloat())
                                fun moved(at: Double, by: Float, spare: Float, bit: Int): Double {
                                    if (spare < 0.001f) return 0.5
                                    val v = (at - by / spare).coerceIn(0.0, 1.0)
                                    return if (kotlin.math.abs(v - 0.5) < 0.02) { flags = flags or bit; 0.5 } else v
                                }
                                // desktop: azaad khiskav (Inspector ka Position); phone: `pan`, tasveer frame bhare rakhti hai
                                val put = Place.parse(c.place)
                                val (offX, offY) = Framing.pan(c, mw, stage, 1f)
                                // bina chipke wali jagah alag yaad: dheere khinchne par bhi beech se nikal sake
                                loose = Offset((loose.x + dx).coerceIn(-1.5f, 1.5f), (loose.y + dy).coerceIn(-1.5f, 1.5f))
                                fun free(at: Float, pan: Double, bit: Int) = if (kotlin.math.abs(at + pan) < 0.015) { flags = flags or bit; -pan } else at.toDouble()
                                val place = if (wide) put.copy(x = free(loose.x, offX, 1), y = free(loose.y, offY, 2)) else put
                                val px = if (wide) c.panX else moved(c.panX, dx * stage, spareX, 1)
                                val py = if (wide) c.panY else moved(c.panY, dy, spareY, 2)
                                snap = flags
                                // naya guide mila, ya zoom frame ke andar / bahar gaya: halka vibration
                                if (felt >= 0 && (flags and felt.inv() != 0 || (c.zoom - 1) * (z - 1) < 0)) PhoneFeel.buzz(host)
                                felt = flags
                                val next = TimelineModel.update(t, aim.second, c.copy(zoom = z, panX = px, panY = py, place = place.write()))
                                dragged = next
                                onHistory(base.push(next))
                            }
                        }, modifier = Modifier.matchParentSize(), onEnd = { snap = 0; pinching = false })
                    // peela chaukhata + kinaron par beech ke nishaan (jaise editor apps me); chipakne par poori rekha
                    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.aspectRatio(stage).drawBehind {
                            val ink = Mo.Pick
                            drawRect(ink, style = androidx.compose.ui.graphics.drawscope.Stroke(if (wide) 2.dp.toPx() else 1.5.dp.toPx()))
                            if (wide) for (corner in listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)))
                                drawRect(ink, corner - Offset(5.dp.toPx(), 5.dp.toPx()), androidx.compose.ui.geometry.Size(10.dp.toPx(), 10.dp.toPx()))
                            else for (sx in listOf(0f, 1f)) for (sy in listOf(0f, 1f)) {   // phone: mote kone
                                val corner = Offset(size.width * sx, size.height * sy); val arm = 14.dp.toPx(); val thick = 4.dp.toPx()
                                drawLine(ink, corner, corner + Offset(if (sx == 0f) arm else -arm, 0f), thick)
                                drawLine(ink, corner, corner + Offset(0f, if (sy == 0f) arm else -arm), thick)
                            }
                            val tick = 10.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2
                            val lit = if (snap and 1 != 0) 1f else 0.55f
                            val litY = if (snap and 2 != 0) 1f else 0.55f
                            val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                            drawLine(ink.copy(alpha = lit), Offset(cx, 0f), Offset(cx, if (snap and 1 != 0) size.height else tick), 1.5f, pathEffect = if (snap and 1 != 0) dash else null)
                            drawLine(ink.copy(alpha = lit), Offset(cx, size.height), Offset(cx, size.height - tick), 1.5f)
                            drawLine(ink.copy(alpha = litY), Offset(0f, cy), Offset(if (snap and 2 != 0) size.width else tick, cy), 1.5f, pathEffect = if (snap and 2 != 0) dash else null)
                            drawLine(ink.copy(alpha = litY), Offset(size.width, cy), Offset(size.width - tick, cy), 1.5f)
                        })
                        // phone: chhote-bade karte waqt kitna zoom, aur beech par chipka ya nahi
                        if (!wide && pinching) {
                            val percent = "${kotlin.math.round(timeline.clips[aim.second].zoom * 100).toInt()}%"
                            if (snap and 3 != 0) Text("${s.prop(Prop.PHONE_SNAPPED)} • $percent", Modifier.align(Alignment.TopCenter).padding(top = 58.dp).glass(RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp)
                            Text("${s.prop(Prop.PHONE_ZOOM)}: $percent", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).glass(RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp)
                        }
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
                    MotionPath(aimKeys, aimLength, if (timeline.format == "16:9") 16f / 9f else 9f / 16f, { w, h, key -> spot(w, h, key) }, Modifier.matchParentSize(), if (wide) Ed.Head else Mo.Pick)
                // khali project: beech me jodne ka card (design ki empty screen)
                if (timeline.clips.isEmpty() && !voice && wide) Column(Modifier.align(Alignment.Center).background(Color.Black).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EdIcon(Icon.Clapper, 44.dp, Ed.Dim)
                    Text(s.deskNotes.split('|')[4], color = Ed.Text, fontSize = 14.sp)
                    Text(s.deskNotes.split('|')[5], color = Ed.Dim, fontSize = 12.sp)
                }
                else if (timeline.clips.isEmpty() && !voice) EmptyCard(Modifier.align(Alignment.Center), ::import)
                // upar baayen naam, neeche daayen video ka roop
                if (!voice && (panel == null || toolNow() != 0) && !full && !wide) BrandPill(Modifier.align(Alignment.TopStart))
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
                if (!voice && full && !wide) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { IconBtn(Icon.Full, { full = false }, size = 22.dp, tint = Mo.Text) }
    }
    val quickBar: @Composable () -> Unit = {
                SmallText { BoxWithConstraints(Modifier.fillMaxWidth()) {
                // tang phone par nishaan paas-paas
                val tight = maxWidth < 380.dp
                val size = if (tight) 18.dp else 21.dp
                val tool = toolNow()
                val locked = { host.message(s.prop(Prop.PHONE_LOCKED)) }
                Row(Modifier.fillMaxWidth().padding(horizontal = if (tight) 2.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // transition ki sheet me play utna hi hissa chalata hai
                    val hasJoin = tool == 2 && timeline.clips.getOrNull(selected)?.transition?.isNotEmpty() == true
                    IconBtn(if (playing) Icon.Pause else Icon.Play, { if (hasJoin && !playing) request++ else onPlay() }, timeline.clips.isNotEmpty(), size = size + 3.dp, tint = Mo.Text)
                    IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty(), size = size, tint = Mo.Text)
                    IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty(), size = size, tint = Mo.Text)
                    if (tool == 0) IconBtn(Icon.Cut, { edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) })) }, TimelineModel.canSplit(timeline, time), size = size, tint = Mo.Text)   // tool sheet me nahi (design)
                    Spacer(Modifier.weight(1f))
                    // sheet me keyframe / jod band (opacity me keyframe chalta hai: wahi badalta hai)
                    if (!voice && tool != 0 && tool != 7 && pro.open != PRO_KEYS) LockedTool(Icon.Keyframe, size, locked)
                    else if (!voice) IconBtn(if (inside && Keys.at(aimKeys, local) >= 0) Icon.KeyframeOff else Icon.Keyframe, ::toggleKey, aim != null, size = size, tint = Mo.Text)   // clip chune bina band
                    // text / sticker / awaaz main track ke saath chalen ya nahi; koi clip / overlay chuna ho tabhi dikhta hai
                    if (!voice && tool != 0 && pro.open != PRO_BEATS) LockedTool(Icon.Link, size, locked)
                    else if (!voice && (aim != null || pro.open == PRO_BEATS)) IconBtn(if (timeline.linked) Icon.Chained else Icon.Link, { edit(timeline.copy(linked = !timeline.linked)); host.message(if (timeline.linked) s.unlinkedHint else s.linkedHint) }, size = size, tint = if (timeline.linked) Mo.Pick else Mo.Dim)
                    if (!voice && tool == 0 && inside && Keys.between(aimKeys, local) >= 0) IconBtn(Icon.Curve, { openPro(PRO_KEYS) }, size = size, tint = Mo.Text)
                    if (!voice) IconBtn(Icon.Full, { full = !full }, size = size, tint = Mo.Text)
                    val clockNow by rememberUpdatedState(time)
                    TimeLabel(remember { { clockNow } }, timeline.totalSeconds, zoom >= FRAME_ZOOM, Modifier.padding(start = 2.dp), tight)
                } } }
    }
    val tracks: @Composable (Modifier) -> Unit = { m ->
                // samay badalne par MobileTimeline dobara na bane: samay lambda se, aur har callback sthir
                val clockNow by rememberUpdatedState(time)
                val timeOf = remember { { clockNow } }
                MobileTimeline(host, timeline, timeOf, selected, zoom, steady(onZoom), steady(onSeek), steady { i: Int -> onSelect(i); if (i != selected && i in timeline.clips.indices) onSeek(TimelineModel.starts(timeline)[i]) }, steady(::edit),
                    onMoved = steady(onPicked), onText = steady { i: Int -> if (wide) open(Panel.TEXT, i) else openText(false, false, i) }, onSound = steady0 { if (wide) open(Panel.SOUND) else openAudio(AUDIO_SOUND) }, onTransition = steady { i: Int -> open(Panel.TRANSITION, i) }, onAdd = steady0(::import), onOverlay = steady0 { choosePicture(-1) },
                    overlay = overlay, onPickOverlay = steady { i: Int -> onOverlay(i); if (i != overlay && i in timeline.overlays.indices) onSeek(timeline.overlays[i].start) }, onCaption = steady { i: Int -> if (wide) captionLine = i else timeline.captions.getOrNull(i)?.let { onSeek(it.start + .01); openPro(PRO_CAPTIONS, CP_EDIT_TAB); pro.line = i } }, onVoice = steady { i: Int -> voicePick = if (voicePick == i) -1 else i; if (voicePick >= 0) { onPicked(-1); onOverlay(-1) } },
                    voicePick = voicePick, onTrimVoice = steady2 { i: Int, v: Voice -> val t = current.present; edit(t.copy(voices = t.voices.mapIndexed { k, o -> if (k == i) v else o })) },
                    onMoveVoice = steady2 { i: Int, start: Double -> edit(Voices.move(current.present, i, start)) },
                    modifier = m, playing = playing)
    }
    val popupNow: @Composable () -> Pair<Int, @Composable () -> Unit> = {
                val picture = timeline.overlays.getOrNull(overlay)
                val popup: Pair<Int, @Composable () -> Unit> = if (session != null && !wide) 0 to { VoiceControls(recording, session.seconds, prompter.shown,
                    onPrompter = { prompter.shown = !prompter.shown; prompter.settings = false },
                    onStart = session.start, onStop = session.stop, onDone = ::leaveVoice) }
                else if (wide && dim != null && adjusting && (picture != null || selected in timeline.clips.indices)) 1 to { val values = picture?.adjust ?: timeline.clips[selected].adjust
                    AdjustSheet(values, dimAll, { id, v -> setAdjust(if (v == 0.0) values - id else values + (id to v), dimAll) },
                        { dimAll = it; setAdjust(values, it) }, { dim = null }, if (picture != null) Adjust.IDS - Adjust.DETAIL else Adjust.IDS) }
                else if (wide && loud != null) 2 to loudSheet@{ val (kind, i, _) = loud ?: return@loudSheet   // ✓ se loud null ho jaye to popup bachi recomposition me na girey
                    val now = when (kind) {
                        0 -> timeline.clips.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        1 -> timeline.overlays.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        else -> timeline.voices.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    }
                    if (now != null) VolumeSheet(now.first, now.second, now.third, loudAll,
                        { loudAll = it; if (it) setLoud(now.first, now.second, now.third, true) else setLoud(now.first, now.second, now.third, false) },
                        { v, up, down -> setLoud(v, up, down, loudAll) }, ::cancelLoud, { loud = null }) }
                else if (wide && pace?.first == 1 && pace!!.second in timeline.overlays.indices) 3 to paceOver@{ val (_, i, base) = pace ?: return@paceOver
                    val over = timeline.overlays[i]
                    val same = { o: Overlay -> if (over.curve.isEmpty()) TimelineModel.withSpeed(o, over.speed) else TimelineModel.withCurve(o, over.curve) }
                    SpeedSheet(over.speed, over.curve, base.present.overlays[i].duration, over.duration, paceAll,
                        { paceAll = it; setOverlayPace(it, same) },
                        { v -> setOverlayPace(paceAll) { TimelineModel.withSpeed(it, v) } }, { v -> setOverlayPace(paceAll) { TimelineModel.withCurve(it, v) } },
                        ::cancelPace, { pace = null }) }
                else if (wide && pace?.first == 0 && pace!!.second in timeline.clips.indices) 4 to paceClip@{ val (_, i, base) = pace ?: return@paceClip
                    val clip = timeline.clips[i]
                    SpeedSheet(clip.speed, clip.curve, base.present.clips[i].duration, clip.duration, paceAll,
                        // sab par: is clip ki speed / curve baaki sab par
                        { paceAll = it; if (it) setPace(true) { c -> if (clip.curve.isEmpty()) TimelineModel.withSpeed(c, clip.speed) else TimelineModel.withCurve(c, clip.curve) } else setPace(false) { c -> if (clip.curve.isEmpty()) TimelineModel.withSpeed(c, clip.speed) else TimelineModel.withCurve(c, clip.curve) } },
                        { v -> setPace(paceAll) { TimelineModel.withSpeed(it, v) } }, { v -> setPace(paceAll) { TimelineModel.withCurve(it, v) } },
                        ::cancelPace, { pace = null }) }
                else if (anims?.first == 1 && selected in timeline.clips.indices) 5 to { val clip = timeline.clips[selected]
                    AnimationSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.animIn, clip.animOut, animsAll,
                        { animsAll = it; setAnim(clip.animIn, clip.animOut, it) }, { i, o -> setAnim(i, o, animsAll) }, { host.message(s.comingSoon) }, ::cancelAnims, { anims = null }) }
                else if (anims?.first == 2 && picture != null) 6 to { AnimationSheet(rememberOverlayPicture(host, timeline, picture.source), picture.animIn, picture.animOut, animsAll,
                    { animsAll = it; setAnim(picture.animIn, picture.animOut, it) }, { i, o -> setAnim(i, o, animsAll) }, { host.message(s.comingSoon) }, ::cancelAnims, { anims = null }) }
                else if (wide && effects?.first == 1 && selected in timeline.clips.indices) 7 to { val clip = timeline.clips[selected]
                    EffectsSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.motion, effectsAll,
                        { effectsAll = it; setEffect(clip.motion, it) }, { setEffect(it, effectsAll) }, { host.message(s.comingSoon) }, { effects = null }) }
                else if (wide && effects?.first == 2 && picture != null) 8 to { EffectsSheet(rememberOverlayPicture(host, timeline, picture.source), picture.motion, effectsAll,
                    { effectsAll = it; setEffect(picture.motion.ifEmpty { "none" }, it) }, { setEffect(it, effectsAll) }, { host.message(s.comingSoon) }, { effects = null }) }
                else if (wide && sheet != null && picture != null) 9 to overlaySheet@{ val shown = sheet ?: return@overlaySheet; OverlaySheet(shown.first, picture, rememberOverlayPicture(host, timeline, picture.source), sheetAll,
                    { sheetAll = it; setOverlay(picture, it) }, { setOverlay(it, sheetAll) },
                    { sheet = null }) }
                else if (wide && dim != null && !adjusting && (picture != null || selected in timeline.clips.indices)) 10 to { val value = (picture?.opacity ?: timeline.clips[selected].opacity) * Keys.value(Keys.parse(aimKeys), local).alpha
                    OpacitySheet(value.toFloat(), dimAll, { setOpacity((it * 100).toInt() / 100.0, dimAll) }, { dimAll = it; setOpacity(value, it) }, { dim = null }) }
                else if (fxSheet == 2 && voicePick in timeline.voices.indices) 11 to { VoiceFxSheet(timeline.voices[voicePick].let { AudioFx.voice(it.original, it.effects) },
                    { id -> if (timeline.voices[voicePick].let { AudioFx.voice(it.original, it.effects) } == id) hear(1, voicePick) else sound(1) { it.copy(voice = id) } }, { fxSheet = 0 }) }
                else if (fxSheet == 1 && selected in timeline.clips.indices) 12 to { VoiceFxSheet(timeline.clips[selected].let { AudioFx.voice(it.original, it.effects) },
                    { id -> if (timeline.clips[selected].let { AudioFx.voice(it.original, it.effects) } == id) hear(0, selected) else sound(0) { it.copy(voice = id) } }, { fxSheet = 0 }) }
                else if (fxSheet == 3 && picture != null) 13 to { VoiceFxSheet(AudioFx.voice(picture.original, picture.effects),
                    { id -> if (AudioFx.voice(picture.original, picture.effects) == id) hear(2, overlay) else sound(2) { it.copy(voice = id) } }, { fxSheet = 0 }) }
                else if (exportOpen && !(wide && !ratioOnly)) 14 to { ExportSheet(ExportSettings.parse(timeline.export), timeline.totalSeconds, host.maxExportHeight(), ::setExport, { exportOpen = false }, { exportOpen = false
                        org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)")
                        onExport() }, Modifier.fillMaxSize(), ratioOnly) }
                else if (voicePick in timeline.voices.indices) 18 to { MobileToolbar({ voicePick = -1 }) {
                    MobileTool(Icon.Note, s.soundTool) { openAudio(AUDIO_SOUND) }
                    MobileTool(Icon.Mic, s.voiceover) { openAudio(AUDIO_VOICEOVER) }
                    MobileTool(Icon.Scissors, s.split, Voices.canSplit(timeline, voicePick, time)) { edit(Voices.split(timeline, voicePick, cutAt { Voices.canSplit(timeline, voicePick, it) })) }
                    MobileTool(Icon.Trash, s.delete) { edit(Voices.delete(timeline, voicePick)); voicePick = -1 }
                    MobileTool(Icon.Speaker, s.volumeLabel) { openLoud(2, voicePick) }
                    MobileTool(if (timeline.voices.getOrNull(voicePick)?.muted == true) Icon.Speaker else Icon.Mute, if (timeline.voices.getOrNull(voicePick)?.muted == true) s.unmute else s.mute) { edit(timeline.copy(voices = timeline.voices.mapIndexed { k, v -> if (k == voicePick) v.copy(muted = !v.muted) else v })) }
                    MobileTool(Icon.Motion, s.fade) { openLoud(2, voicePick) }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { openWork(Work.CLEAN, 1, voicePick) }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { openWork(Work.VOICE, 1, voicePick) }
                    ToolDivider()
                    MobileTool(Icon.Copy, s.duplicate) { duplicateVoice() }
                    ClipboardTools(null, ::copyNow, ::pasteNow)
                    ToolDivider()
                    val more = s.soonVoice.split(',')
                    // ye panne sirf record ki hui aawaz ke hain
                    if (timeline.voices.getOrNull(voicePick)?.let { timeline.shelf[it.file] } == null) {
                        MobileTool(Icon.Sparkle, more[0]) { openAudio(AUDIO_VOICEOVER, 1) }
                        MobileTool(Icon.Gauge, more[1]) { openAudio(AUDIO_VOICEOVER, 3) }
                    }
                    MobileTool(Icon.Wave, more[3]) { openPro(PRO_MORE, MORE_DUCK) }
                } }
                else if (picture != null) 19 to { MobileToolbar({ onOverlay(-1) }) {
                    // aawaz / raftaar wale tools sirf video overlay par; tasveer par batate hain
                    val sticker = Stickers.isSticker(picture.source)
                    // phone: design ke chhe tool sabse aage (apni sheet)
                    if (!wide) LayerTools(sticker) { openLayers(if (sticker) LAYER_STICKER else LAYER_OVERLAY, it) }
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplitOverlay(timeline, overlay, time)) { edit(TimelineModel.splitOverlay(timeline, overlay, cutAt { TimelineModel.canSplitOverlay(timeline, overlay, it) })) }
                    MobileTool(Icon.Trash, s.delete) { edit(TimelineModel.deleteOverlay(timeline, overlay)); onOverlay(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { openSheet(OverlayTool.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { openEffects(2) }
                    MobileTool(Icon.Tune, s.adjust) { openAdjust() }
                    if (wide) MobileTool(Icon.Opacity, s.opacity) { openOpacity() }
                    MobileTool(Icon.Motion, s.animation) { openAnims(2) }
                    MobileTool(Icon.NoBackground, s.removeBackground) { openKey(2) }
                    if (wide) MobileTool(Icon.Mask, s.maskTitle) { openMask() }
                    ToolDivider()
                    MobileTool(Icon.Speaker, s.volumeLabel) { onVideo { openLoud(1, overlay) } }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { onVideo { openWork(Work.CLEAN, 2, overlay) } }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { onVideo { openWork(Work.VOICE, 2, overlay) } }
                    MobileTool(Icon.Extract, s.extractAudio) { onVideo { openWork(Work.EXTRACT, 2, overlay) } }
                    ToolDivider()
                    MobileTool(Icon.Gauge, s.speedLabel) { onVideo { openOverlaySpeed(overlay) } }
                    MobileTool(Icon.Reverse, s.reverse) { onVideo { openWork(Work.REVERSE, 2, overlay) } }
                    MobileTool(Icon.Crop, s.crop) { if (Stickers.isSticker(picture.source)) host.message(s.comingSoon) else { if (playing) onPlay(); cutting = 2 } }
                    if (wide || sticker) MobileTool(Icon.Replace, s.replace) { replaceOverlay(overlay) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicateOverlay(timeline, overlay)); onOverlay(timeline.overlays.size) }
                    if (!wide) MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { openPro(PRO_KEYS) }
                    ClipboardTools(if (picture.isVideo) ::freezeNow else null, ::copyNow, ::pasteNow)
                    MoreTools(false, picture.isVideo, { openPro(PRO_MORE, it) }) { openPro(PRO_RATIO) }
                    SoonTools(s.soonClip, ::soon)
                } }
                else if (selected < 0) 20 to { MobileToolbar(null, fit = 8) {
                    // main menu: koi clip / patti chuni na ho
                    val some = timeline.clips.isNotEmpty()
                    MobileTool(Icon.Letter, s.textTool, some) { if (wide) open(Panel.TEXT) else openText(false, true) }
                    MobileTool(Icon.Note, s.soundTool) { openAudio(AUDIO_SOUND) }
                    MobileTool(Icon.Pip, s.overlay, some) { if (wide) choosePicture(-1) else openLayers(LAYER_OVERLAY, 0) }
                    MobileTool(Icon.Sticker, s.sticker, some) { if (wide) stickers = -1 else openLayers(LAYER_STICKER, ST_ADD) }
                    MobileTool(Icon.Captions, s.captions, some) { openPro(PRO_CAPTIONS) }
                    MobileTool(Icon.Mic, s.voiceover, some) { openAudio(AUDIO_VOICEOVER) }
                    if (wide) ToolDivider()   // phone par aath tool ek saath, bina lakeer
                    MobileTool(Icon.Backdrop, s.prop(Prop.BK_SHORT), some) { openPro(PRO_BACK) }
                    MobileTool(Icon.Crop, s.prop(Prop.PHONE_RATIO), some) { openPro(PRO_RATIO) }
                    MobileTool(Icon.AddTrack, s.prop(Prop.TK_TOOL), some) { openPro(PRO_TRACKS) }
                    MobileTool(Icon.Magnet, s.prop(Prop.BT_TOOL), some) { openPro(PRO_BEATS) }
                    ToolDivider()
                    MobileTool(Icon.More, s.prop(Prop.MO_TITLE), some) { openPro(PRO_MORE) }
                } }
                else if (timeline.clips.getOrNull(selected)?.source?.substringAfterLast('.')?.lowercase() in PHOTOS) 21 to { MobileToolbar({ onPicked(-1) }) {
                    // tasveer wali clip ke apne tools
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) })) }
                    MobileTool(Icon.Trash, s.delete, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { open(Panel.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { openEffects(1) }
                    MobileTool(Icon.Tune, s.adjust) { openAdjust() }
                    MobileTool(Icon.Opacity, s.opacity) { openOpacity() }
                    MobileTool(Icon.Motion, s.animation) { openAnims(1) }
                    MobileTool(Icon.NoBackground, s.removeBackground) { openKey(1) }
                    ToolDivider()
                    MobileTool(Icon.Crop, s.crop) { openRotate(crop = true) }
                    MobileTool(Icon.Mask, s.maskTitle) { openMask() }
                    MobileTool(Icon.Rotate, s.rotate) { openRotate() }
                    MobileTool(Icon.Replace, s.replace) { openWork(Work.REPLACE, 0, selected) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                    if (!wide) MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { openPro(PRO_KEYS) }
                    ClipboardTools(null, ::copyNow, ::pasteNow)
                    MoreTools(true, false, { openPro(PRO_MORE, it) }) { openPro(PRO_RATIO) }
                    SoonTools(s.soonClip, ::soon)
                } }
                else 22 to { MobileToolbar({ onPicked(-1) }) {
                    // jo abhi bane nahi wo "jald aayega" batate hain (soochi claude_work.md me)
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) })) }
                    MobileTool(Icon.Trash, s.delete, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)); onPicked(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { open(Panel.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { openEffects(1) }
                    MobileTool(Icon.Tune, s.adjust) { openAdjust() }
                    MobileTool(Icon.Opacity, s.opacity) { openOpacity() }
                    MobileTool(Icon.NoBackground, s.removeBackground) { openKey(1) }
                    MobileTool(Icon.Join, s.transitions, selected > 0) { open(Panel.TRANSITION) }
                    ToolDivider()
                    MobileTool(Icon.Speaker, s.volumeLabel) { openLoud(0, selected) }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { openWork(Work.CLEAN, 0, selected) }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { openWork(Work.VOICE, 0, selected) }
                    MobileTool(Icon.Extract, s.extractAudio) { openWork(Work.EXTRACT, 0, selected) }
                    ToolDivider()
                    MobileTool(Icon.Gauge, s.speedLabel) { openSpeed(selected) }
                    MobileTool(Icon.Reverse, s.reverse) { openWork(Work.REVERSE, 0, selected) }
                    MobileTool(Icon.Rotate, s.rotate) { openRotate() }
                    MobileTool(Icon.Replace, s.replace) { openWork(Work.REPLACE, 0, selected) }
                    MobileTool(Icon.Rearrange, s.rearrange) { openWork(Work.ORDER, 0, selected) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                    ToolDivider()   // reference ke alawa hamare apne
                    MobileTool(Icon.Motion, s.animation) { openAnims(1) }
                    MobileTool(Icon.Crop, s.crop) { openRotate(crop = true) }
                    MobileTool(Icon.Mask, s.maskTitle) { openMask() }
                    MobileTool(Icon.Titles, s.titles) { if (wide) open(Panel.TEXT) else openText(true, false) }
                    if (!wide) MobileTool(Icon.Keyframe, s.prop(Prop.KF_TITLE)) { openPro(PRO_KEYS) }
                    ClipboardTools(::freezeNow, ::copyNow, ::pasteNow)
                    MoreTools(true, true, { openPro(PRO_MORE, it) }) { openPro(PRO_RATIO) }
                    SoonTools(s.soonClip, ::soon)
                } }
                popup
    }
    val toolPopup: @Composable () -> Unit = {
        val popup = popupNow()
        PopupHost(popup.first, popup.first in setOf(0, 18, 19, 20, 21, 22), popup.second)
    }
    /** Phone ki clip-tool sheet (`toolNow` wala number). ✕ = khulne se pehle ka haal, ✓ = rakho. */
    val toolSheet: @Composable (Int) -> Unit = { kind ->
        val clip = timeline.clips.getOrNull(selected)
        val over = timeline.overlays.getOrNull(overlay)
        fun percent(part: Float) = (part * 100).roundToInt() / 100.0
        when (kind) {
            21, 22 -> PhoneLayerSheet(layers, LayerLink(host, history, onHistory, time, overlay, onOverlay, onSeek, ::choosePicture, eyedropper = { openKey(2) },
                moreAnimations = { layers.close(); openAnims(2) }, replay = { from, to -> replay = Triple(from, to, replay.third + 1) }, soon = ::soon))
            in 23..29 -> PhoneProSheet(pro, ProLink(host, history, onHistory, time, onSeek, aim, onClip = { i -> onOverlay(-1); onPicked(i) }, onOverlay, addLayer = { choosePicture(-1) }, ::soon), kind - 22)
            19, 20 -> {
                val link = AudioLink(host, history, onHistory, time, playing, onPlay, onSeek, onRecording, prompter) { k -> hear(1, k) }
                if (kind == 19) PhoneVoiceoverSheet(audio, link)
                else PhoneSoundSheet(audio, link, { k -> audio.close(); openLoud(2, k) }, { k -> audio.close(); openWork(Work.VOICE, 1, k) })
            }
            1 -> if (clip != null) {
                val mix = clip.adjust[Filters.MIX] ?: 0.0
                PhoneFilterSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.filter, (1 + mix).toFloat(), lookAll,
                    onAll = { lookAll = it; setLook(clip.filter, mix, it) }, onPick = { setLook(it, mix, lookAll) },
                    onStrength = { setLook(clip.filter, percent(it - 1), lookAll) },
                    onCancel = { if (panel != null) cancel() }, onDone = { if (panel != null) done() })
            }
            2 -> if (clip != null) PhoneTransitionSheet(clip, selected == 0, lookAll,
                onAll = { lookAll = it; setJoin(clip.transition, clip.transitionSeconds, it) },
                onPick = { setJoin(it, clip.transitionSeconds, lookAll) }, onSeconds = { setJoin(clip.transition, it, lookAll) },
                onCancel = { if (panel != null) cancel() }, onDone = { if (panel != null) done() })
            3 -> if (over != null) {
                val mix = over.adjust[Filters.MIX] ?: 0.0
                PhoneFilterSheet(rememberOverlayPicture(host, timeline, over.source), over.filter, (1 + mix).toFloat(), sheetAll,
                    onAll = { sheetAll = it; setOverlayLook(over.filter, mix, it) }, onPick = { setOverlayLook(it, mix, sheetAll) },
                    onStrength = { setOverlayLook(over.filter, percent(it - 1), sheetAll) },
                    onCancel = { sheet?.let { onHistory(it.second) }; sheet = null }, onDone = { sheet = null })
            }
            4, 5 -> {
                val now = if (kind == 4) clip?.let { it.motion to it.strength } else over?.let { it.motion to it.strength }
                if (now != null) {
                    val picture = if (kind == 4) rememberFrame(host, clip?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0)
                        else rememberOverlayPicture(host, timeline, over!!.source)
                    PhoneEffectsSheet(picture, now.first, now.second.toFloat(), effectsAll,
                        onAll = { effectsAll = it; setFx(now.first, now.second, it, show = false) },
                        onPick = { setFx(it, now.second, effectsAll, show = true) },
                        onStrength = { setFx(now.first, percent(it), effectsAll, show = false) },
                        onSoon = ::soon, onCancel = { effects?.let { onHistory(it.second) }; effects = null }, onDone = { effects = null })
                }
            }
            6 -> if (over != null || clip != null) {
                val values = over?.adjust ?: clip!!.adjust
                val ids = if (over != null) Adjust.IDS - Adjust.DETAIL else Adjust.IDS
                PhoneAdjustSheet(values, ids, dimAll, onAll = { dimAll = it; setAdjust(values, it) },
                    onValue = { id, v -> setAdjust(if (v == 0.0) values - id else values + (id to v), dimAll) },
                    onReset = { setAdjust(values - ids.toSet(), dimAll) },
                    onCancel = { dim?.let(onHistory); dim = null }, onDone = { dim = null })
            }
            7 -> if (over != null || clip != null) {
                val value = (over?.opacity ?: clip!!.opacity) * Keys.value(Keys.parse(aimKeys), local).alpha
                PhoneOpacitySheet(value.toFloat(), dimAll, onAll = { dimAll = it; setOpacity(value, it) }, onValue = { setOpacity(percent(it), dimAll) },
                    onCancel = { dim?.let(onHistory); dim = null }, onDone = { dim = null })
            }
            17, 18 -> writing?.let { open ->
                val item = timeline.clips.getOrNull(open.clip)?.texts?.getOrNull(open.line) ?: newText()
                if (kind == 17) PhoneAddTextSheet(open.line, item, item.text == yourText, ::editText, ::soon, onCancel = { closeText(false) }, onDone = { closeText(true) })
                else PhoneTitlesSheet(item, writeAll, ::writeEverywhere, ::editText, ::useTemplate, onAdd = ::addLine, onReset = ::resetText, soon = ::soon,
                    onCancel = { closeText(false) }, onDone = { closeText(true) })
            }
            8 -> PhoneMaskSheet(aimMask, ::setMask, onCancel = { masking?.second?.let(onHistory); masking = null }, onDone = { masking = null })
            9 -> loud?.let { (kind, i, _) ->
                val now = when (kind) {
                    0 -> timeline.clips.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    1 -> timeline.overlays.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    else -> timeline.voices.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                }
                if (now != null) PhoneVolumeSheet(now.first, now.second, now.third, loudAll,
                    onAll = { loudAll = it; setLoud(now.first, now.second, now.third, it) },
                    onChange = { v, up, down -> setLoud(v, up, down, loudAll) }, onCancel = ::cancelLoud, onDone = { loud = null })
            }
            10 -> pace?.let { (kind, i, base) ->
                if (kind == 1) timeline.overlays.getOrNull(i)?.let { o ->
                    val same = { it: Overlay -> if (o.curve.isEmpty()) TimelineModel.withSpeed(it, o.speed) else TimelineModel.withCurve(it, o.curve) }
                    val tape = SoundTune.parse(o.sound).tape
                    PhoneSpeedSheet(o.speed, o.curve, base.present.overlays[i].duration, o.duration, paceAll, tape = tape, onTape = { on -> setOverlayPace(paceAll) { x -> same(x).tape(on) } },
                        onAll = { paceAll = it; setOverlayPace(it) { x -> same(x).tape(tape) } }, onSpeed = { v -> setOverlayPace(paceAll) { TimelineModel.withSpeed(it, v).tape(tape) } },
                        onCurve = { v -> setOverlayPace(paceAll) { TimelineModel.withCurve(it, v).tape(tape) } }, onSoon = ::soon, onCancel = ::cancelPace, onDone = { pace = null })
                } else timeline.clips.getOrNull(i)?.let { c ->
                    val same = { it: Clip -> if (c.curve.isEmpty()) TimelineModel.withSpeed(it, c.speed) else TimelineModel.withCurve(it, c.curve) }
                    val tape = SoundTune.parse(c.sound).tape
                    PhoneSpeedSheet(c.speed, c.curve, base.present.clips[i].duration, c.duration, paceAll, tape = tape, onTape = { on -> setPace(paceAll) { x -> same(x).tape(on) } },
                        onAll = { paceAll = it; setPace(it) { x -> same(x).tape(tape) } }, onSpeed = { v -> setPace(paceAll) { TimelineModel.withSpeed(it, v).tape(tape) } },
                        onCurve = { v -> setPace(paceAll) { TimelineModel.withCurve(it, v).tape(tape) } }, onSoon = ::soon, onCancel = ::cancelPace, onDone = { pace = null })
                }
            }
            11, 12, 13 -> job?.let { open ->
                // awaaz wali file aur uska hissa (lehar aur tasveer ke liye)
                val span = when (open.kind) {
                    1 -> timeline.voices.getOrNull(open.index)?.let { it.from to it.duration * it.speed }
                    2 -> timeline.overlays.getOrNull(open.index)?.let { it.from to it.duration * it.speed }
                    else -> timeline.clips.getOrNull(open.index)?.let { it.start to it.duration * it.speed }
                }
                val source = soundOf(timeline, open.kind, open.index)?.first
                if (span != null && source != null) {
                    val path = host.resolve(timeline, source)
                    val fx = fxOf(timeline, open.kind, open.index)
                    when (kind) {
                        11 -> PhoneCleanupSheet(fx, host, path, span.first, span.second, compared != null, everyOne, onAll = ::spreadSound,
                            onChange = { strength, hz, clarity -> retune(everyOne) { it.copy(clean = strength, highpass = hz, enhance = clarity) } },
                            onRemove = { retune(everyOne) { it.copy(clean = null, highpass = AudioFx.HIGHPASS, enhance = false) } },
                            onCompare = ::compare, onCancel = { closeWork(false) }, onDone = { closeWork(true) })
                        12 -> PhoneVoiceSheet(fx, everyOne, onAll = ::spreadSound,
                            onPick = { id -> if (fx.voice == id) hear(open.kind, open.index) else retune(everyOne) { it.copy(voice = id) } },
                            onPitch = { p -> retune(everyOne) { it.copy(pitch = p) } }, onCancel = { closeWork(false) }, onDone = { closeWork(true) })
                        else -> PhoneExtractSheet(host, path, span.first, span.second, soundOff,
                            onMuted = { off -> soundOff = off; onHistory(open.base.push(pulled(open.base.present, open.kind, open.index, off))) },
                            onSoon = ::soon, onUndo = { closeWork(false) }, onDone = { closeWork(true); host.message(s.extracted) })
                    }
                }
            }
            14 -> job?.let { open ->
                val t = open.base.present
                val source = if (open.kind == 2) t.overlays.getOrNull(open.index)?.source else t.clips.getOrNull(open.index)?.source
                val span = if (open.kind == 2) t.overlays.getOrNull(open.index)?.let { it.from to it.duration * it.speed } else t.clips.getOrNull(open.index)?.let { it.start to it.duration * it.speed }
                if (source != null && span != null) PhoneReverseSheet(host, host.resolve(t, source), span.first, span.second, original, soundOff, everyOne,
                    onAll = { all -> if (open.kind != 0) soon() else if (all) { everyOne = true; flip(true) } else showFlip(false, original, soundOff) },
                    onOriginal = { showFlip(everyOne, it, soundOff) }, onMuted = { showFlip(everyOne, original, it) }, onPreview = { hear(open.kind, open.index) },
                    onReset = { showFlip(false, true, false) }, onSoon = ::soon, onCancel = { closeWork(false) }, onDone = { closeWork(true) })
            }
            15 -> job?.let { open ->
                val t = open.base.present
                val used = t.clips.getOrNull(open.index)?.source
                val known = (t.clips.map { it.source } + library).filter { it.isNotEmpty() && it != used }.distinct()
                val items = (listOfNotNull(media?.takeIf { it !in known }) + known).map { it to host.resolve(t, it) }
                PhoneReplaceSheet(host, items, media, keepEffects, keepAudio,
                    onKeepEffects = { swapMedia(effects = it) }, onKeepAudio = { swapMedia(audio = it) },
                    onPick = { src -> swapMedia(src, t.clips.filter { it.source == src }.maxOfOrNull { it.start + it.duration * it.speed } ?: 0.0) },
                    onBrowse = { scope.launch { val picked = host.pickClips(current.present); if (picked == null) browsing = true else picked.firstOrNull()?.let { swapMedia(it.source, it.duration) } } },
                    onCancel = { closeWork(false) }, onDone = { closeWork(true) })
            }
            16 -> job?.let { open ->
                val now = arranged ?: open.base.present
                PhoneRearrangeSheet(host, now.clips, order, now.clips.map { host.resolve(now, it.source) }, onMove = ::shift, onSort = ::sortClips,
                    onReset = { arranged = null; order = open.base.present.clips.indices.toList(); onHistory(open.base) },
                    onCancel = { closeWork(false) }, onDone = ::finishOrder)
            }
        }
    }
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
    LaunchedEffect(wantEffects, selected) { if (wantEffects >= 0 && wantEffects == selected) { openEffects(1); wantEffects = -1 } }
    fun closeSheets() { dim = null; pace = null; masking = null; loud = null; anims = null; effects = null; sheet = null; fxSheet = 0 }
    fun deselectAll() { DeskLayout.part = null; closeSheets(); allPicked = false; voicePick = -1; if (overlay >= 0) onOverlay(-1); if (selected >= 0) onPicked(-1) }
    CompositionLocalProvider(LocalDismiss provides dismiss, LocalLogTimeline provides timeline) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Mo.Bg)) {
        if (wide) {
            val popup = popupNow()
            // record ka dabba timeline par, aur baayen panel me purani recordings
            fun voiceNow() { if (DeskLayout.media) DeskLayout.open(Dock.VOICE); onVoiceover() }
            val openExportNow = { if (playing) onPlay(); ratioOnly = false; exportOpen = true }
            val actions = DeskTrackActions(
                zoom = onZoom, seek = onSeek,
                select = { i -> DeskLayout.part = null; allPicked = false; voicePick = -1; if (i != selected) onSelect(i); if (i != selected && i in timeline.clips.indices) onSeek(TimelineModel.starts(timeline)[i]) },
                commit = ::edit, moved = onPicked,
                pickOverlay = { i -> DeskLayout.part = null; onOverlay(i); if (i >= 0) voicePick = -1; if (i != overlay && i in timeline.overlays.indices) onSeek(timeline.overlays[i].start) },
                pickVoice = { i -> voicePick = i; onPicked(-1); onOverlay(-1) }, moveVoice = { i, start -> edit(Voices.move(current.present, i, start)) },
                trimVoice = { i, v -> val now = current.present; edit(now.copy(voices = now.voices.mapIndexed { k, o -> if (k == i) v else o })) },
                text = { i, line -> showPart(Picked(Part.TEXT, i, line = line)) }, preset = { i -> showPart(Picked(Part.PRESET, i)) }, caption = { i -> captionLine = i },
                // khali jod: baayen transitions khulte hain, card dabate hi usi par lagta hai
                transition = { i -> if (timeline.clips[i].transition.isEmpty()) DeskLayout.open(Dock.TRANSITIONS); showPart(Picked(Part.TRANSITION, i)) },
                add = ::import, addOverlay = { choosePicture(-1) }, soon = ::soon,
                flag = { t -> onForce(current.push(t)) }, effects = { i -> val at = Picked(Part.EFFECT, i); showPart(if (at.on(timeline)) at else at.copy(part = Part.PRESET)) },
                addVoice = { if (timeline.clips.isEmpty()) host.message(s.emptyHint) else voiceNow() }, addSound = { DeskLayout.open(Dock.AUDIO) }, clear = ::deselectAll,
            )
            val commands = DeskCommands(
                import = ::import, export = openExportNow, ratio = { if (playing) onPlay(); ratioOnly = true; exportOpen = true },
                canvas = { if (playing) onPlay(); DeskLayout.back = true; DeskLayout.inspector = true }, undo = { onForce(history.undo()) }, redo = { onForce(history.redo()) },
                split = ::splitNow, delete = ::deleteNow, duplicate = ::duplicateNow, newScene = ::newScene, key = ::toggleKey,
                crop = { val o = timeline.overlays.getOrNull(overlay); if (o == null) openRotate(crop = true) else if (Stickers.isSticker(o.source)) soon() else { if (playing) onPlay(); cutting = 2 } },
                linked = { edit(timeline.copy(linked = !timeline.linked)); host.message(if (timeline.linked) s.unlinkedHint else s.linkedHint) },
                // Inspector ke tab: phone wali sheet nahi khulti
                curve = { if (playing) onPlay(); closeSheets(); DeskLayout.open(Inspect.MOTION) },
                voiceover = ::voiceNow, addOverlay = { choosePicture(-1) }, adjust = { closeSheets(); DeskLayout.open(Inspect.ADJUST) },
                speed = { closeSheets(); DeskLayout.open(Inspect.SPEED) }, mask = { closeSheets(); DeskLayout.open(Inspect.MASK) }, closeSheets = { closeSheets(); DeskLayout.inspect = Inspect.BASIC },
                background = { openKey(if (overlayPicked) 2 else 1) }, cleanup = { if (overlayPicked) onVideo { cleanUp(2) } else cleanUp(0) },
                voiceFx = { if (!host.canMakeFiles) soon() else if (overlayPicked) onVideo { fxSheet = 3 } else fxSheet = 1 },
                reverse = { if (overlayPicked) onVideo(::reverseOverlay) else reverse() }, say = { host.message(it) }, pick = ::pickPart,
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
            if (exportOpen && !ratioOnly) DeskExport(ExportSettings.parse(timeline.export), timeline.totalSeconds, host.maxExportHeight(), timeline.format, state.project,
                ::setExport, { exportOpen = false }, { exportOpen = false
                    org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)")
                    onExport() }, commands.soon) {
                rememberFrame(host, timeline.clips.firstOrNull()?.let { host.resolve(timeline, it.source) }, timeline.clips.firstOrNull()?.start ?: 0.0)
                    ?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) }
            }
            DesktopEditor(host, state, commands, stage, popup.first, popup.second, panelLayer, session?.let { org.droidhubworld.timeline.ui.desktop.library.DeskVoice(it, prompter, ::leaveVoice) })
            if (stickers != null) Dialog(onDismissRequest = { stickers = null }) {
                StickerSheet(host, ::placeSticker, { stickers = null }, { val which = stickers ?: -1; stickers = null; choosePicture(which) }, Modifier.width(420.dp).height(640.dp))
            }
            return@BoxWithConstraints
        }
        // sheet khuli ho to preview chhota (transitions ki sheet ko thodi zyada jagah)
        val tool = toolNow()
        val cap = if (tool != 0) (when (tool) { 2 -> 0.45f; 6, 7, 8 -> 0.53f; 9 -> 0.44f; 10, 11 -> 0.42f; 12 -> 0.4f; 13, 14 -> 0.45f; 15 -> 0.5f; 16 -> 0.53f; 17 -> 0.36f; 18 -> 0.4f; 19, 20 -> 0.36f; 23 -> 0.38f; 24 -> 0.42f; 25 -> 0.5f; 26, 27 -> 0.45f; 28 -> 0.47f; else -> 0.48f }) else if (sheet != null) 0.5f else if (fxSheet != 0 || effects != null || anims != null || loud != null) 0.5f else if (pace != null) 0.42f else if (masking != null) 0.55f else if (exportOpen) (if (ratioOnly) 0.55f else 0.3f) else if (panel == Panel.TRANSITION) 0.48f else if (voice) 0.46f else if (dim != null) (if (adjusting) 0.42f else 0.5f) else 1f
        PhoneLayout(full, voice, recording || audio.recording, cap, stage, quickBar, tracks, toolPopup, panelLayer, tool, toolSheet) {
        val slideIn = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
        val slideOut = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
        // script likhne ki poori sheet (tool sheet ke upar)
        if (prompter.editing && audio.open != 0) ScriptEditor(prompter)
        if (stickers != null || panel == Panel.TEXT) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
        // Titles: Sticker jaisi badi sheet (92% height)
        AnimatedVisibility(panel == Panel.TEXT, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Mo.Bg).pointerInput(Unit) { }) { panelBody(Panel.TEXT) }
        }
        AnimatedVisibility(stickers != null, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            StickerSheet(host, ::placeSticker, { stickers = null }, { val which = stickers ?: -1; stickers = null; choosePicture(which) }, Modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)))
        }
        }
    }
    }
}

/** Hamesha wahi lambda, andar naya kaam: taaki neeche wala composable bekaar me dobara na bane. */
@Composable
private fun steady0(f: () -> Unit): () -> Unit { val now by rememberUpdatedState(f); return remember { { now() } } }
@Composable
private fun <A> steady(f: (A) -> Unit): (A) -> Unit { val now by rememberUpdatedState(f); return remember { { a: A -> now(a) } } }
@Composable
private fun <A, B> steady2(f: (A, B) -> Unit): (A, B) -> Unit { val now by rememberUpdatedState(f); return remember { { a: A, b: B -> now(a, b) } } }
