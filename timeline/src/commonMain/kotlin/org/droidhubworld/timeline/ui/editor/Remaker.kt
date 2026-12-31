package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.BusyDialog

/** Chuni clip / overlay se nayi file banakar usi me lagana (`Remake`). Ek waqt me ek kaam; chalte waqt rokne wala dialog. */
internal class Remaker(private val host: TimelineHost, private val scope: CoroutineScope, private val labels: () -> EditorLabels) {
    private val s get() = labels()
    /** -1 = nahi chal raha. */
    private var percent by mutableStateOf(-1)
    private var how by mutableStateOf("")
    private var job: Job? = null

    /** `path` ke tukde par kaam; ban jaye to `done`. */
    fun file(how: String, path: String?, start: Double, seconds: Double, done: (String) -> Unit) {
        if (!host.canRemake(how)) return host.message(s.comingSoon)
        if (path == null || percent >= 0) return
        percent = 0; this.how = how
        job = scope.launch {
            try { host.remake(path, start, seconds, how) { percent = it }?.let(done) ?: host.message(if (how.startsWith(Remake.REVERSE)) s.reverseFailed else s.prop(Prop.RM_FAILED)) }
            finally { percent = -1 }
        }
    }

    /** Sirf aawaz phone ke Music me; timeline nahi badalti. */
    fun save(type: String, path: String?, start: Double, seconds: Double) {
        if (path == null || percent >= 0) return
        percent = 0; how = Remake.audio(type)
        job = scope.launch { try { host.saveSound(path, start, seconds, type) { percent = it }.let { ok -> host.message(s.prop(Prop.SOUND_SAVE).split(',')[if (ok) 1 else 2]) } } finally { percent = -1 } }
    }

    /** Clip `i` (ya overlay) par; is beech wahi cheez badal gayi ho to kuchh nahi chhedta. Laga hua ho to hata deta hai; `swap` = hatao nahi, asli se `how` wala dobara banao. */
    fun toggle(kind: String, how: String, over: Boolean, i: Int, now: () -> Timeline, edit: (Timeline) -> Unit, swap: Boolean = false) {
        val t = now()
        // smooth = beech ke naye frame; wo tabhi chahiye jab cheez dheemi ho
        fun early(remade: String, speed: Double) = (kind == Remake.SMOOTH && speed >= 1.0 && !Remake.has(remade, kind)).also { if (it) host.message(s.prop(Prop.RM_SLOW_FIRST)) }
        if (over) {
            val o = t.overlays.getOrNull(i) ?: return
            if (early(o.remade, o.speed)) return
            fun put(next: (Overlay) -> Overlay) = now().let { n -> if (n.overlays.getOrNull(i)?.source == o.source) edit(n.copy(overlays = n.overlays.mapIndexed { k, x -> if (k == i) next(x) else x })) }
            if (swap && Remake.has(o.remade, kind)) Remake.off(o, kind).let { was -> file(how, host.resolve(t, was.source), was.from, was.duration * was.speed) { made -> put { Remake.on(Remake.off(it, kind), how, made) } } }
            else if (Remake.has(o.remade, kind)) put { Remake.off(it, kind) }
            else file(how, host.resolve(t, o.source), o.from, o.duration * o.speed) { made -> put { Remake.on(it, how, made) } }
        } else {
            val c = t.clips.getOrNull(i) ?: return
            if (early(c.remade, c.speed)) return
            fun put(next: (Clip) -> Clip) = now().let { n -> n.clips.getOrNull(i)?.takeIf { it.source == c.source }?.let { edit(TimelineModel.update(n, i, next(it))) } }
            if (swap && Remake.has(c.remade, kind)) Remake.off(c, kind).let { was -> file(how, host.resolve(t, was.source), was.start, was.duration * was.speed) { made -> put { Remake.on(Remake.off(it, kind), how, made) } } }
            else if (Remake.has(c.remade, kind)) put { Remake.off(it, kind) }
            else file(how, host.resolve(t, c.source), c.start, c.duration * c.speed) { made -> put { Remake.on(it, how, made) } }
        }
    }

    @Composable
    fun Dialog() {
        if (percent < 0) return
        val back = how.startsWith(Remake.REVERSE)
        val title = when (how.substringBefore(':')) { Remake.REVERSE -> s.reversingTitle; Remake.STEADY -> s.prop(Prop.RM_STEADY); Remake.SMOOTH -> s.prop(Prop.RM_SMOOTH); else -> s.extractAudio.replace('\n', ' ') }
        BusyDialog(title, if (back) s.reversingNote else s.prop(Prop.RM_NOTE), percent) { job?.cancel() }
    }
}
