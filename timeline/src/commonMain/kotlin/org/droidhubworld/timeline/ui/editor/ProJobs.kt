package org.droidhubworld.timeline.ui.editor

import org.droidhubworld.timeline.ui.desktop.MediaType
import org.droidhubworld.timeline.ui.desktop.mediaType
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import kotlinx.coroutines.*
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.frameShape
import org.droidhubworld.timeline.ui.mobile.BusyDialog
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Pro tools ke lambe kaam: nishaan ka peechha, clips ko ek karna, camere milana. Ek waqt me ek; chalte waqt rokne wala dialog. */
internal class ProJobs(private val host: TimelineHost, private val scope: CoroutineScope, private val labels: () -> EditorLabels, private val now: () -> Timeline, private val edit: (Timeline) -> Unit) {
    private val s get() = labels()
    val copies = PlaybackCopies(host, scope)
    private var percent by mutableStateOf(-1)
    private var title by mutableStateOf(Prop.PRO_TRACKING)
    private var note by mutableStateOf("")
    private var job: Job? = null

    private fun work(name: Prop, failed: Prop, body: suspend () -> Unit) {
        if (percent >= 0) return
        percent = 0; title = name; note = s.prop(Prop.RM_NOTE)
        job = scope.launch {
            try { body() } catch (e: CancellationException) { throw e } catch (e: Exception) { host.message(s.prop(failed)) } finally { percent = -1 }
        }
    }

    /** Overlay `i` jis cheez ke upar rakhi hai, `time` se uske saath chale. */
    fun track(i: Int, time: Double, resize: Boolean = true) {
        val o = now().overlays.getOrNull(i) ?: return host.message(s.prop(Prop.TRACK_PICK))
        pursue(o.start, o.duration, o.x, o.y, o.keys, time) { new, found -> if (new.overlays.getOrNull(i)?.source != o.source) null else new.copy(overlays = new.overlays.mapIndexed { k, x -> if (k == i) Track.keys(x, found, resize) else x }) }
    }
    /** Text `i` (poora samooh) apne neeche ki cheez ke saath chale. */
    fun trackWord(i: Int, time: Double) {
        val t = now(); val w = t.words.getOrNull(i) ?: return; val (x, y) = Words.pivot(t, i)
        pursue(w.start, w.duration, x, y, w.keys, time) { new, found -> if (new.words.getOrNull(i)?.item?.text != w.item.text) null else Words.keyed(new, i) { Track.keys(it, found, true) } }
    }
    private class Held(val start: Double, val duration: Double, val x: Double, val y: Double, val keys: String)
    /** (`x`, `y`) ke neeche ki cheez ko `time` se us clip ke ant tak dhoondho; `put` = mile raaste se nayi timeline (null = is beech cheez badal gayi). */
    private fun pursue(start: Double, duration: Double, x: Double, y: Double, was: String, time: Double, put: (Timeline, List<Track.Spot>) -> Timeline?) {
        val t = now(); val o = Held(start, duration, x, y, was)
        val at = maxOf(time, o.start).takeIf { it < o.start + o.duration - .2 } ?: o.start
        val n = TimelineModel.sceneAt(t, at); val c = t.clips.getOrNull(n) ?: return
        val began = TimelineModel.starts(t)[n]; val end = minOf(o.start + o.duration, began + c.duration)
        val path = host.resolve(t, c.source) ?: return
        work(Prop.PRO_TRACKING, Prop.TRACK_LOST) {
            val shape = frameShape(host, path, c.start) ?: error("frame")
            val (w, h) = if (t.format == "16:9") 1600f to 900f else 900f to 1600f
            val keys = Keys.parse(c.keys)
            fun spot(at: Double) = Framing.spot(Follow.panned(c, at - began, shape, w, h), shape, w, h, Keys.value(keys, at - began))
            val pose = Keys.value(Keys.parse(o.keys), at - o.start)
            val (u, v) = spot(at).inverse(((o.x + pose.x) * w).toFloat(), ((o.y + pose.y) * h).toFloat())
            if (u !in 0.0..1.0 || v !in 0.0..1.0) error("bahar")
            val follower = Track.Follower(picture(path, TimelineModel.sourceTime(c, at - began)), u, v)
            if (!follower.clear) return@work host.message(s.prop(Prop.TRACK_PLAIN))
            val found = mutableListOf<Track.Spot>()
            fun add(at: Double) { val (x, y) = spot(at).point(follower.x, follower.y); found += Track.Spot(at - o.start, x.toDouble() / w, y.toDouble() / h, follower.scale) }
            add(at)
            var next = at + STEP; var lost = false
            while (next < end - .02) {
                if (!follower.next(picture(path, TimelineModel.sourceTime(c, next - began)))) { lost = true; break }
                add(next); percent = ((next - at) / (end - at) * 100).toInt().coerceIn(0, 99); next += STEP
            }
            if (found.size < 3) error("kho gaya")
            edit(put(now(), found) ?: return@work)
            host.message(s.prop(if (lost) Prop.TRACK_PART else Prop.TRACK_DONE))
        }
    }

    private suspend fun picture(path: String, at: Double) = withContext(Dispatchers.Default) {
        val map = host.exactFrame(path, at).decodeToImageBitmap().toPixelMap()
        val step = maxOf(1, maxOf(map.width, map.height) / 360); val w = map.width / step; val h = map.height / step
        Track.Gray(FloatArray(w * h) { i -> map[i % w * step, i / w * step].let { c -> .299f * c.red + .587f * c.green + .114f * c.blue } }, w, h)
    }

    /** Insaan ka mask `clips` ke liye banao, phir `then`. Yahan na ban sake (computer par tool nahi) to export me banega. */
    private suspend fun masks(clips: List<Clip>, share: Int = 100): Boolean? {
        if (host.cutoutDownload()) note = s.cuttingNote
        val t = now(); var made: Boolean? = true
        clips.forEachIndexed { i, c ->
            val path = host.resolve(t, c.source) ?: return@forEachIndexed
            val photo = Cutout.isPhoto(path)
            when (host.cutout(path, if (photo) 0.0 else c.start, if (photo) 0.0 else c.duration * c.speed) { p -> percent = ((i * 100 + p) / clips.size * share / 100).coerceIn(0, 99) }) {
                false -> return false
                null -> made = null
                else -> Unit
            }
        }
        return made
    }

    /** Body effect: pehle in clips me insaan dhoondho, phir lagao. */
    fun body(id: String, clips: List<Clip>, then: () -> Unit) {
        if (Effects.body(id) == 0) return then()
        if (clips.isEmpty()) return host.message(s.prop(Prop.BODY_CLIPS))
        work(Prop.BODY_BUSY, Prop.CUT_FAILED_ANY) {
            val made = masks(clips)
            if (made == false) host.message(s.prop(Prop.CUT_FAILED_ANY)) else { then(); if (made == null) host.message(s.cutOnExport) }
        }
    }

    /** Overlay ko clip jaisa (sirf mask banane ke liye); sticker / drawing me insaan nahi. */
    fun asClips(list: List<Overlay>) = list.filter { !Stickers.isSticker(it.source) && !Drawing.isDrawing(it.source) }.map { Clip(it.source, start = it.from, speed = it.speed, duration = it.duration) }

    /** `Looks` ka saja project: pehle usme kati hui cheezon ke mask, phir `then`. Na ban sake to saadi clips hi rehti hain. */
    fun look(built: Timeline, then: () -> Unit) {
        val cuts = built.overlays.filter { Cutout.on(it.chroma) }.distinctBy { if (Cutout.isPhoto(it.source)) it.source else "${it.source} ${it.from} ${it.duration}" }
        if (cuts.isEmpty()) return then()
        work(Prop.BODY_BUSY, Prop.CUT_FAILED_ANY) {
            val made = masks(cuts.map { Clip(it.source, start = it.from, speed = it.speed, duration = it.duration) })
            if (made == false) host.message(s.cutFailed) else { then(); if (made == null) host.message(s.cutOnExport) }
        }
    }

    /** Template se khula project: nayi photo / video me insaan dhoondho, taaki background hata hua hi dikhe. */
    fun people() {
        val list = Molds.people(now()); if (list.isEmpty()) return
        work(Prop.BODY_BUSY, Prop.CUT_FAILED_ANY) { val done = masks(list); org.droidhubworld.timeline.ui.MatteStore.made++; if (done == false) host.message(s.cutFailed) else if (done == null) host.message(s.cutOnExport) }
    }

    /** Clip `i` ka frame chehre ke saath chale; pehle se chal raha ho to band. */
    fun follow(i: Int) {
        val t = now(); val c = t.clips.getOrNull(i) ?: return host.message(s.prop(Prop.COMP_PICK))
        fun put(text: String) = now().let { n -> n.clips.getOrNull(i)?.takeIf { it.source == c.source }?.let { edit(TimelineModel.update(n, i, it.copy(follow = text))) } }
        if (Follow.of(c).isNotEmpty()) { put(""); return }
        if (!Follow.fits(c)) return host.message(s.prop(Prop.FOLLOW_PLAIN))
        val path = host.resolve(t, c.source) ?: return
        work(Prop.BODY_BUSY, Prop.CUT_FAILED_ANY) {
            val shape = frameShape(host, path, c.start) ?: error("frame")
            val frame = if (t.format == "16:9") 16f / 9 else 9f / 16
            val (sx, sy) = Framing.media(frame, 1f, shape).let { (w, h) -> Framing.spare(frame, 1f, w, h, 0, c.zoom.toFloat()) }
            if (sx < .02f * frame && sy < .02f) return@work host.message(s.prop(Prop.FOLLOW_ROOM))
            if (masks(listOf(c), 85) != true) return@work host.message(s.prop(Prop.CUT_FAILED_ANY))
            val span = if (Cutout.isPhoto(path)) 0.0 else c.duration * c.speed
            val steps = (span * Cutout.FPS).toInt()
            val found = mutableListOf<Follow.Point>()
            for (k in 0..steps) {
                val at = c.start + k.toDouble() / Cutout.FPS
                host.matte(path, at)?.let { bytes ->
                    withContext(Dispatchers.Default) {
                        val map = bytes.decodeToImageBitmap().toPixelMap()
                        Follow.head(IntArray(map.width * map.height) { (map[it % map.width, it / map.width].alpha * 255).toInt() }, map.width, map.height)
                    }
                }?.let { (x, y) -> found += Follow.Point(at, x, y) }
                percent = 85 + k * 14 / maxOf(1, steps)
            }
            if (found.isEmpty() || found.size < steps / 4) return@work host.message(s.prop(Prop.FOLLOW_NONE))
            put(Follow.write(c.source, Follow.smooth(found)))
        }
    }

    /** Captions me mile bharti ke shabd kaato; kinare aawaz ki khamoshi se milte hain. Ek hi Undo. */
    fun fillers(hits: List<Fillers.Hit>) {
        if (hits.isEmpty()) return host.message(s.prop(Prop.FILL_NONE))
        val t = now()
        work(Prop.PRO_FILLERS, Prop.PRO_CANT_CUT) {
            val exact = hits.mapIndexed { i, h -> settled(t, h).also { percent = (i + 1) * 99 / hits.size } }
            if (now() != t) return@work   // is beech kuchh badla: galat jagah mat kaato
            val (next, done) = Fillers.cut(t, exact)
            if (done == 0) host.message(s.prop(Prop.PRO_CANT_CUT)) else { edit(next); host.message("$done ${s.prop(Prop.FILL_DONE)}") }
        }
    }

    private suspend fun settled(t: Timeline, h: Fillers.Hit): Fillers.Hit {
        val from = maxOf(0.0, h.from - NEAR); val length = h.to - from + NEAR
        val voice = t.voices.firstOrNull { !it.muted && !Ducking.isMusic(t, it) && it.start <= h.from && it.start + it.duration >= h.to }
        val i = TimelineModel.sceneAt(t, (h.from + h.to) / 2); val clip = t.clips.getOrNull(i)
        val speed = if (voice != null) 1.0 else clip?.takeIf { it.curve.isEmpty() }?.speed ?: return h
        val path = host.resolve(t, voice?.source ?: clip!!.source) ?: return h
        val began = if (voice != null) voice.from + from - voice.start else TimelineModel.sourceTime(clip!!, from - TimelineModel.starts(t)[i])
        if (began < 0) return h
        val sound = host.pcm(path, began, length * speed) ?: return h
        return Fillers.settle(h, Fillers.loudness(sound, 80), .01 / speed, from)   // 8000 Hz ke 80 namoone = 10 ms
    }

    /** Clips ek karo; compound ho to wapas kholo. */
    fun fold(range: IntRange) {
        val t = now(); if (range.isEmpty() || range.last > t.clips.lastIndex || range.first < 0) return host.message(s.prop(Prop.COMP_PICK))
        val one = t.clips[range.first]
        if (range.first == range.last && Compound.isOne(one.source)) return work(Prop.COMP_OPEN, Prop.COMP_FAILED) {
            val inner = host.unfold(one.source) ?: error("reel"); val new = now()
            new.clips.indexOf(one).takeIf { it >= 0 }?.let { edit(Compound.unfold(new, it, inner)) }
        }
        if (!host.canFold) return host.message(s.comingSoon)
        work(Prop.COMP_MAKE, Prop.COMP_FAILED) {
            val made = host.fold(Compound.inner(t, range)) { percent = it.coerceIn(0, 99) } ?: error("video")
            val new = now()   // is beech clips badli hon to nayi clip galat jagah na lage
            if (range.all { new.clips.getOrNull(it) == t.clips[it] }) edit(Compound.fold(new, range, made)) else host.message(s.prop(Prop.COMP_FAILED))
        }
    }

    /** Cover ki tasveer export wale engine se (overlay, text, effect sab waise hi). `t` = `Covers.dress` ke baad ki timeline. */
    fun cover(t: Timeline, at: Double, onMade: (String) -> Unit) {
        if (!host.canFold) return host.message(s.comingSoon)
        work(Prop.COVER_MAKE, Prop.COVER_FAILED) {
            val (part, local) = Covers.part(t, at)
            val made = host.fold(part, "cover") { percent = it.coerceIn(0, 99) } ?: error("video")
            onMade(host.still(made, local) ?: error("frame"))
        }
    }

    /** Mukhya patti ki pehli 2 se 4 video = camere; aawaz se milao. */
    fun cameras() {
        val t = now(); val all = t.clips.filter { mediaType(it.source) == MediaType.VIDEO }.distinctBy { it.source }.take(Multicam.MOST)
        if (all.size < 2 || t.clips.first() != all.first()) return host.message(s.prop(Prop.CAM_PICK))
        work(Prop.PRO_MULTICAM, Prop.CAM_FAILED) {
            val paths = all.map { host.resolve(t, it.source) ?: error("file") }
            val sounds = paths.mapIndexed { i, p -> (host.pcm(p, 0.0, 600.0) ?: ByteArray(0)).also { percent = (i + 1) * 60 / paths.size } }
            val offsets = withContext(Dispatchers.Default) { all.mapIndexed { i, c -> c.source to if (i == 0) 0.0 else Multicam.offset(sounds[0], sounds[i]) } }
            if (offsets.any { it.second == null }) return@work host.message(s.prop(Prop.CAM_FAILED))
            val main = t.clips.first()
            val sound = if (main.volume <= 0) "" else host.remake(paths[0], main.start, main.duration * main.speed, Remake.audio("aac")) { percent = 60 + it * 4 / 10 } ?: error("aawaz")
            if (now() == t) { edit(Multicam.build(t, offsets.associate { it.first to it.second!! }, sound)); host.message(s.prop(Prop.CAM_READY)) }
        }
    }

    @Composable
    fun Dialog() { if (percent >= 0) BusyDialog(s.prop(title), note, percent) { job?.cancel() } }

    private companion object { const val STEP = .1; const val NEAR = .3 }
}
