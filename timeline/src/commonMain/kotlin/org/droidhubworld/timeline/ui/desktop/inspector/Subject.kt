package org.droidhubworld.timeline.ui.desktop.inspector

import org.droidhubworld.timeline.model.*

private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/**
 * Chuni hui cheez (mukhya clip ya overlay) ek hi nazar se. Badlav wale function `(Timeline) -> Timeline` dete hain, taaki
 * poora khinchna ek hi Undo bane (`Edits`). Keyframe lage hon to jagah / naap / ghumav / opacity playhead wale keyframe me badalti hai.
 * `shape` = asli tasveer ki chaudai / unchai (abhi pata na ho to null).
 */
internal class Subject(val timeline: Timeline, clip: Int, over: Int, time: Double, val shape: Float?) {
    val over = timeline.overlays.getOrNull(over)
    val clip = if (this.over != null) null else timeline.clips.getOrNull(clip)
    val index = if (this.over != null) over else clip
    val id = (if (this.over != null) "o" else "c") + index
    val some get() = over != null || clip != null

    val source = this.over?.source ?: this.clip?.source.orEmpty()
    /** Ulti ki hui file ke naam me `_rev_<samay>` hota hai; do baar ulti = seedhi. */
    val reversed = Regex("_rev_\\d+").findAll(source).count() % 2 == 1
    val start = this.over?.start ?: this.clip?.let { TimelineModel.starts(timeline)[clip] } ?: 0.0
    val duration = this.over?.duration ?: this.clip?.duration ?: 0.0
    val local = (time - start).coerceIn(0.0, duration)
    val inside = time >= start - 1e-6 && time <= start + duration + 1e-6
    val photo = this.over?.isVideo == false || source.substringAfterLast('.').lowercase() in PHOTOS || source.isEmpty()

    val off = this.over?.off ?: this.clip?.off ?: false
    val keys = this.over?.keys ?: this.clip?.keys.orEmpty()
    val list = Keys.parse(keys)
    val moving = keys.isNotEmpty()
    val onKey = inside && Keys.at(keys, local) >= 0
    val adjust = this.over?.adjust ?: this.clip?.adjust.orEmpty()
    val filter = this.over?.filter ?: this.clip?.filter.orEmpty()
    /** Is pal ka mask (keyframe hon to beech ka roop). */
    val mask = MaskKeys.now(this.over?.mask ?: this.clip?.mask.orEmpty(), local)
    val animIn = this.over?.animIn ?: this.clip?.animIn.orEmpty()
    val animOut = this.over?.animOut ?: this.clip?.animOut.orEmpty()
    val animSeconds = this.over?.animSeconds ?: this.clip?.animSeconds ?: ClipAnim.SECONDS
    val speed = this.over?.speed ?: this.clip?.speed ?: 1.0
    val remade = this.over?.remade ?: this.clip?.remade.orEmpty()
    val curve = this.over?.curve ?: this.clip?.curve.orEmpty()
    val volume = this.over?.volume ?: this.clip?.volume ?: 1.0
    val tune = this.over?.sound ?: this.clip?.sound.orEmpty()
    val fadeIn = this.over?.fadeIn ?: this.clip?.fadeIn ?: 0.0
    val fadeOut = this.over?.fadeOut ?: this.clip?.fadeOut ?: 0.0
    val grade = Grade.parse(this.clip?.grade.orEmpty())
    val place = Place.parse(this.over?.place ?: this.clip?.place.orEmpty())
    /** Video ka asli hissa kitne second (1x par). */
    val span = duration * speed

    // frame ki jagah: 0,0 = beech
    private val frame = if (timeline.format == "16:9") 1920f to 1080f else 1080f to 1920f
    private val pan = this.clip?.let { c -> shape?.let { Framing.pan(c, it, frame.first, frame.second) } } ?: (0.0 to 0.0)
    private val key = Keys.value(list, local)
    private val restX = this.over?.let { it.x - .5 } ?: (place.x + pan.first)
    private val restY = this.over?.let { it.y - .5 } ?: (place.y + pan.second)
    private val restScale = this.over?.width ?: this.clip?.zoom ?: 1.0
    private val restTurn = place.turn + (this.clip?.rotate ?: 0)
    private val restAlpha = this.over?.opacity ?: this.clip?.opacity ?: 1.0

    val scale = restScale * key.scale
    val x = restX + key.x
    val y = restY + key.y
    val turn = if (moving) restTurn + key.turn else Place.wrap(restTurn)
    val opacity = (restAlpha * key.alpha).coerceIn(0.0, 1.0)
    val scales = if (this.over != null) 0.08..2.0 else 0.3..4.0
    /** Keyframe wali cheez tabhi badle jab playhead uske andar ho, warna kinare par anchaha keyframe ban jaye. */
    val ready get() = inside || !moving

    fun put(clip: (Clip) -> Clip = { it }, over: (Overlay) -> Overlay = { it }): (Timeline) -> Timeline = { t ->
        if (this.over != null) t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == index) over(o) else o })
        else t.clips.getOrNull(index)?.let { TimelineModel.update(t, index, clip(it)) } ?: t
    }
    fun keys(change: (String) -> String) = put({ it.copy(keys = change(it.keys)) }, { it.copy(keys = change(it.keys)) })
    private fun key(change: (Key) -> Key) = keys { Keys.set(it, local, change) }
    private fun place(change: (Place) -> Place) = put({ it.copy(place = change(Place.parse(it.place)).write()) }, { it.copy(place = change(Place.parse(it.place)).write()) })

    /** Anchor beech me na ho to naap / ghumav ke saath jagah bhi khiske, taaki chuna bindu wahi rahe. */
    private fun kept(change: (Timeline) -> Timeline, toScale: Double, toTurn: Double): (Timeline) -> Timeline {
        if (Anchor.x == 0 && Anchor.y == 0 || shape == null) return change
        val (mw, mh) = if (over != null) frame.first to frame.first / shape else Framing.media(frame.first, frame.second, shape)
        val (dx, dy) = anchorShift(Anchor.x * mw / 2.0, Anchor.y * mh / 2.0, scale, turn, toScale, toTurn)
        val go = move(x + dx / frame.first, y + dy / frame.second)
        return { t -> go(change(t)) }
    }

    fun scale(v: Double): (Timeline) -> Timeline {
        val to = v.coerceIn(scales.start, scales.endInclusive)
        // 0.35..3: export ka canvas itna hi bada hota hai
        val at = if (moving) (v / restScale).coerceIn(0.35, 3.0) else 0.0
        return kept(if (moving) key { it.copy(scale = at) } else put({ it.copy(zoom = to) }, { it.copy(width = to) }), if (moving) at * restScale else to, turn)
    }

    /** null = wahi rahe. */
    fun move(toX: Double?, toY: Double?): (Timeline) -> Timeline {
        if (moving) return key { it.copy(x = toX?.let { v -> (v - restX).coerceIn(-0.9, 0.9) } ?: it.x, y = toY?.let { v -> (v - restY).coerceIn(-0.9, 0.9) } ?: it.y) }
        if (over != null) return put(over = { o -> o.copy(x = toX?.let { (it + .5).coerceIn(-0.5, 1.5) } ?: o.x, y = toY?.let { (it + .5).coerceIn(-0.5, 1.5) } ?: o.y) })
        return place { p -> p.copy(x = toX?.let { (it - pan.first).coerceIn(-1.5, 1.5) } ?: p.x, y = toY?.let { (it - pan.second).coerceIn(-1.5, 1.5) } ?: p.y) }
    }

    /** Keyframe par ghumav 180 se aage bhi (poore chakkar). */
    fun turn(v: Double): (Timeline) -> Timeline =
        kept(if (moving) key { it.copy(turn = v - restTurn) } else { val rotate = clip?.rotate ?: 0; place { it.copy(turn = Place.wrap(v - rotate)) } }, scale, v)

    fun opacity(v: Double): (Timeline) -> Timeline =
        if (moving) key { it.copy(alpha = (v / maxOf(0.01, restAlpha)).coerceIn(0.0, 1.0)) } else put({ it.copy(opacity = v.coerceIn(0.0, 1.0)) }, { it.copy(opacity = v.coerceIn(0.0, 1.0)) })

    fun blend(id: String) = put(over = { it.copy(blend = id) })
    fun flip(across: Boolean) = place { if (across) it.copy(flipX = !it.flipX) else it.copy(flipY = !it.flipY) }
    fun toggleKey() = keys { Keys.toggle(it, local) }

    fun adjust(change: (Map<String, Double>) -> Map<String, Double>) = put({ it.copy(adjust = change(it.adjust)) }, { it.copy(adjust = change(it.adjust)) })
    fun adjust(id: String, v: Double) = adjust { if (v == 0.0) it - id else it + (id to v) }
    fun filter(id: String) = put({ it.copy(filter = id) }, { it.copy(filter = id) })
    fun grade(change: (Grade) -> Grade) = put({ it.copy(grade = change(Grade.parse(it.grade)).write()) })
    fun mask(text: String) = put({ it.copy(mask = MaskKeys.put(it.mask, local, text)) }, { it.copy(mask = MaskKeys.put(it.mask, local, text)) })
    fun mask(change: (Mask) -> Mask): (Timeline) -> Timeline {
        fun new(old: String) = MaskKeys.at(old, local)?.let(change)?.let { MaskKeys.put(old, local, it.write()) } ?: old
        return put({ c -> c.copy(mask = new(c.mask)) }, { o -> o.copy(mask = new(o.mask)) })
    }
    fun anims(animIn: String, animOut: String) = put({ it.copy(animIn = animIn, animOut = animOut) }, { it.copy(animIn = animIn, animOut = animOut) })
    fun animSeconds(v: Double) = put({ it.copy(animSeconds = v) }, { it.copy(animSeconds = v) })
    fun sound(volume: Double = this.volume, fadeIn: Double = this.fadeIn, fadeOut: Double = this.fadeOut) =
        put({ it.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) }, { it.copy(volume = volume, fadeIn = fadeIn, fadeOut = fadeOut) })
    fun off(v: Boolean) = put({ it.copy(off = v) }, { it.copy(off = v) })

    /** Lambai badalti hai, isliye overlay patti me jagah bhi dekhta hai (`setOverlay`). */
    fun pace(change: (Clip) -> Clip, over: (Overlay) -> Overlay): (Timeline) -> Timeline = { t ->
        if (this.over != null) t.overlays.getOrNull(index)?.let { TimelineModel.setOverlay(t, index, over(it)) } ?: t
        else t.clips.getOrNull(index)?.let { TimelineModel.update(t, index, change(it)) } ?: t
    }
    fun speed(v: Double) = pace({ TimelineModel.withSpeed(it, v) }, { TimelineModel.withSpeed(it, v) })
    fun tape(on: Boolean) = put({ it.tape(on) }, { it.tape(on) })
    fun curve(v: String) = pace({ TimelineModel.withCurve(it, v) }, { TimelineModel.withCurve(it, v) })

    /** Is clip ka rang (filter, Adjust, Curves, Wheels) usi tarah ki baaki sab par. */
    fun colorToAll(): (Timeline) -> Timeline = { t ->
        if (over != null) t.overlays.getOrNull(index)?.let { mine -> t.copy(overlays = t.overlays.map { it.copy(filter = mine.filter, adjust = mine.adjust) }) } ?: t
        else t.clips.getOrNull(index)?.let { mine -> t.copy(clips = t.clips.map { it.copy(filter = mine.filter, adjust = mine.adjust, grade = mine.grade) }) } ?: t
    }

    /** Is video ki raftaar baaki sab video par. */
    fun speedToAll(): (Timeline) -> Timeline = { t ->
        var out = t
        if (over != null) for (k in t.overlays.indices) { if (out.overlays[k].isVideo) out = TimelineModel.setOverlay(out, k, if (curve.isEmpty()) TimelineModel.withSpeed(out.overlays[k], speed) else TimelineModel.withCurve(out.overlays[k], curve)) }
        else out = t.copy(clips = t.clips.map { c -> if (c.source.isEmpty() || c.source.substringAfterLast('.').lowercase() in PHOTOS) c else if (curve.isEmpty()) TimelineModel.withSpeed(c, speed) else TimelineModel.withCurve(c, curve) })
        out
    }

    /** Graph / keyframe ki soochi: `Track` ka asli maan (jaisa row me dikhta hai) aur use badalna. */
    fun read(track: Track, k: Key): Double = when (track) {
        Track.SCALE -> restScale * k.scale * 100
        Track.X -> (restX + k.x) * frame.first
        Track.Y -> (restY + k.y) * frame.second
        Track.TURN -> restTurn + k.turn
        Track.ALPHA -> (restAlpha * k.alpha * 100).coerceIn(0.0, 100.0)
    }
    fun write(track: Track, k: Key, v: Double): Key = when (track) {
        Track.SCALE -> k.copy(scale = (v / 100 / restScale).coerceIn(0.35, 3.0))
        Track.X -> k.copy(x = (v / frame.first - restX).coerceIn(-0.9, 0.9))
        Track.Y -> k.copy(y = (v / frame.second - restY).coerceIn(-0.9, 0.9))
        Track.TURN -> k.copy(turn = v - restTurn)
        Track.ALPHA -> k.copy(alpha = (v / 100 / maxOf(0.01, restAlpha)).coerceIn(0.0, 1.0))
    }
    /** Playhead jis do keyframe ke beech hai unme se pehla (aage-peechhe ho to sabse paas wala joda); do se kam = -1. */
    val segment get() = if (list.size < 2) -1 else Keys.between(keys, local).takeIf { it >= 0 } ?: if (local < list.first().t) 0 else list.lastIndex - 1

    /** Frame ke pixel me (Inspector me yahi dikhta hai). */
    val pixels get() = frame

    fun resetPlace() = put({ it.copy(zoom = 1.0, panX = 0.5, panY = 0.5, rotate = 0, place = "", opacity = 1.0, keys = "") },
        { it.copy(x = 0.5, y = 0.5, width = 0.5, zoom = 1.0, panX = 0.5, panY = 0.5, place = "", opacity = 1.0, keys = "") })
    fun resetColor() = put({ it.copy(filter = "", adjust = emptyMap(), grade = "") }, { it.copy(filter = "", adjust = emptyMap()) })
    fun resetMotion() = put({ it.copy(keys = "", animIn = "", animOut = "") }, { it.copy(keys = "", animIn = "", animOut = "") })
}

/** Keyframe me badalne wali cheezein. */
internal enum class Track(val unit: String) { SCALE("%"), X("px"), Y("px"), TURN("°"), ALPHA("%") }

/** Khinchne wale badlav: `begin` par shuru ki halat yaad, har `slide` usi par, isliye poora khinchna ek hi Undo. */
internal class Edits(private val latest: () -> History, private val push: (History) -> Unit) {
    private var base: History? = null
    private var typed: Timeline? = null; private var before: Timeline? = null
    fun begin() { base = latest() }
    fun slide(change: (Timeline) -> Timeline) { val from = base ?: latest(); push(from.push(change(from.present))) }
    /** Akshar-akshar likhna: jab tak beech me kuchh aur na badle, sab ek hi Undo. */
    fun type(change: (Timeline) -> Timeline) {
        val now = latest().present
        if (base == null || now !== typed && now !== before) begin()
        val from = base ?: return; val next = from.push(change(from.present))
        before = now; typed = next.present; push(next)
    }
    /** Ek hi baar me poora badlav. */
    fun once(change: (Timeline) -> Timeline) { base = null; val from = latest(); push(from.push(change(from.present))) }
}
