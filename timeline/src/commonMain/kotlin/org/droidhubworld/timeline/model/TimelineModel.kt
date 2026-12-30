package org.droidhubworld.timeline.model

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * timeline.json -> timeline. Koi alag format nahi: har scene pichhle ke khatam hote hi shuru hota hai, isliye
 * shuru ka samay = pehle walon ki duration ka jod. Har kaam ek naya [Timeline] lautata hai (purana nahi badalta).
 */
object TimelineModel {
    const val MIN = 0.5
    /** Overlay aur text isse chhote nahi (photo ki patti jod tak poori katti hai). */
    const val OVER_MIN = 0.1
    /** Poore din ki clip: asal me koi seema nahi (pehle 60 second thi), bas galat number se bachav. */
    const val MAX = 86_400.0

    /** Dasve hisse tak (timeline.json me 2.9999999 na jaye). */
    fun round1(v: Double) = (v * 10).roundToInt() / 10.0

    fun starts(r: Timeline): List<Double> {
        var t = 0.0
        return r.clips.map { val s = t; t += it.duration; s }
    }

    /** `t` second par kaun sa scene; aakhir ke baad aakhri. Clip na hon to -1. */
    fun sceneAt(r: Timeline, t: Double): Int {
        var end = 0.0
        r.clips.forEachIndexed { i, s -> end += s.duration; if (t < end - 1e-6) return i }
        return r.clips.lastIndex
    }

    /** Clip ke andar `local` second par video ka kaun sa second dikhta hai. */
    fun sourceTime(s: Clip, local: Double) =
        if (s.curve.isEmpty()) s.start + local * s.speed else s.start + s.duration * s.speed * SpeedCurve.source(s.curve, local / s.duration)

    /** `sourceTime` ka ulta: video ke `source` second par clip ke andar kitna samay. */
    fun localTime(s: Clip, source: Double) =
        if (s.curve.isEmpty()) (source - s.start) / s.speed else s.duration * SpeedCurve.time(s.curve, (source - s.start) / (s.duration * s.speed))

    /** Video overlay ke liye wahi do kaam. */
    fun withSpeed(o: Overlay, speed: Double) = withSpeed(Clip(speed = o.speed, duration = o.duration), speed).let { o.copy(speed = it.speed, duration = it.duration, curve = "", keys = Keys.stretch(o.keys, it.duration / o.duration), mask = MaskKeys.stretch(o.mask, it.duration / o.duration), sound = SoundTune.stretch(o.sound, it.duration / o.duration)) }
    fun withCurve(o: Overlay, curve: String) = withCurve(Clip(speed = o.speed, duration = o.duration), curve).let { o.copy(speed = it.speed, duration = it.duration, curve = it.curve, keys = Keys.stretch(o.keys, it.duration / o.duration), mask = MaskKeys.stretch(o.mask, it.duration / o.duration), sound = SoundTune.stretch(o.sound, it.duration / o.duration)) }

    /** Ek hi speed (curve hat jata hai): video ka hissa wahi, lambai badalti hai. */
    fun withSpeed(s: Clip, speed: Double): Clip {
        val v = speed.coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST)
        val length = maxOf(MIN, floor(s.duration * s.speed / v * 1000 + 1e-6) / 1000)
        return s.copy(speed = v, curve = "", duration = length, keys = Keys.stretch(s.keys, length / s.duration), mask = MaskKeys.stretch(s.mask, length / s.duration), sound = SoundTune.stretch(s.sound, length / s.duration))
    }

    /** Curve lagao ("" = hatao, 1x): video ka hissa wahi. */
    fun withCurve(s: Clip, curve: String): Clip {
        if (!SpeedCurve.exists(curve)) return withSpeed(s, 1.0)
        val average = SpeedCurve.average(curve)
        val length = maxOf(MIN, floor(s.duration * s.speed / average * 1000 + 1e-6) / 1000)
        return s.copy(curve = curve, speed = average, duration = length, keys = Keys.stretch(s.keys, length / s.duration), mask = MaskKeys.stretch(s.mask, length / s.duration), sound = SoundTune.stretch(s.sound, length / s.duration))
    }

    fun update(r: Timeline, i: Int, s: Clip) = if (i !in r.clips.indices) r else r.copy(clips = r.clips.toMutableList().also { it[i] = s })

    /** `whole` second ki file wali clip zyada se zyada kitni lambi (speed / curve ke baad); `whole` 0 = photo ya pata nahi: koi had nahi. */
    fun longest(s: Clip, whole: Double) = if (whole <= 0) MAX else maxOf(MIN, floor((whole - s.start) / s.speed * 1000 + 1e-6) / 1000)

    /** Daayan kinara: lambai badlo. `whole` = file kitni lambi: video apne ant se aage nahi khinchti. */
    fun setDuration(r: Timeline, i: Int, d: Double, whole: Double = 0.0): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        return follow(r, update(r, i, s.copy(duration = minOf(round1(d.coerceIn(MIN, MAX)), longest(s, whole)))), r.clips.indices.toList())
    }

    /**
     * `linked` ho to main track badalne par overlay / awaaz saath chalti hain: jis clip ke upar shuru hui thi, usi ke saath khiskti hain
     * (`map[purani clip]` = uska naya index, null = hata di gayi => us par shuru hui cheezen bhi hat jati hain).
     * `cut` = (clip, seconds): us clip ka shuruaati hissa kata, to uske andar wali cheezen utna aage aati hain.
     */
    fun follow(before: Timeline, after: Timeline, map: List<Int?>, cut: Pair<Int, Double>? = null): Timeline {
        if (!before.linked || before.clips.isEmpty()) return after
        val old = starts(before); val new = starts(after)
        fun at(t: Double) = old.indexOfLast { it <= t + 1e-6 }.coerceAtLeast(0)
        fun moved(t: Double): Double? {
            val k = at(t)
            val to = map.getOrNull(k) ?: return null
            var local = t - old[k]
            if (cut != null && cut.first == k) local = maxOf(0.0, local - cut.second)
            return round1(new.getOrElse(to) { new.lastOrNull() ?: 0.0 } + local)
        }
        return after.copy(
            overlays = after.overlays.mapNotNull { o -> moved(o.start)?.let { o.copy(start = it) } },
            voices = after.voices.mapNotNull { v -> moved(v.start)?.let { v.copy(start = it) } },
            words = after.words.mapNotNull { w -> moved(w.start)?.let { w.copy(start = it) } },
            fx = after.fx.mapNotNull { f -> moved(f.start)?.let { f.copy(start = it) } },
        )
    }

    /** Baayan kinara: `delta` second (timeline par) aage = video der se shuru, scene utna chhota. Video ke 0 se peeche nahi. */
    fun trimStart(r: Timeline, i: Int, delta: Double): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        val d = delta.coerceIn(maxOf(-s.start / s.speed, s.duration - MAX), s.duration - MIN)
        return follow(r, update(r, i, s.copy(start = round1(maxOf(0.0, s.start + d * s.speed)), duration = round1(s.duration - d),
            keys = Keys.shift(s.keys, d), mask = MaskKeys.shift(s.mask, d), sound = SoundTune.shift(s.sound, d))), r.clips.indices.toList(), cut = i to maxOf(0.0, d))
    }

    // ---- overlay ----
    /** `at` par nayi tasveer (3s, ya jitna video bacha ho; ant par ho to thoda pehle se). */
    /** `length` = video overlay ki file kitni lambi (tasveer ke liye 0). */
    fun addOverlay(r: Timeline, source: String, at: Double, width: Double = 0.5, length: Double = 0.0): Timeline {
        val total = r.totalSeconds
        val here = at.coerceIn(0.0, maxOf(0.0, total - 1.0))
        val start = round1(here).let { if (it > here + 1e-6) round1(it - 0.1) else it }   // playhead se aage nahi: warna jodte hi dikhti nahi
        val duration = round1(minOf(if (length > 0) length else 3.0, total - start).coerceAtLeast(MIN))
        val o = Overlay(source, start, duration, width = width, total = length)
        // nayi cheez us samay ki sabse upar wali patti ke bhi upar: preview aur export me kisi ke peechhe na chhupe
        val lanes = overlayLanes(r.overlays)
        val top = r.overlays.indices.filter { clash(r.overlays[it], o) }.maxOfOrNull { lanes[it] } ?: -1
        return putOverlay(r, o.copy(lane = top + 1))
    }
    /** Overlay frame ke bahar ja sakti hai (slide-in / slide-out); theek seema tasveer ke naap se `Framing.reach` deta hai, ye bas galat maan rokta hai. */
    private const val FAR = 4.0
    /** Copy ki hui overlay `o.start` par: video ke ant se aage nahi. */
    fun pasteOverlay(r: Timeline, o: Overlay) = putOverlay(r, o.copy(start = round1(o.start), duration = round1(minOf(o.duration, r.totalSeconds - o.start).coerceAtLeast(OVER_MIN))))

    /** Pehli khali patti me, `o.lane` se upar; chhupi ya tala lagi patti me nahi. */
    private fun putOverlay(r: Timeline, o: Overlay): Timeline {
        val lanes = overlayLanes(r.overlays)
        val others = r.overlays.mapIndexed { k, it -> it.copy(lane = lanes[k]) }
        var lane = freeLane(others, o, o.lane)
        while (others.any { it.lane == lane && (it.hidden || it.locked) }) lane = freeLane(others, o, lane + 1)
        return r.copy(overlays = others + o.copy(lane = lane))
    }
    fun setOverlay(r: Timeline, i: Int, o: Overlay) = placeOverlay(r, i, o)

    /**
     * `i` wali overlay ko `o` jaisa rakho.
     * Doosri patti me le gaye aur wahan takraaye: takraane wali aapki purani patti me aa jaati hai (adla-badli);
     * na takraye to dono usi patti me. Usi patti me takraaye to aap upar ki khaali patti me.
     * `compact` = khaali pattiyan hata do (ungli chhodne par).
     */
    fun placeOverlay(r: Timeline, i: Int, o: Overlay, compact: Boolean = true, room: Double = 0.0): Timeline {
        if (i !in r.overlays.indices) return r
        // main track se aage nahi: lambai chhoti, ya (khiskaane par) shuru peeche
        val total = r.totalSeconds + room   // `room` = main track ke ant se itna aage ja sakti hai (phone, `Ending`)
        val begin = if (total > 0) o.start.coerceIn(0.0, maxOf(0.0, total - OVER_MIN)) else o.start.coerceAtLeast(0.0)
        val length = if (total > 0) minOf(o.duration, maxOf(OVER_MIN, total - begin)) else o.duration
        // clip ka jod dasve hisse par na ho (speed wali clip) to bhi kinara theek usi par rahe
        val joints = starts(r) + r.totalSeconds; fun fit(v: Double) = joints.firstOrNull { kotlin.math.abs(it - v) < 1e-3 }
        val from1 = fit(begin) ?: round1(begin); val till = fit(begin + length)
        val next = o.copy(start = from1, duration = maxOf(OVER_MIN, if (till != null && till - from1 >= OVER_MIN - 1e-6) kotlin.math.round((till - from1) * 1000) / 1000 else round1(length)),
            x = o.x.coerceIn(-FAR, 1 + FAR), y = o.y.coerceIn(-FAR, 1 + FAR), width = o.width.coerceIn(0.08, 2.0))
        val lanes = overlayLanes(r.overlays)
        val list = r.overlays.mapIndexed { k, it -> it.copy(lane = lanes[k]) }.toMutableList()
        val from = lanes[i]
        val want = next.lane.coerceAtLeast(0)
        val others = list.indices.filter { it != i }
        val lane = if (want != from) want else freeLane(others.map { list[it] }, next, want)
        // jis patti me gayi, us ki aankh wala haal le
        list[i] = next.copy(lane = lane, hidden = others.firstOrNull { list[it].lane == lane }?.let { list[it].hidden } ?: next.hidden)
        val pushed = others.filter { list[it].lane == lane && clash(list[it], next) }
        val settled = (list.indices - pushed.toSet()).map { list[it] }.toMutableList()
        for (k in pushed) {
            list[k] = list[k].copy(lane = freeLane(settled, list[k], from), hidden = r.overlays[i].hidden)
            settled += list[k]
        }
        if (!compact) return r.copy(overlays = list)
        val used = list.map { it.lane }.distinct()   // khaali pattiyan hatin to beech wale effect bhi utne neeche
        return r.copy(overlays = compactLanes(list), fx = r.fx.map { f -> if (f.level > 0) f.copy(level = used.count { it < f.level }) else f })
    }

    private fun clash(a: Overlay, b: Overlay) = a.start < b.start + b.duration - 1e-6 && b.start < a.start + a.duration - 1e-6
    private fun freeLane(others: List<Overlay>, o: Overlay, from: Int): Int {
        var lane = from
        while (others.any { it.lane == lane && clash(it, o) }) lane++
        return lane
    }
    private fun compactLanes(list: List<Overlay>): List<Overlay> {
        val used = list.map { it.lane }.distinct().sorted()
        return list.map { it.copy(lane = used.indexOf(it.lane)) }
    }
    fun setLaneHidden(r: Timeline, lane: Int, hidden: Boolean): Timeline {
        val lanes = overlayLanes(r.overlays)
        return r.copy(overlays = r.overlays.mapIndexed { k, o -> o.copy(lane = lanes[k], hidden = if (lanes[k] == lane) hidden else o.hidden) })
    }
    /** Poori patti ko upar-neeche le jao; beech ki pattiyan ek-ek khisak jaati hain. */
    fun moveLane(r: Timeline, from: Int, to: Int): Timeline {
        val lanes = overlayLanes(r.overlays)
        val order = (0..(lanes.maxOrNull() ?: return r)).toMutableList()
        if (from !in order.indices || to !in order.indices) return r
        order.add(to, order.removeAt(from))
        return r.copy(overlays = r.overlays.mapIndexed { k, o -> o.copy(lane = order.indexOf(lanes[k])) })
    }
    fun deleteOverlay(r: Timeline, i: Int) = r.copy(overlays = r.overlays.filterIndexed { k, _ -> k != i })
    /** Nakal theek usi jagah (Paste jaisi), bas upar ki khaali patti me. */
    fun duplicateOverlay(r: Timeline, i: Int): Timeline {
        val o = r.overlays.getOrNull(i) ?: return r
        val lanes = overlayLanes(r.overlays)
        val others = r.overlays.mapIndexed { k, it -> it.copy(lane = lanes[k]) }
        return r.copy(overlays = others + o.copy(lane = freeLane(others, o, lanes[i])))
    }
    fun canSplitOverlay(r: Timeline, i: Int, t: Double) =
        r.overlays.getOrNull(i)?.let { t - it.start >= OVER_MIN - 1e-6 && it.start + it.duration - t >= OVER_MIN - 1e-6 } == true
    fun splitOverlay(r: Timeline, i: Int, t: Double): Timeline {
        if (!canSplitOverlay(r, i, t)) return r
        val o = r.overlays[i]
        val first = round1(t - o.start)
        var left = o.copy(duration = first, fadeOut = 0.0)
        left = left.copy(keys = Keys.slice(o.keys, 0.0, first), mask = MaskKeys.slice(o.mask, 0.0, first), sound = SoundTune.slice(o.sound, 0.0, first))
        var right = o.copy(keys = Keys.slice(o.keys, first, o.duration), mask = MaskKeys.slice(o.mask, first, o.duration), sound = SoundTune.slice(o.sound, first, o.duration), fadeIn = 0.0, start = round1(o.start + first), duration = round1(o.duration - first), from = if (o.isVideo) o.sourceAt(o.start + first) else o.from)
        if (o.curve.isNotEmpty()) {   // curve bhi do hisson me
            val span = o.duration * o.speed
            val u = SpeedCurve.source(o.curve, first / o.duration)
            fun part(x: Overlay, a: Double, b: Double): Overlay {
                val curve = SpeedCurve.slice(o.curve, a, b)
                val average = SpeedCurve.average(curve)
                return x.copy(curve = curve, speed = average, duration = maxOf(MIN, span * (b - a) / average))
            }
            left = part(left, 0.0, u)
            right = part(right.copy(from = o.from + span * u), u, 1.0)
        }
        return r.copy(overlays = r.overlays.toMutableList().also {
            it[i] = left
            it.add(i + 1, right)
        })
    }

    /** Har overlay ki patti: apni maangi hui; takraye (purani reel.json) to upar ki khaali patti. */
    fun overlayLanes(list: List<Overlay>): List<Int> {
        val placed = mutableListOf<Overlay>()
        return list.map { o -> freeLane(placed, o, o.lane.coerceAtLeast(0)).also { placed += o.copy(lane = it) } }
    }

    fun move(r: Timeline, from: Int, to: Int): Timeline {
        if (from !in r.clips.indices || to !in r.clips.indices || from == to) return r
        val order = r.clips.indices.toMutableList().also { it.add(to, it.removeAt(from)) }   // naye kram me purana index
        return follow(r, r.copy(clips = order.map { r.clips[it] }), r.clips.indices.map { order.indexOf(it) })
    }

    /** Clip ko `shift` second khiskaya: uska naya beech jahan pade, wahi uski nayi jagah. */
    fun dropIndex(r: Timeline, i: Int, shift: Double): Int {
        val s = r.clips.getOrNull(i) ?: return i
        val centre = starts(r)[i] + s.duration / 2 + shift
        var t = 0.0; var index = 0
        r.clips.forEachIndexed { k, o -> if (k != i) { if (centre > t + o.duration / 2) index++; t += o.duration } }
        return index
    }

    fun canSplit(r: Timeline, t: Double): Boolean {
        val i = sceneAt(r, t); if (i < 0) return false
        val local = t - starts(r)[i]
        return local >= MIN - 1e-6 && r.clips[i].duration - local >= MIN - 1e-6
    }

    /** Playhead par kaato: text pehle tukde me rehta hai, doosra wahi video aage se chalata hai. */
    fun split(r: Timeline, t: Double): Timeline {
        if (!canSplit(r, t)) return r
        val i = sceneAt(r, t)
        val (a, b) = halves(r.clips[i], round1(t - starts(r)[i]), ::round1)
        return r.copy(clips = r.clips.toMutableList().also { it[i] = a; it.add(i + 1, b) })
    }

    private fun halves(s: Clip, local: Double, tidy: (Double) -> Double): Pair<Clip, Clip> {
        val a = s.copy(duration = local, fadeOut = 0.0, keys = Keys.slice(s.keys, 0.0, local), mask = MaskKeys.slice(s.mask, 0.0, local), sound = SoundTune.slice(s.sound, 0.0, local))
        val b = s.copy(start = tidy(sourceTime(s, local)), duration = tidy(s.duration - local), texts = emptyList(), transition = "", fadeIn = 0.0,
            keys = Keys.slice(s.keys, local, s.duration), mask = MaskKeys.slice(s.mask, local, s.duration), sound = SoundTune.slice(s.sound, local, s.duration))
        if (s.curve.isEmpty()) return a to b
        // curve bhi do hisson me
        val span = s.duration * s.speed
        val u = SpeedCurve.source(s.curve, local / s.duration)
        fun part(c: Clip, from: Double, to: Double): Clip {
            val curve = SpeedCurve.slice(s.curve, from, to)
            val average = SpeedCurve.average(curve)
            return c.copy(curve = curve, speed = average, duration = maxOf(MIN, span * (to - from) / average))
        }
        return part(a, 0.0, u) to part(b.copy(start = s.start + span * u), u, 1.0)
    }

    /**
     * Timeline ka chhota tukda (`MIN` se chhota bhi) theek usi jagah se hatao, 0.1 par gol kiye bina. Baaki sab utna peechhe;
     * dono taraf `MIN` na bache, ya tukda do clips par ho, to null.
     */
    fun snip(r: Timeline, from: Double, to: Double): Timeline? {
        val i = sceneAt(r, (from + to) / 2); val s = r.clips.getOrNull(i) ?: return null
        val began = starts(r)[i]; val gone = to - from
        val first = from - began; val rest = began + s.duration - to
        if (gone <= 0 || first < -.02 || rest < -.02) return null
        fun cent(v: Double) = (v * 100).roundToInt() / 100.0
        val parts = when {
            first < .05 -> if (rest < MIN) return null else listOf(halves(s, s.duration - rest, ::cent).second.copy(texts = s.texts, transition = s.transition))
            rest < .05 -> if (first < MIN) return null else listOf(halves(s, first, ::cent).first)
            first < MIN || rest < MIN -> return null
            else -> listOf(halves(s, first, ::cent).first, halves(s, s.duration - rest, ::cent).second)
        }
        fun moved(t: Double) = if (t >= to - 1e-6) t - gone else minOf(t, from)
        // tukde ke beech bolti awaaz bhi utni kate; gaana chalta rahe
        val voices = r.voices.flatMap { v ->
            val end = v.start + v.duration
            when {
                Ducking.isMusic(r, v) -> listOf(v)
                end <= from + 1e-6 -> listOf(v)
                v.start >= to - 1e-6 -> listOf(v.copy(start = moved(v.start)))
                else -> listOfNotNull(
                    (from - v.start).takeIf { it >= .1 }?.let { v.copy(duration = it, total = v.length, fadeOut = 0.0, sound = SoundTune.slice(v.sound, 0.0, it)) },
                    (end - to).takeIf { it >= .1 }?.let { d -> v.copy(start = from, from = v.from + (to - v.start), duration = d, total = v.length, fadeIn = 0.0, sound = SoundTune.slice(v.sound, to - v.start, v.duration)) },
                )
            }
        }
        return r.copy(clips = r.clips.take(i) + parts + r.clips.drop(i + 1), voices = voices,
            overlays = if (r.linked) r.overlays.map { it.copy(start = moved(it.start)) } else r.overlays,
            words = if (r.linked) r.words.map { it.copy(start = moved(it.start)) } else r.words,
            captions = r.captions.mapNotNull { c -> val a = moved(c.start); val b = moved(c.end); if (b - a < .15) null else c.copy(start = a, end = b) },
            markers = r.markers.filterNot { it > from && it < to }.map(::moved))
    }

    /** Aakhir me nayi clips. */
    fun append(r: Timeline, added: List<Clip>) = if (added.isEmpty()) r else r.copy(clips = r.clips + added)

    /** `index` par nayi clips; jude overlay / awaaz saath khiskte hain. */
    fun insert(r: Timeline, added: List<Clip>, index: Int) = added.foldIndexed(r) { k, now, c -> move(append(now, listOf(c)), now.clips.size, index + k) }

    fun delete(r: Timeline, i: Int) = if (i !in r.clips.indices) r
        else follow(r, r.copy(clips = r.clips.filterIndexed { k, _ -> k != i }), r.clips.indices.map { if (it == i) null else if (it > i) it - 1 else it })

    fun duplicate(r: Timeline, i: Int): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        return follow(r, r.copy(clips = r.clips.toMutableList().also { it.add(i + 1, s) }), r.clips.indices.map { if (it > i) it + 1 else it })
    }
}

/** Undo / redo. `push` sirf asli badlav par. */
data class History(val present: Timeline, val past: List<Timeline> = emptyList(), val future: List<Timeline> = emptyList(), val saved: Timeline = present) {
    val dirty get() = present != saved
    /**
     * Editor se aayi halat, par file me abhi jo hai wahi yaad rahe (`live` = screen wali halat). Popup ka ✕ aur ✓ khulte waqt wali
     * purani halat se bante hain: beech me autosave ho chuka ho to unka `saved` jhootha hota hai, aur radd kiya badlav file me reh jata tha.
     */
    fun after(live: History?) = if (live == null || live.saved === saved) this else copy(saved = live.saved)
    fun push(r: Timeline) = if (r == present) this else copy(present = r, past = (past + present).takeLast(100), future = emptyList())
    fun undo() = if (past.isEmpty()) this else copy(present = past.last(), past = past.dropLast(1), future = listOf(present) + future)
    fun redo() = if (future.isEmpty()) this else copy(present = future.first(), past = past + present, future = future.drop(1))
}
