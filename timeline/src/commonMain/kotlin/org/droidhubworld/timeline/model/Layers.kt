package org.droidhubworld.timeline.model

/** Main track aur overlay ke beech adla-badli, aur overlay ka aage-peeche ka kram. */
object Layers {
    private fun frame(t: Timeline) = if (t.format == "16:9") 1920f to 1080f else 1080f to 1920f
    private fun CropRect.centre() = x + w / 2 to y + h / 2

    /** Main clip `i` overlay ban sakti hai? Main track khali nahi ho sakta. */
    fun canLift(t: Timeline, i: Int) = i in t.clips.indices && t.clips.size > 1

    /** Overlay par ye cheezein nahi lagti: clip ko overlay banane par chhoot jati hain. */
    fun loses(c: Clip) = c.lut.isNotEmpty()

    /**
     * Main clip `i` -> overlay: wahi samay, wahi dikhne ki jagah, naap, ghumav, keyframe, mask, rang, speed aur aawaz. Main track us jagah se jud jata hai.
     * `shape` = tasveer ki chaudai / unchai, `total` = video file kitni lambi (0 = pata nahi). Lautata hai (timeline, naye overlay ka number).
     * Track chhota ho jaye to overlay uske andar rakha jata hai. Clip ke titles ab us samay wali clip par.
     */
    fun toOverlay(t: Timeline, i: Int, shape: Float, total: Double = 0.0): Pair<Timeline, Int>? {
        if (!canLift(t, i)) return null
        val c = t.clips[i]; val at = TimelineModel.starts(t)[i]; val last = t.clips.lastIndex
        val rest = TimelineModel.follow(t, t.copy(clips = t.clips.filterIndexed { k, _ -> k != i }), t.clips.indices.map { if (it > i) it - 1 else minOf(it, last - 1) })
        val room = rest.totalSeconds
        val duration = minOf(c.duration, room); val start = TimelineModel.round1(minOf(at, room - duration).coerceAtLeast(0.0))
        val (w, h) = frame(t)
        fun spot(key: Key) = Framing.spot(c, shape, w, h, key)
        val base = spot(Key(0.0))
        val part = c.crop ?: seen(c, shape, w, h, base)
        val cut = part ?: CropRect(); val (u, v) = cut.centre()
        val (px, py) = base.point(u, v)
        val x = (px / w).toDouble(); val y = (py / h).toDouble()
        // keyframe frame ke beech se bada-chhota karta hai, overlay apne beech se: farak khiskav me jodo
        val keys = Keys.write(Keys.parse(c.keys).map { k -> val (kx, ky) = spot(k).point(u, v); k.copy(x = kx / w - x, y = ky / h - y) })
        val o = Overlay(c.source, start, duration, x, y, (base.w * cut.w / w).toDouble().coerceIn(0.08, 2.0), opacity = c.opacity, filter = c.filter, adjust = c.adjust,
            animIn = c.animIn, animOut = c.animOut, motion = if (c.motion == "none") "" else c.motion, from = c.start, total = total, speed = c.speed, volume = c.volume,
            original = c.original, effects = c.effects, crop = part, chroma = c.chroma, fadeIn = c.fadeIn, fadeOut = c.fadeOut, curve = c.curve, mask = c.mask, keys = keys, preMute = c.preMute,
            place = Place(turn = Place.wrap(base.turn.toDouble()), flipX = base.flipX, flipY = base.flipY).write(), off = c.off, strength = c.strength, preset = c.preset, rest = c.rest,
            sound = c.sound, animSeconds = c.animSeconds, remade = c.remade, under = c.under, grade = c.grade)
        val under = TimelineModel.sceneAt(rest, start)
        val titled = if (c.texts.isEmpty()) rest else TimelineModel.update(rest, under, rest.clips[under].let { it.copy(texts = it.texts + c.texts) })
        val lanes = TimelineModel.overlayLanes(titled.overlays)
        return titled.copy(overlays = titled.overlays.mapIndexed { k, it -> it.copy(lane = lanes[k]) } + o.copy(lane = above(titled.overlays, lanes, o))) to titled.overlays.size
    }

    /**
     * Bina crop wali clip ka wo hissa jo overlay ko chahiye; null = poori tasveer. Seedhi clip me frame jitna hi dikhta hai.
     * Hili hui me poori tasveer, par overlay do frame se chauda nahi hota: tab frame ke charon taraf aadha-aadha frame aur.
     */
    private fun seen(c: Clip, shape: Float, w: Float, h: Float, spot: Framing.Spot): CropRect? {
        fun part(a: Double, b: Double) = a.coerceIn(0.0, 1.0) to b.coerceIn(0.0, 1.0)
        val plain = c.rotate == 0 && c.panX == 0.5 && c.panY == 0.5 && c.place.isEmpty() && c.zoom >= 1
        if (plain) {
            val pw = minOf(1.0, w.toDouble() / h / shape); val ph = minOf(1.0, shape / (w.toDouble() / h))
            return if (pw > .999 && ph > .999) null else CropRect((1 - pw) / 2, (1 - ph) / 2, pw, ph)
        }
        if (spot.w <= 2 * w) return null
        val corners = listOf(-w / 2 to -h / 2, w * 1.5f to -h / 2, -w / 2 to h * 1.5f, w * 1.5f to h * 1.5f).map { spot.inverse(it.first, it.second) }
        val (x0, x1) = part(corners.minOf { it.first }, corners.maxOf { it.first }); val (y0, y1) = part(corners.minOf { it.second }, corners.maxOf { it.second })
        return if (x1 - x0 < .05 || y1 - y0 < .05) null else CropRect(x0, y0, x1 - x0, y1 - y0)
    }

    /**
     * Overlay `i` -> main clip, apne shuru ke sabse paas wale kataav par; dikhne ki jagah, naap, keyframe, mask... wahi. Sticker nahi.
     * Lautata hai (timeline, clip ka number).
     */
    fun toMain(t: Timeline, i: Int, shape: Float): Pair<Timeline, Int>? {
        val o = t.overlays.getOrNull(i)?.takeIf { !Stickers.isSticker(it.source) } ?: return null
        val (w, h) = frame(t)
        val cut = o.crop ?: CropRect(); val (u, v) = cut.centre()
        val p = Place.parse(o.place)
        val plain = Clip(o.source, crop = o.crop)
        val whole = Framing.spot(plain, shape, w, h)   // zoom 1 par poori tasveer
        val zoom = (o.width * w / (whole.w * cut.w)).coerceIn(0.15, 4.0)
        val c = Clip(o.source, if (o.isVideo) o.from else 0.0, o.speed, o.motion.ifEmpty { "none" }, o.duration, volume = o.volume, filter = o.filter, opacity = o.opacity, zoom = zoom, adjust = o.adjust,
            animIn = o.animIn, animOut = o.animOut, original = o.original, effects = o.effects, crop = o.crop, chroma = o.chroma, fadeIn = o.fadeIn, fadeOut = o.fadeOut, curve = o.curve,
            mask = o.mask, preMute = o.preMute, place = Place(o.x - .5, o.y - .5, p.turn, p.flipX, p.flipY).write(), off = o.off, strength = o.strength, preset = o.preset, rest = o.rest, sound = o.sound,
            animSeconds = o.animSeconds, remade = o.remade, grade = o.grade, under = o.under)
        val keys = Keys.write(Keys.parse(o.keys).map { k ->
            val (cx, cy) = Framing.spot(c, shape, w, h, k.copy(x = 0.0, y = 0.0)).point(u, v); k.copy(x = o.x + k.x - cx / w, y = o.y + k.y - cy / h) })
        val cuts = TimelineModel.starts(t) + t.totalSeconds
        val index = cuts.indices.minBy { kotlin.math.abs(cuts[it] - o.start) }
        return TimelineModel.insert(t.copy(overlays = t.overlays.filterIndexed { k, _ -> k != i }), listOf(c.copy(keys = keys)), index) to index
    }

    // ---- kram ----
    private fun clash(a: Overlay, b: Overlay) = a.start < b.start + b.duration - 1e-6 && b.start < a.start + a.duration - 1e-6
    /** Us samay ki sabse upar wali patti ke upar. */
    private fun above(list: List<Overlay>, lanes: List<Int>, o: Overlay) = (list.indices.filter { clash(list[it], o) }.maxOfOrNull { lanes[it] } ?: -1) + 1

    /** `time` par dikhne wali layer, sabse aage wali pehle. */
    fun shown(t: Timeline, time: Double): List<Int> {
        val lanes = TimelineModel.overlayLanes(t.overlays)
        return t.overlays.indices.filter { t.overlays[it].shows(time) && !t.overlays[it].hidden }.sortedByDescending { lanes[it] }
    }

    enum class Way { FRONT, FORWARD, BACKWARD, BACK }

    /** Saari layer (chhupi hui bhi), chahe is pal dikhein ya nahi; sabse aage wali pehle. "Arrange layers" isi kram me dikhata hai. */
    fun all(t: Timeline): List<Int> { val lanes = TimelineModel.overlayLanes(t.overlays); return t.overlays.indices.sortedWith(compareByDescending<Int> { lanes[it] }.thenByDescending { t.overlays[it].start }) }

    enum class Kind { OVERLAY, FX, TEXT }
    /** "Arrange layers" ki ek cheez: kaunsi aur uska number (`overlays`, `fx` ya `words` me). */
    data class Spot(val kind: Kind, val index: Int)

    private fun onTop(t: Timeline, i: Int) = TextRich.onTop(t.words[i].item.look)
    private fun titled(t: Timeline) = t.words.indices.any { onTop(t, it) } || t.clips.any { c -> c.texts.any { TextRich.onTop(it.look) } }

    /**
     * Sab layer, sabse aage wali pehle: sab par lagne wale effect, upar ka text, overlay aur unke beech ke effect, neeche ka text, sirf main video wale effect.
     * Preview aur dono export isi kram me banate hain. Template ka text (kai pankti) ek hi cheez hai.
     */
    fun stack(t: Timeline): List<Spot> {
        val lanes = TimelineModel.overlayLanes(t.overlays)
        val text = t.words.indices.filter { Words.mates(t, it).minOrNull() == it }.reversed().map { Spot(Kind.TEXT, it) }
        fun fx(which: (Fx) -> Boolean) = t.fx.indices.filter { which(t.fx[it]) }.reversed().map { Spot(Kind.FX, it) }
        val middle = all(t).map { Spot(Kind.OVERLAY, it) to lanes[it].toDouble() } + fx { !it.all && it.level > 0 }.map { it to t.fx[it.index].level - .5 }
        return fx { it.all } + text.filter { onTop(t, it.index) } + middle.sortedByDescending { it.second }.map { it.first } + text.filter { !onTop(t, it.index) } + fx { !it.all && it.level == 0 }
    }

    /** `spot` ko `stack` ke kram me aage / peeche; samay kisi ka nahi badalta. Pehle se wahin ho to `t` jaisa ka taisa. */
    fun arrange(t: Timeline, spot: Spot, way: Way): Timeline = when (spot.kind) {
        Kind.OVERLAY -> arrange(t, spot.index, way)
        Kind.FX -> effect(t, spot.index, way)
        Kind.TEXT -> if (spot.index !in t.words.indices) t else {
            val under = way == Way.BACKWARD || way == Way.BACK   // text sab overlay ke upar ya sab ke neeche
            if (onTop(t, spot.index) != under) t else Words.mates(t, spot.index).fold(t) { a, k -> Words.set(a, k) { it.copy(item = it.item.styled { l -> l.copy(under = under) }) } }
        }
    }

    private fun effect(t: Timeline, i: Int, way: Way): Timeline {
        val f = t.fx.getOrNull(i) ?: return t
        val lanes = TimelineModel.overlayLanes(t.overlays).distinct().sorted(); val top = (lanes.lastOrNull() ?: -1) + 1
        val next = when (way) {
            Way.FRONT -> f.copy(all = true, level = 0)
            Way.BACK -> f.copy(all = false, level = 0)
            // sabse upar wali overlay ke bhi upar: aage text ho to pehle uske neeche, warna seedhe sab par
            Way.FORWARD -> if (f.all) f else lanes.firstOrNull { it >= f.level }.let { up -> if (up == null || up + 1 == top && !titled(t)) f.copy(all = true, level = 0) else f.copy(level = up + 1) }
            Way.BACKWARD -> if (f.all) f.copy(all = false, level = if (titled(t)) top else lanes.lastOrNull() ?: 0) else f.copy(level = lanes.lastOrNull { it < f.level } ?: 0)
        }
        return if (next == f) t else FxTrack.set(t, i) { next }
    }

    /** Overlay `i` ko doosri overlay aur effect ke aage / peeche. Effect ke peechhe gayi to wo effect us par bhi lagta hai. */
    fun arrange(t: Timeline, i: Int, way: Way): Timeline {
        if (i !in t.overlays.indices) return t
        val lanes = TimelineModel.overlayLanes(t.overlays); val mine = lanes[i].toDouble()
        fun rank(f: Fx) = f.level - .5   // effect apne `level` wali patti ke theek neeche
        val others = (lanes.filterIndexed { k, _ -> k != i }.map { it.toDouble() } + t.fx.filter { !it.all }.map(::rank)).distinct().sorted()
        val up = others.filter { it > mine }; val down = others.filter { it < mine }
        val slot = when (way) {
            Way.FRONT -> (up.lastOrNull() ?: return t) + .25
            Way.FORWARD -> (up.firstOrNull() ?: return t) + .25
            Way.BACKWARD -> (down.lastOrNull() ?: return t) - .25
            Way.BACK -> (down.firstOrNull() ?: return t) - .25
        }
        val placed = lanes.mapIndexed { k, l -> if (k == i) slot else l.toDouble() }; val used = placed.distinct().sorted()
        return t.copy(overlays = t.overlays.mapIndexed { k, o -> o.copy(lane = used.indexOf(placed[k])) }, fx = t.fx.map { f -> if (f.all) f else f.copy(level = used.count { it < rank(f) }) })
    }
}
