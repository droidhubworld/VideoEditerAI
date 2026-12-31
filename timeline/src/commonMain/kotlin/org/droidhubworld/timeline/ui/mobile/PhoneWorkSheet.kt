package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.editor.*

/** Aawaz / samay wale tool ke dabbe: chalta kaam, aur Replace ki file chunna. */
@Composable
internal fun WorkDialogs(desk: WorkDesk, host: TimelineHost, timeline: Timeline, s: EditorLabels) {
    LaunchedEffect(desk.job?.work) { desk.library = if (desk.job?.work == Work.REPLACE) host.mediaLibrary(timeline) else emptyList() }
    if (desk.browsing) host.Picker(MediaKind.CLIP, timeline, { desk.browsing = false; desk.swapMedia(it, 0.0) }, { desk.browsing = false })
    val open = desk.job
    if (desk.busy >= 0 && open != null) BusyDialog(if (open.work == Work.REVERSE) s.reversingTitle else if (open.work == Work.VOICE) s.voiceFxTitle else s.cleaningTitle,
        if (open.work == Work.REVERSE) s.reversingNote else s.cleaningNote, desk.busy) {
        desk.busyJob?.cancel(); desk.busy = -1
        if (open.work == Work.REVERSE && desk.flipped.isEmpty()) desk.closeWork(false)
    }
}

/** Phone ki aawaz / samay wali sheet; `kind` = `toolNow()` ka number (11 Cleanup … 16 Rearrange). */
@Composable
internal fun PhoneWorkSheet(desk: WorkDesk, kind: Int, host: TimelineHost, timeline: Timeline, remaker: Remaker, soon: () -> Unit) {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    when (kind) {
        11, 12, 13 -> desk.job?.let { open ->
            // awaaz wali file aur uska hissa (lehar aur tasveer ke liye)
            val span = when (open.kind) {
                1 -> timeline.voices.getOrNull(open.index)?.let { it.from to it.duration * it.speed }
                2 -> timeline.overlays.getOrNull(open.index)?.let { it.from to it.duration * it.speed }
                else -> timeline.clips.getOrNull(open.index)?.let { it.start to it.duration * it.speed }
            }
            val source = desk.soundOf(timeline, open.kind, open.index)?.first
            if (span != null && source != null) {
                val path = host.resolve(timeline, source)
                val fx = desk.fxOf(timeline, open.kind, open.index)
                when (kind) {
                    11 -> PhoneCleanupSheet(fx, host, path, span.first, span.second, desk.compared != null, desk.everyOne, onAll = desk::spreadSound,
                        onChange = { strength, hz, clarity -> desk.retune(desk.everyOne) { it.copy(clean = strength, highpass = hz, enhance = clarity) } },
                        onRemove = { desk.retune(desk.everyOne) { it.copy(clean = null, highpass = AudioFx.HIGHPASS, enhance = false, isolate = false) } },
                        onIsolate = { desk.retune(desk.everyOne) { it.copy(isolate = !it.isolate) } },
                        onCompare = desk::compare, onCancel = { desk.closeWork(false) }, onDone = { desk.closeWork(true) })
                    12 -> PhoneVoiceSheet(fx, desk.everyOne, onAll = desk::spreadSound,
                        onPick = { id -> if (fx.voice == id) desk.hear(open.kind, open.index) else desk.retune(desk.everyOne) { it.copy(voice = id) } },
                        onPitch = { p -> desk.retune(desk.everyOne) { it.copy(pitch = p) } }, onCancel = { desk.closeWork(false) }, onDone = { desk.closeWork(true) })
                    else -> PhoneExtractSheet(host, path, span.first, span.second, desk.soundOff,
                        onMuted = { off -> desk.extracted(off = off) }, format = desk.kept,
                                onFormat = { type -> if (type == Remake.AUDIO[0]) desk.extracted(type = type, file = null) else remaker.file(Remake.audio(type), path, span.first, span.second) { desk.extracted(type = type, file = it) } },
                                onSave = if (host.canSaveSound(desk.kept)) ({ remaker.save(desk.kept, path, span.first, span.second) }) else null,
                                onUndo = { desk.closeWork(false) }, onDone = { desk.closeWork(true); host.message(s.extracted) })
                }
            }
        }
        14 -> desk.job?.let { open ->
            val t = open.base.present
            val source = if (open.kind == 2) t.overlays.getOrNull(open.index)?.source else t.clips.getOrNull(open.index)?.source
            val span = if (open.kind == 2) t.overlays.getOrNull(open.index)?.let { it.from to it.duration * it.speed } else t.clips.getOrNull(open.index)?.let { it.start to it.duration * it.speed }
            if (source != null && span != null) PhoneReverseSheet(host, host.resolve(t, source), span.first, span.second, desk.original, desk.soundOff, desk.everyOne,
                onAll = { all -> if (open.kind != 0) soon() else if (all) { desk.everyOne = true; desk.flip(true) } else desk.showFlip(false, desk.original, desk.soundOff) },
                onOriginal = { desk.showFlip(desk.everyOne, it, desk.soundOff) }, onMuted = { desk.showFlip(desk.everyOne, desk.original, it) }, onPreview = { desk.hear(open.kind, open.index) },
                onReset = { desk.showFlip(false, true, false) }, straight = desk.straight, onStraight = { desk.straight = it; desk.flipped.clear(); desk.flip(desk.everyOne) }, onCancel = { desk.closeWork(false) }, onDone = { desk.closeWork(true) })
        }
        15 -> desk.job?.let { open ->
            val t = open.base.present
            val used = t.clips.getOrNull(open.index)?.source
            val known = (projectMedia(t) + desk.library).filter { it.isNotEmpty() && it != used }.distinct()
            val items = (listOfNotNull(desk.media?.takeIf { it !in known }) + known).map { it to host.resolve(t, it) }
            PhoneReplaceSheet(host, items, desk.media, desk.keepEffects, desk.keepAudio,
                onKeepEffects = { desk.swapMedia(effects = it) }, onKeepAudio = { desk.swapMedia(audio = it) },
                onPick = { src -> desk.swapMedia(src, t.clips.filter { it.source == src }.maxOfOrNull { it.start + it.duration * it.speed } ?: 0.0) },
                onBrowse = { scope.launch { val picked = host.choose(timeline, 1); if (picked == null) desk.browsing = true else picked.firstOrNull()?.let { desk.swapMedia(it.source, it.duration) } } },
                onCancel = { desk.closeWork(false) }, onDone = { desk.closeWork(true) })
        }
        16 -> desk.job?.let { open ->
            val now = desk.arranged ?: open.base.present
            PhoneRearrangeSheet(host, now.clips, desk.order, now.clips.map { host.resolve(now, it.source) }, onMove = desk::shift, onSort = desk::sortClips,
                onReset = desk::resetOrder,
                onCancel = { desk.closeWork(false) }, onDone = desk::finishOrder)
        }
    }
}
