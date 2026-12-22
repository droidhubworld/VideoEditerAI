package org.droidhubworld.timeline.ui.editor

import org.droidhubworld.timeline.ui.desktop.inspector.rememberColor
import org.droidhubworld.timeline.ui.desktop.DeskDropper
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
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.rememberShape
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.*

private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/**
 * Editor ka dimaag: chunav, sheets aur saare kaam (phone aur desktop dono yahi karte hain).
 * Dikhane ka dhancha alag-alag: phone `ui/mobile/PhoneLayout`, desktop `ui/desktop/DesktopEditor`.
 */
@Composable
internal fun EditorCore(
    host: TimelineHost, history: History, onHistory: (History) -> Unit, time: Double, selected: Int, zoom: Float, playing: Boolean,
    canExport: Boolean, preview: @Composable (Modifier) -> Unit,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onPicked: (Int) -> Unit, onPlay: () -> Unit, onExport: () -> Unit,
    onBack: (() -> Unit)?, onSave: (() -> Unit)?, onNew: (() -> Unit)?,
    autoSave: Boolean, onAutoSave: ((Boolean) -> Unit)?,
    overlay: Int = -1, onOverlay: (Int) -> Unit = {},
    onVoiceover: () -> Unit = {}, onVoice: (Int) -> Unit = {},
    voice: Boolean = false, onCloseVoice: () -> Unit = {}, onRecording: (Boolean) -> Unit = {}, prompter: Teleprompter = remember { Teleprompter() },
    /** Chaudi screen (desktop): wahi tools, library baayen aur inspector daayen. */
    wide: Boolean = false, project: DesktopProject? = null,
    /** Taale ko dekhe bina: undo / redo aur patti ke sar wale button. */
    onForce: (History) -> Unit = onHistory,
) {
    val s = LocalEditorLabels.current
    val timeline = history.present
    val current by rememberUpdatedState(history)
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf<Panel?>(null) }
    var before by remember { mutableStateOf<History?>(null) }   // sheet khulte waqt ki halat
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
    var captions by remember { mutableStateOf(false) }
    var captionLine by remember { mutableStateOf(-1) }
    var voicePick by remember { mutableStateOf(-1) }   // chuna voiceover (-1 = koi nahi)
    LaunchedEffect(selected, overlay) { if (selected >= 0 || overlay >= 0) voicePick = -1 }
    var allPicked by remember { mutableStateOf(false) }   // desktop: "Select all"
    LaunchedEffect(selected, overlay, voicePick) { if (selected >= 0 || overlay >= 0 || voicePick >= 0) allPicked = false }
    PanelBackHandler(voicePick >= 0) { voicePick = -1 }
    PanelBackHandler(captions) { captions = false }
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
        edit(Voices.add(muted, Voice(c.source, at, c.duration, from = c.start, total = c.start + c.duration, original = c.original, effects = c.effects)))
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
    PanelBackHandler(dim != null) { dim = null }
    fun setOpacity(value: Double, all: Boolean) {
        val base = dim ?: return
        val t = base.present
        // keyframe wali tasveer: badlav isi pal ke keyframe me
        val moving = if (onOverlayPick) t.overlays.getOrNull(overlay)?.let { it.keys to (time - it.start).coerceIn(0.0, it.duration) to it.opacity }
            else t.clips.getOrNull(selected)?.let { it.keys to (time - TimelineModel.starts(t)[selected]).coerceIn(0.0, it.duration) to it.opacity }
        if (!all && moving != null && moving.first.first.isNotEmpty()) {
            val (keys, opacity) = moving
            val next = Keys.set(keys.first, keys.second) { it.copy(alpha = (value / maxOf(0.01, opacity)).coerceIn(0.0, 1.0)) }
            onHistory(base.push(if (onOverlayPick) t.copy(overlays = t.overlays.mapIndexed { i, o -> if (i == overlay) o.copy(keys = next) else o })
                else t.copy(clips = t.clips.mapIndexed { i, c -> if (i == selected) c.copy(keys = next) else c })))
            return
        }
        onHistory(base.push(
            if (onOverlayPick) t.copy(overlays = t.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(opacity = value) else o })
            else t.copy(clips = t.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(opacity = value) else c })))
    }
    fun setAdjust(map: Map<String, Double>, all: Boolean) {
        val base = dim ?: return
        val t = base.present
        if (onOverlayPick) { onHistory(base.push(t.copy(overlays = t.overlays.mapIndexed { i, o -> if (all || i == overlay) o.copy(adjust = map) else o }))); return }
        onHistory(base.push(t.copy(clips = t.clips.mapIndexed { i, c -> if (all || i == selected) c.copy(adjust = map) else c })))
    }
    // playhead kisi beat ke bahut paas ho to cut theek beat par
    fun cutAt(can: (Double) -> Boolean) = Beats.snap(time, BeatCache.all(host, timeline)).takeIf(can) ?: time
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
    fun withKeys(t: Timeline, at: Pair<Int, Int>, keys: (String) -> String) =
        if (at.first == 1) t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == at.second) o.copy(keys = keys(o.keys)) else o })
        else t.copy(clips = t.clips.mapIndexed { k, c -> if (k == at.second) c.copy(keys = keys(c.keys)) else c })
    // khuli sheet: (nishana, khulte waqt ki halat); curve me pehle keyframe ka number bhi
    var masking by remember { mutableStateOf<Pair<Pair<Int, Int>, History>?>(null) }
    var canvasOpen by remember { mutableStateOf<History?>(null) }
    var exportOpen by remember { mutableStateOf(false) }
    var ratioOnly by remember { mutableStateOf(false) }   // main menu ka "Aspect ratio": sirf ratio chunna
    var canvasDrop by remember { mutableStateOf(false) }   // Background: rang player se chunna
    LaunchedEffect(canvasOpen == null) { if (canvasOpen == null) canvasDrop = false }
    var curving by remember { mutableStateOf<Triple<Pair<Int, Int>, Int, History>?>(null) }
    LaunchedEffect(selected, overlay) { masking = null; curving = null }
    PanelBackHandler(masking != null || curving != null || canvasOpen != null || exportOpen) { exportOpen = false; (masking?.second ?: curving?.third ?: canvasOpen)?.let(onHistory); masking = null; curving = null; canvasOpen = null }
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
        edit(withKeys(timeline, at) { Keys.toggle(it, local) })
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
    PanelBackHandler(sheet != null) { sheet = null }
    // video overlay ke tools: tasveer par batao ki ye video ke liye hai
    fun onVideo(run: (Overlay) -> Unit) { val o = timeline.overlays.getOrNull(overlay) ?: return; if (o.isVideo) run(o) else videoOnly() }
    fun setPicture(i: Int, o: Overlay) { val now = current.present; edit(now.copy(overlays = now.overlays.mapIndexed { k, it -> if (k == i) o else it })) }
    fun extractOverlay(o: Overlay) {
        if (o.speed != 1.0 || o.curve.isNotEmpty()) return host.message(s.extractSpeed)
        val now = current.present
        edit(Voices.add(now.copy(overlays = now.overlays.mapIndexed { k, it -> if (k == overlay) o.copy(volume = 0.0) else it }),
            Voice(o.source, o.start, o.duration, from = o.from, total = maxOf(o.total, o.from + o.duration), original = o.original, effects = o.effects)))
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
    PanelBackHandler(effects != null) { effects = null }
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
        before = current; panel = p
    }
    fun cancel() { org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "cancel ${panel}"); before?.let(onHistory); panel = null }
    fun done() {
        org.droidhubworld.timeline.debug.EditorLog.event("PANEL", "done $panel")
        before?.let { b -> onHistory(if (current.present == b.present) b else b.push(current.present)) }
        panel = null
    }
    PanelBackHandler(panel != null) { cancel() }

    // Rotate ka poora parda: shuru ka haal yaad rahe, poora badlav ek hi undo
    var turning by remember { mutableStateOf<History?>(null) }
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
        turning = current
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
    val session = if (voice) rememberVoiceSession(host, timeline, time, playing, onPlay, onSeek, onRecording, ::edit, apart = wide) else null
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
        RotateScreen(cropping, spinning, spinShape, timeline.format, playing, ((time - start) / spinning.duration).toFloat().coerceIn(0f, 1f),
            onPlay = {
                if (!playing) { if (time < start || time >= end - 0.05) onSeek(start); stopAt = end }
                onPlay()
            },
            onSeek = { onSeek(start + it * (end - start)) },
            onChange = { c -> val t = spun.present; onHistory(spun.push(t.copy(clips = t.clips.mapIndexed { i, o -> if (i == selected) c else o }))) },
            onMenu = ::soon, onCancel = { closeRotate(false) }, onDone = { closeRotate(true) }, preview = preview)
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
        if (!taken.isEmpty) DeskClipboard.put(taken) { host.resolve(timeline, it) }
    }
    fun pasteNow() {
        val now = current.present
        val taken = DeskClipboard.take { host.resolve(now, it) }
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
        val format = if (chosen.ratio == "9:16" || chosen.ratio == "16:9") chosen.ratio else timeline.format
        if (timeline.export != code || timeline.format != format) onHistory(current.copy(present = timeline.copy(export = code, format = format)))
    }
    fun newScene() { edit(timeline.copy(clips = timeline.clips + Clip())) }
    val dismiss = remember { DismissStack() }
    // phone aur desktop dono yahi tukde lagate hain (sirf jagah alag)
    val stage: @Composable BoxScope.() -> Unit = {
                preview(Modifier.fillMaxSize())
                // export aur ⋮ preview ke upar daayen (alag patti nahi)
                if (!voice && panel == null && !full && !wide) Box(Modifier.align(Alignment.TopEnd)) {
                    MobileTopBar(onSave, current.dirty, canExport, { if (playing) onPlay(); ratioOnly = false; exportOpen = true }, onNew, autoSave, onAutoSave,
                        onRec = { if (org.droidhubworld.timeline.debug.EditorLog.recording) org.droidhubworld.timeline.debug.EditorLog.stop(timeline) else org.droidhubworld.timeline.debug.EditorLog.start(timeline) })
                }
                // popup ke bahar (preview par) dabane se sabse upar wala popup band
                if (dismiss.outsideCloses) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
                if (canvasDrop && canvasOpen != null || wide && DeskLayout.dropping) {
                    val starts = TimelineModel.starts(timeline)
                    val at = starts.indexOfLast { it <= time + 1e-6 }.coerceAtLeast(0)
                    val dropClip = timeline.clips.getOrNull(at)
                    val dropPath = dropClip?.let { host.resolve(timeline, it.source) }
                    val dropFrame = if (dropClip != null && !Overlay(dropClip.source).isVideo) rememberPicture(host, dropPath)
                        else rememberFrame(host, dropPath, dropClip?.let { TimelineModel.sourceTime(it, (time - starts[at]).coerceAtLeast(0.0)) } ?: 0.0, full = true)
                    if (wide) DeskDropper(dropFrame, s.prop(Prop.DROPPER_HINT), { hex ->
                        val kept = CanvasBack.parse(CanvasBack.switched(current.present.canvas, true))?.opacity ?: 100
                        edit(current.present.copy(canvas = CanvasBack.color(hex, kept))); rememberColor(host, hex); DeskLayout.dropping = false
                    }, Modifier.matchParentSize())
                    else PreviewDropper(dropFrame, if (timeline.format == "16:9") 16f / 9f else 9f / 16f, "",
                        { edit(timeline.copy(canvas = it)) }, Modifier.matchParentSize())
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
                if (masks && !aimOff && aim != null && shot != null) MaskGuide(aimMask, timeline.format, { w, h -> spot(w, h) }, ::setMask, Modifier.matchParentSize(), onStart = { if (wide) masking = aim to current })
                else if (aimOff) Unit
                else if (aim != null && aimKeys.isNotEmpty() && inside && !playing && !voice && panel == null && curving == null) KeyDrag(timeline.format,
                    onStart = { dragBase = current; dragged = current.present },
                    onDrag = { dx, dy, zoom, turn ->
                        val base = dragBase
                        val t = dragged
                        if (base != null && t != null) {
                            val next = withKeys(t, aim) { keys ->
                                Keys.set(keys, local) {
                                    it.copy(x = (it.x + dx).coerceIn(-0.9, 0.9), y = (it.y + dy).coerceIn(-0.9, 0.9), scale = (it.scale * zoom).coerceIn(0.35, 3.0), turn = it.turn + turn)
                                }
                            }
                            dragged = next
                            onHistory(base.push(next))
                        }
                    }, modifier = Modifier.matchParentSize())
                // chuni main clip: preview par seedha pinch (zoom in / out) aur khinch (khiskav); beech par chipakta hai, rekhayen dikhti hain
                else if (aim != null && aim.first == 0 && !playing && !voice && panel == null && curving == null && (wide || masking == null)) {
                    val stage = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
                    var snap by remember { mutableStateOf(0) }   // 1 = beech khada, 2 = beech aada, 4 = zoom 1x
                    var loose by remember { mutableStateOf(Offset.Zero) }
                    var felt by remember { mutableStateOf(-1) }   // pichhle pal ke flags (-1 = gesture abhi shuru)
                    KeyDrag(timeline.format,
                        onStart = { dragBase = current; dragged = current.present; felt = -1; loose = Place.parse(timeline.clips[aim.second].place).let { Offset(it.x.toFloat(), it.y.toFloat()) } },
                        onDrag = { dx, dy, pinch, _ ->
                            val base = dragBase; val t = dragged
                            val c = t?.clips?.getOrNull(aim.second)
                            if (base != null && t != null && c != null) {
                                var z = (c.zoom * pinch).coerceIn(0.3, 4.0)
                                var flags = 0
                                if (z in 0.96..1.04) { z = 1.0; flags = flags or 4 }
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
                                if (felt >= 0 && (flags and felt.inv() != 0 || (c.zoom - 1) * (z - 1) < 0)) host.buzz()
                                felt = flags
                                val next = TimelineModel.update(t, aim.second, c.copy(zoom = z, panX = px, panY = py, place = place.write()))
                                dragged = next
                                onHistory(base.push(next))
                            }
                        }, modifier = Modifier.matchParentSize(), onEnd = { snap = 0 })
                    // cyan chaukhata + kinaron par beech ke nishaan (jaise editor apps me); chipakne par poori rekha
                    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.aspectRatio(stage).drawBehind {
                            val cyan = if (wide) Mo.Pick else Color(0xFF7FDBFF)
                            drawRect(cyan.copy(alpha = if (wide) 1f else 0.55f), style = androidx.compose.ui.graphics.drawscope.Stroke(if (wide) 2.dp.toPx() else 1.5f))
                            if (wide) for (corner in listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)))
                                drawRect(cyan, corner - Offset(5.dp.toPx(), 5.dp.toPx()), androidx.compose.ui.geometry.Size(10.dp.toPx(), 10.dp.toPx()))
                            val tick = 10.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2
                            val lit = if (snap and 1 != 0) 1f else 0.55f
                            val litY = if (snap and 2 != 0) 1f else 0.55f
                            drawLine(cyan.copy(alpha = lit), Offset(cx, 0f), Offset(cx, if (snap and 1 != 0) size.height else tick), 1.5f)
                            drawLine(cyan.copy(alpha = lit), Offset(cx, size.height), Offset(cx, size.height - tick), 1.5f)
                            drawLine(cyan.copy(alpha = litY), Offset(0f, cy), Offset(if (snap and 2 != 0) size.width else tick, cy), 1.5f)
                            drawLine(cyan.copy(alpha = litY), Offset(size.width, cy), Offset(size.width - tick, cy), 1.5f)
                        })
                        if (wide) Box(Modifier.aspectRatio(stage)) {
                            val turned = aim.second
                            RotateHandle(timeline.clips[turned].rotate, onStart = { dragBase = current; dragged = current.present }, onTurn = { v ->
                                val base = dragBase; val t = dragged; val c = t?.clips?.getOrNull(turned)
                                if (base != null && t != null && c != null && c.rotate != v) { val next = TimelineModel.update(t, turned, c.copy(rotate = v)); dragged = next; onHistory(base.push(next)) }
                            })
                        }
                    }
                }
                if (wide && aim != null && aimKeys.isNotEmpty() && !aimOff && !playing && !voice && panel == null && DeskLayout.inspector && DeskLayout.inspect == Inspect.MOTION)
                    MotionPath(aimKeys, aimLength, if (timeline.format == "16:9") 16f / 9f else 9f / 16f, { w, h, key -> spot(w, h, key) }, Modifier.matchParentSize())
                // khali project: beech me jodne ka card (design ki empty screen)
                if (timeline.clips.isEmpty() && !voice && wide) Column(Modifier.align(Alignment.Center).background(Color.Black).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EdIcon(Icon.Clapper, 44.dp, Ed.Dim)
                    Text(s.deskNotes.split('|')[4], color = Ed.Text, fontSize = 14.sp)
                    Text(s.deskNotes.split('|')[5], color = Ed.Dim, fontSize = 12.sp)
                }
                else if (timeline.clips.isEmpty() && !voice) Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(18.dp)).background(Mo.Surface).clickable(onClick = ::import).padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EdIcon(Icon.Plus, 30.dp, Mo.Pick)
                    Text(s.emptyHint, color = Mo.Text, fontSize = 14.sp)
                }
                // upar baayen naam, neeche baayen video ka roop
                if (!voice && panel == null && !full && !wide) Text("JugnuClip", Modifier.align(Alignment.TopStart).padding(horizontal = 8.dp, vertical = 10.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.42f)).padding(horizontal = 12.dp, vertical = 7.dp), color = Color.White, fontSize = 13.sp)
                if (!voice && !full && !wide) Text(ExportSettings.parse(timeline.export).ratio.ifEmpty { timeline.format }, Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.42f)).padding(horizontal = 8.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp)
                if (voice) { if (wide) org.droidhubworld.timeline.ui.desktop.library.DeskPrompter(host, prompter, recording) else TeleprompterCard(prompter, recording) }
                if (!voice && !wide) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { IconBtn(Icon.Full, { full = !full }, size = 22.dp, tint = Mo.Text) }
    }
    val quickBar: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, timeline.clips.isNotEmpty(), size = 26.dp, tint = Mo.Text)
                    IconBtn(Icon.Cut, { edit(TimelineModel.split(timeline, cutAt { TimelineModel.canSplit(timeline, it) })) }, TimelineModel.canSplit(timeline, time), size = 24.dp, tint = Mo.Text)
                    if (!voice) IconBtn(if (inside && Keys.at(aimKeys, local) >= 0) Icon.KeyframeOff else Icon.Keyframe, ::toggleKey, aim != null, size = 24.dp, tint = Mo.Text)   // clip chune bina band
                    // text / sticker / awaaz main track ke saath chalen ya nahi; koi clip / overlay chuna ho tabhi dikhta hai
                    if (!voice && aim != null) IconBtn(if (timeline.linked) Icon.Chained else Icon.Link, { edit(timeline.copy(linked = !timeline.linked)); host.message(if (timeline.linked) s.unlinkedHint else s.linkedHint) }, size = 24.dp, tint = if (timeline.linked) Mo.Pick else Mo.Dim)
                    if (!voice && inside && Keys.between(aimKeys, local) >= 0) IconBtn(Icon.Curve, {
                        if (playing) onPlay()
                        aim?.let { curving = Triple(it, Keys.between(aimKeys, local), current) }
                    }, size = 24.dp, tint = Mo.Text)
                    Spacer(Modifier.weight(1f))
                    IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                    IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty(), size = 22.dp, tint = Mo.Text)
                }
    }
    val tracks: @Composable (Modifier) -> Unit = { m ->
                // samay badalne par MobileTimeline dobara na bane: samay lambda se, aur har callback sthir
                val clockNow by rememberUpdatedState(time)
                val timeOf = remember { { clockNow } }
                MobileTimeline(host, timeline, timeOf, selected, zoom, steady(onZoom), steady(onSeek), steady { i: Int -> onSelect(i); if (i != selected && i in timeline.clips.indices) onSeek(TimelineModel.starts(timeline)[i]) }, steady(::edit),
                    onMoved = steady(onPicked), onText = steady { i: Int -> open(Panel.TEXT, i) }, onSound = steady0 { open(Panel.SOUND) }, onTransition = steady { i: Int -> open(Panel.TRANSITION, i) }, onAdd = steady0(::import), onOverlay = steady0 { choosePicture(-1) },
                    overlay = overlay, onPickOverlay = steady { i: Int -> onOverlay(i); if (i != overlay && i in timeline.overlays.indices) onSeek(timeline.overlays[i].start) }, onCaption = steady { i: Int -> captionLine = i }, onVoice = steady { i: Int -> voicePick = if (voicePick == i) -1 else i; if (voicePick >= 0) { onPicked(-1); onOverlay(-1) } },
                    voicePick = voicePick, onTrimVoice = steady2 { i: Int, v: Voice -> val t = current.present; edit(t.copy(voices = t.voices.mapIndexed { k, o -> if (k == i) v else o })) },
                    onMoveVoice = steady2 { i: Int, start: Double -> edit(Voices.move(current.present, i, start)) },
                    modifier = m, playing = playing)
    }
    val popupNow: @Composable () -> Pair<Int, @Composable () -> Unit> = {
                val picture = timeline.overlays.getOrNull(overlay)
                val popup: Pair<Int, @Composable () -> Unit> = if (session != null && !wide) 0 to { VoiceControls(recording, session.seconds, prompter.shown,
                    onPrompter = { prompter.shown = !prompter.shown; prompter.settings = false },
                    onStart = session.start, onStop = session.stop, onDone = ::leaveVoice) }
                else if (dim != null && adjusting && (picture != null || selected in timeline.clips.indices)) 1 to { val values = picture?.adjust ?: timeline.clips[selected].adjust
                    AdjustSheet(values, dimAll, { id, v -> setAdjust(if (v == 0.0) values - id else values + (id to v), dimAll) },
                        { dimAll = it; setAdjust(values, it) }, { dim = null }, if (picture != null) Adjust.IDS - Adjust.DETAIL else Adjust.IDS) }
                else if (loud != null) 2 to loudSheet@{ val (kind, i, _) = loud ?: return@loudSheet   // ✓ se loud null ho jaye to popup bachi recomposition me na girey
                    val now = when (kind) {
                        0 -> timeline.clips.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        1 -> timeline.overlays.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                        else -> timeline.voices.getOrNull(i)?.let { Triple(it.volume, it.fadeIn, it.fadeOut) }
                    }
                    if (now != null) VolumeSheet(now.first, now.second, now.third, loudAll,
                        { loudAll = it; if (it) setLoud(now.first, now.second, now.third, true) else setLoud(now.first, now.second, now.third, false) },
                        { v, up, down -> setLoud(v, up, down, loudAll) }, ::cancelLoud, { loud = null }) }
                else if (pace?.first == 1 && pace!!.second in timeline.overlays.indices) 3 to paceOver@{ val (_, i, base) = pace ?: return@paceOver
                    val over = timeline.overlays[i]
                    val same = { o: Overlay -> if (over.curve.isEmpty()) TimelineModel.withSpeed(o, over.speed) else TimelineModel.withCurve(o, over.curve) }
                    SpeedSheet(over.speed, over.curve, base.present.overlays[i].duration, over.duration, paceAll,
                        { paceAll = it; setOverlayPace(it, same) },
                        { v -> setOverlayPace(paceAll) { TimelineModel.withSpeed(it, v) } }, { v -> setOverlayPace(paceAll) { TimelineModel.withCurve(it, v) } },
                        ::cancelPace, { pace = null }) }
                else if (pace?.first == 0 && pace!!.second in timeline.clips.indices) 4 to paceClip@{ val (_, i, base) = pace ?: return@paceClip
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
                else if (effects?.first == 1 && selected in timeline.clips.indices) 7 to { val clip = timeline.clips[selected]
                    EffectsSheet(rememberFrame(host, host.resolve(timeline, clip.source), clip.start), clip.motion, effectsAll,
                        { effectsAll = it; setEffect(clip.motion, it) }, { setEffect(it, effectsAll) }, { host.message(s.comingSoon) }, { effects = null }) }
                else if (effects?.first == 2 && picture != null) 8 to { EffectsSheet(rememberOverlayPicture(host, timeline, picture.source), picture.motion, effectsAll,
                    { effectsAll = it; setEffect(picture.motion.ifEmpty { "none" }, it) }, { setEffect(it, effectsAll) }, { host.message(s.comingSoon) }, { effects = null }) }
                else if (sheet != null && picture != null) 9 to overlaySheet@{ val shown = sheet ?: return@overlaySheet; OverlaySheet(shown.first, picture, rememberOverlayPicture(host, timeline, picture.source), sheetAll,
                    { sheetAll = it; setOverlay(picture, it) }, { setOverlay(it, sheetAll) },
                    { sheet = null }) }
                else if (dim != null && !adjusting && (picture != null || selected in timeline.clips.indices)) 10 to { val value = (picture?.opacity ?: timeline.clips[selected].opacity) * Keys.value(Keys.parse(aimKeys), local).alpha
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
                else if (canvasOpen != null) 15 to { CanvasSheet(timeline.canvas, rememberFrame(host, timeline.clips.firstOrNull()?.let { host.resolve(timeline, it.source) }, timeline.clips.firstOrNull()?.start ?: 0.0),
                    canvasDrop, { if (playing) onPlay(); canvasDrop = !canvasDrop },
                    { scope.launch { host.pickImages(timeline)?.firstOrNull()?.let { edit(timeline.copy(canvas = CanvasBack.image(it))) } ?: host.message(s.canvasNames.split(',').getOrElse(3) { "Style" }) } },
                    CanvasBack.parse(timeline.canvas)?.image?.let { rememberPicture(host, host.resolve(timeline, it)) }, { edit(timeline.copy(canvas = it)) }, { canvasOpen?.let(onHistory); canvasOpen = null }, { canvasOpen = null }, Modifier.fillMaxSize()) }
                else if (masking != null && aim != null && !wide) 16 to { MaskSheet(aimMask, ::setMask, { masking?.second?.let(onHistory); masking = null }, { masking = null }, Modifier.fillMaxSize()) }
                else if (curving != null) 17 to { curving?.let { (at, index, base) ->
                    val keys = if (at.first == 1) timeline.overlays.getOrNull(at.second)?.keys else timeline.clips.getOrNull(at.second)?.keys
                    KeyCurveSheet(Keys.parse(keys.orEmpty()).getOrNull(index)?.ease.orEmpty(),
                        { ease -> onHistory(base.push(withKeys(base.present, at) { Keys.ease(it, index, ease) })) },
                        { host.message(s.keyHelp) }, { onHistory(base); curving = null }, { curving = null }, Modifier.fillMaxSize())
                } }
                else if (voicePick in timeline.voices.indices) 18 to { MobileToolbar({ voicePick = -1 }) {
                    MobileTool(Icon.Note, s.soundTool) { open(Panel.SOUND) }
                    MobileTool(Icon.Scissors, s.split, Voices.canSplit(timeline, voicePick, time)) { edit(Voices.split(timeline, voicePick, cutAt { Voices.canSplit(timeline, voicePick, it) })) }
                    MobileTool(Icon.Trash, s.delete) { edit(Voices.delete(timeline, voicePick)); voicePick = -1 }
                    MobileTool(Icon.Speaker, s.volumeLabel) { openLoud(2, voicePick) }
                    MobileTool(if (timeline.voices.getOrNull(voicePick)?.muted == true) Icon.Speaker else Icon.Mute, if (timeline.voices.getOrNull(voicePick)?.muted == true) s.unmute else s.mute) { edit(timeline.copy(voices = timeline.voices.mapIndexed { k, v -> if (k == voicePick) v.copy(muted = !v.muted) else v })) }
                    MobileTool(Icon.Motion, s.fade) { openLoud(2, voicePick) }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { cleanUp(1) }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { fxSheet = 2 }
                    ToolDivider()
                    MobileTool(Icon.Copy, s.duplicate) { duplicateVoice() }
                    SoonTools(s.soonVoice.split(',').filter { it != s.fade }.joinToString(","), ::soon)
                } }
                else if (picture != null) 19 to { MobileToolbar({ onOverlay(-1) }) {
                    // aawaz / raftaar wale tools sirf video overlay par; tasveer par batate hain
                    MobileTool(Icon.Scissors, s.split, TimelineModel.canSplitOverlay(timeline, overlay, time)) { edit(TimelineModel.splitOverlay(timeline, overlay, cutAt { TimelineModel.canSplitOverlay(timeline, overlay, it) })) }
                    MobileTool(Icon.Trash, s.delete) { edit(TimelineModel.deleteOverlay(timeline, overlay)); onOverlay(-1) }
                    MobileTool(Icon.Filters, s.filterLabel) { openSheet(OverlayTool.FILTERS) }
                    MobileTool(Icon.Sparkle, s.effects) { openEffects(2) }
                    MobileTool(Icon.Tune, s.adjust) { openAdjust() }
                    MobileTool(Icon.Opacity, s.opacity) { openOpacity() }
                    MobileTool(Icon.Motion, s.animation) { openAnims(2) }
                    MobileTool(Icon.NoBackground, s.removeBackground) { openKey(2) }
                    MobileTool(Icon.Mask, s.maskTitle) { openMask() }
                    ToolDivider()
                    MobileTool(Icon.Speaker, s.volumeLabel) { onVideo { openLoud(1, overlay) } }
                    MobileTool(Icon.Cleanup, s.audioCleanup) { onVideo { cleanUp(2) } }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { onVideo { fxSheet = 3 } }
                    MobileTool(Icon.Extract, s.extractAudio) { onVideo(::extractOverlay) }
                    ToolDivider()
                    MobileTool(Icon.Gauge, s.speedLabel) { onVideo { openOverlaySpeed(overlay) } }
                    MobileTool(Icon.Reverse, s.reverse) { onVideo(::reverseOverlay) }
                    MobileTool(Icon.Crop, s.crop) { if (Stickers.isSticker(picture.source)) host.message(s.comingSoon) else { if (playing) onPlay(); cutting = 2 } }
                    MobileTool(Icon.Replace, s.replace) { replaceOverlay(overlay) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicateOverlay(timeline, overlay)); onOverlay(timeline.overlays.size) }
                    SoonTools(s.soonClip, ::soon)
                } }
                else if (selected < 0) 20 to { MobileToolbar(null) {
                    // main menu: koi clip / patti chuni na ho
                    val some = timeline.clips.isNotEmpty()
                    MobileTool(Icon.Letter, s.textTool, some) { open(Panel.TEXT) }
                    MobileTool(Icon.Note, s.soundTool) { open(Panel.SOUND) }
                    MobileTool(Icon.Pip, s.overlay, some) { choosePicture(-1) }
                    MobileTool(Icon.Sticker, s.sticker, some) { stickers = -1 }
                    MobileTool(Icon.Captions, s.captions, some) { captions = true }
                    MobileTool(Icon.Mic, s.voiceover, some) { onVoiceover() }
                    ToolDivider()
                    MobileTool(Icon.Backdrop, s.canvasLabel) { if (playing) onPlay(); canvasOpen = current }
                    MobileTool(Icon.Full, s.aspectRatio) { if (playing) onPlay(); ratioOnly = true; exportOpen = true }
                    SoonTools(s.soonPro.substringBefore(','), ::soon)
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
                    MobileTool(Icon.Replace, s.replace) { replaceClip(selected) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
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
                    MobileTool(Icon.Cleanup, s.audioCleanup) { cleanUp(0) }
                    MobileTool(Icon.VoiceFx, s.voiceEffects) { fxSheet = 1 }
                    MobileTool(Icon.Extract, s.extractAudio) { extract() }
                    ToolDivider()
                    MobileTool(Icon.Gauge, s.speedLabel) { openSpeed(selected) }
                    MobileTool(Icon.Reverse, s.reverse) { reverse() }
                    MobileTool(Icon.Rotate, s.rotate) { openRotate() }
                    MobileTool(Icon.Replace, s.replace) { replaceClip(selected) }
                    MobileTool(Icon.Rearrange, s.rearrange) { host.message(s.rearrangeHint) }
                    MobileTool(Icon.Copy, s.duplicate) { edit(TimelineModel.duplicate(timeline, selected)) }
                    ToolDivider()   // reference ke alawa hamare apne
                    MobileTool(Icon.Motion, s.animation) { openAnims(1) }
                    MobileTool(Icon.Crop, s.crop) { openRotate(crop = true) }
                    MobileTool(Icon.Mask, s.maskTitle) { openMask() }
                    MobileTool(Icon.Titles, s.titles) { open(Panel.TEXT) }
                    SoonTools(s.soonClip, ::soon)
                } }
                popup
    }
    val toolPopup: @Composable () -> Unit = {
        val popup = popupNow()
        PopupHost(popup.first, popup.first in setOf(0, 18, 19, 20, 21, 22), popup.second)
    }
    // tool ka bada parda (transition, text, sound...): niche se chadhta, band hone par utarta
    val panelLayer: @Composable () -> Unit = {
        var shownPanel by remember { mutableStateOf(panel) }
        if (panel != null) shownPanel = panel
            androidx.compose.animation.AnimatedVisibility(panel != null && (wide || panel != Panel.TEXT), Modifier.fillMaxSize(), enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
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
                selectAll = { deselectAll(); allPicked = true }, setRatio = { setExport(ExportSettings.parse(timeline.export).copy(ratio = it)) },
                detach = { if (overlayPicked) onVideo(::extractOverlay) else if (timeline.clips.getOrNull(selected)?.source?.substringAfterLast('.')?.lowercase() in PHOTOS) videoOnly() else extract() },
                replace = { if (overlayPicked) replaceOverlay(overlay) else if (clipPicked) replaceClip(selected) },
                replay = { from, to -> replay = Triple(from, to, replay.third + 1) },
            )
            val state = DeskState(
                history, time, selected, overlay, voicePick, zoom, playing, full && !voice, recording, voice, canExport, project,
                canSplit = canSplitNow, canDelete = canDelete, canKey = aim != null, onKey = inside && Keys.at(aimKeys, local) >= 0,
                canCurve = inside && Keys.between(aimKeys, local) >= 0,
                all = everything, canPaste = !DeskClipboard.isEmpty, panel = panel != null, part = part,
            )
            if (exportOpen && !ratioOnly) DeskExport(ExportSettings.parse(timeline.export), timeline.totalSeconds, host.maxExportHeight(), timeline.format, state.project,
                ::setExport, { exportOpen = false }, { exportOpen = false
                    org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)")
                    onExport() }, commands.soon) {
                rememberFrame(host, timeline.clips.firstOrNull()?.let { host.resolve(timeline, it.source) }, timeline.clips.firstOrNull()?.start ?: 0.0)
                    ?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) }
            }
            DesktopEditor(host, state, commands, stage, popup.first, popup.second, panelLayer, session?.let { org.droidhubworld.timeline.ui.desktop.library.DeskVoice(it, prompter, ::leaveVoice) })
            if (captions || stickers != null) Dialog(onDismissRequest = { captions = false; stickers = null }) {
                if (captions) CaptionsSheet(host, timeline, ::edit, { captions = false }, Modifier.width(420.dp).height(640.dp))
                else StickerSheet(host, ::placeSticker, { stickers = null }, { val which = stickers ?: -1; stickers = null; choosePicture(which) }, Modifier.width(420.dp).height(640.dp))
            }
            return@BoxWithConstraints
        }
        // sheet khuli ho to preview chhota (transitions ki sheet ko thodi zyada jagah)
        val cap = if (sheet != null) 0.5f else if (fxSheet != 0 || effects != null || anims != null || loud != null) 0.5f else if (pace != null) 0.42f else if (masking != null) 0.55f else if (canvasOpen != null) 0.45f else if (exportOpen) (if (ratioOnly) 0.55f else 0.3f) else if (curving != null) 0.5f else if (panel == Panel.TRANSITION) 0.48f else if (voice) 0.46f else if (dim != null) (if (adjusting) 0.42f else 0.5f) else 1f
        PhoneLayout(full, voice, recording, cap, stage, quickBar, tracks, toolPopup, panelLayer) {
        val slideIn = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
        val slideOut = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
        if (captions || stickers != null || panel == Panel.TEXT) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { dismiss.dismissTop() } })
        // Titles: Sticker jaisi badi sheet (92% height)
        AnimatedVisibility(panel == Panel.TEXT, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Mo.Bg).pointerInput(Unit) { }) { panelBody(Panel.TEXT) }
        }
        AnimatedVisibility(captions, Modifier.align(Alignment.BottomCenter), enter = slideIn, exit = slideOut) {
            CaptionsSheet(host, timeline, ::edit, { captions = false }, Modifier.fillMaxWidth().fillMaxHeight(0.95f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)))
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
