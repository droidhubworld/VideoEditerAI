package org.droidhubworld.timeline.model

/** Kai video / photo ek saath khaanon me: pehli main track par, baaki overlay. Khaane frame ke hisse me (0..1). */
object Collage {
    const val MOST = 9
    /** Grid ka aakar (chaudai : unchai), project ke frame ke andar beech me; "" = poora frame. */
    val SHAPES = listOf("", "9:16", "3:4", "1:1", "4:3", "16:9")
    /** Beech ki jagah ki had, frame ke chhote kinare ka hissa. */
    const val GAP = .03

    /** Ek cheez: clip (kahan se, kitni) aur uski chaudai / unchai. */
    class Piece(val clip: Clip, val shape: Float)

    // har ank = us qataar me kitne khaane; `true` = khadi qataarein
    private val PLANS: Map<Int, List<Pair<Boolean, List<Int>>>> = mapOf(
        2 to listOf(false to listOf(1, 1), true to listOf(1, 1)),
        3 to listOf(false to listOf(1, 2), false to listOf(2, 1), false to listOf(1, 1, 1), true to listOf(1, 1, 1), true to listOf(1, 2), true to listOf(2, 1)),
        4 to listOf(false to listOf(2, 2), false to listOf(1, 1, 1, 1), true to listOf(1, 1, 1, 1), false to listOf(1, 3), false to listOf(3, 1), false to listOf(1, 2, 1), true to listOf(1, 3)),
        5 to listOf(false to listOf(2, 3), false to listOf(3, 2), false to listOf(1, 2, 2), false to listOf(2, 1, 2), true to listOf(2, 3)),
        6 to listOf(false to listOf(2, 2, 2), false to listOf(3, 3), false to listOf(1, 2, 3), false to listOf(3, 2, 1)),
        7 to listOf(false to listOf(2, 3, 2), false to listOf(3, 1, 3), false to listOf(1, 3, 3)),
        8 to listOf(false to listOf(2, 2, 2, 2), false to listOf(3, 2, 3), false to listOf(2, 3, 3)),
        9 to listOf(false to listOf(3, 3, 3)),
    )
    fun plans(n: Int) = PLANS[n]?.size ?: 0

    /** Taiyar grid (phone ka Collage). "unchai:chaudai,chaudai/..." qataarein upar se neeche; `v` = khade khambe baayen se daayen. */
    private val SPECS = listOf("1:1/1:1", "v1:1/1:1", "2:1/1:1", "1:1/2:1",
        "2:1/1:1,1", "1:1,1/2:1", "v1:1/1:1,1", "v1:1,1/1:1", "1:1/1:1/1:1", "v1:1/1:1/1:1", "1:1/2:1/1:1",
        "1:1,1/1:1,1", "2:1/1:1,1,1", "1:1,1,1/2:1", "v2:1/1:1,1,1", "1:1/1:1,1/1:1", "1:2,1/1:1,2", "1:1/1:1/1:1/1:1",
        "1:1,1/1:1,1,1", "2:1/1:1,1/1:1,1", "1:1,1/1:1/1:1,1", "v1:1,1/1:1,1,1", "1:1/1:1,1/1:1,1",
        "1:1,1/1:1,1/1:1,1", "1:1,1,1/1:1,1,1", "1:2,1/1:1,1/1:1,2",
        "1:1,1/1:1,1,1/1:1,1", "2:1/1:1,1,1/1:1,1,1", "1:1,1/1:1,1/1:1,1/1:1,1", "1:1,1,1/1:1,1,1/1:1,1,1")
    val GRIDS: List<List<CropRect>> = SPECS.map { spec ->
        val tall = spec.startsWith('v'); val rows = spec.removePrefix("v").split('/').map { it.substringBefore(':').toDouble() to it.substringAfter(':').split(',').map(String::toDouble) }
        val high = rows.sumOf { it.first }; var y = 0.0
        rows.flatMap { (h, cols) -> val wide = cols.sum(); var x = 0.0; val top = y / high; y += h
            cols.map { w -> val left = x / wide; x += w; if (tall) CropRect(top, left, h / high, w / wide) else CropRect(left, top, w / wide, h / high) } }
    }

    /** Khaanon ki asli jagah, poore frame ke hisse me (aakar aur beech ki jagah milakar): preview ke block aur `put` dono yahi maante hain. */
    fun boxes(format: String, cells: List<CropRect>, shape: String, gap: Double): List<CropRect> {
        val (w, h) = if (format == "16:9") 1920.0 to 1080.0 else 1080.0 to 1920.0
        val wide = shape.takeIf { it.isNotEmpty() }?.split(':')?.let { it[0].toDouble() / it[1].toDouble() } ?: (w / h)
        val gw = minOf(w, h * wide); val gh = gw / wide; val space = gap.coerceIn(0.0, GAP) * minOf(w, h)
        // bahar ke kinare par poori jagah, do khaanon ke beech aadhi-aadhi
        return cells.map { r -> CropRect(((w - gw) / 2 + r.x * (gw - space) + space) / w, ((h - gh) / 2 + r.y * (gh - space) + space) / h, (r.w * (gw - space) - space) / w, (r.h * (gh - space) - space) / h) }
    }

    /** `n` cheezon ke khaane, grid ke hisse me (0..1), baayen se daayen, upar se neeche. */
    fun cells(n: Int, plan: Int): List<CropRect> {
        val (tall, rows) = PLANS[n]?.let { it[plan.coerceIn(it.indices)] } ?: return emptyList()
        return rows.flatMapIndexed { r, count -> List(count) { k ->
            val a = k.toDouble() / count; val b = r.toDouble() / rows.size; val w = 1.0 / count; val h = 1.0 / rows.size
            if (tall) CropRect(b, a, h, w) else CropRect(a, b, w, h)
        } }
    }

    /**
     * `t` me `at` second ke sabse paas wale kataav par collage. Sab utne hi lambe jitni sabse chhoti cheez; aawaz sirf pehli ki.
     * Lautata hai (timeline, main clip ka number).
     */
    fun put(t: Timeline, pieces: List<Piece>, plan: Int, shape: String, gap: Double, at: Double) = put(t, pieces, cells(pieces.size, plan), shape, gap, at)

    /** `pieces` me null = khali block (wahan kaala). Pehla bhara block main track par. */
    fun put(t: Timeline, pieces: List<Piece?>, cells: List<CropRect>, shape: String, gap: Double, at: Double): Pair<Timeline, Int>? {
        val filled = cells.indices.filter { pieces.getOrNull(it) != null }
        if (filled.isEmpty()) return null
        val (w, h) = if (t.format == "16:9") 1920.0 to 1080.0 else 1080.0 to 1920.0
        val boxes = boxes(t.format, cells, shape, gap)
        val seconds = TimelineModel.round1(filled.minOf { pieces[it]!!.clip.duration }).coerceAtLeast(TimelineModel.MIN)
        fun layer(k: Int, start: Double): Overlay {
            val c = pieces[k]!!.clip; val r = boxes[k]
            val need = r.w * w / (r.h * h); val own = pieces[k]!!.shape.toDouble()
            val cut = if (own > need) CropRect((1 - need / own) / 2, 0.0, need / own, 1.0) else CropRect(0.0, (1 - own / need) / 2, 1.0, own / need)
            return Overlay(c.source, start, seconds, r.x + r.w / 2, r.y + r.h / 2, r.w, from = c.start, crop = cut, volume = if (k == filled[0]) 1.0 else 0.0)
        }
        val (base, index) = Layers.toMain(t.copy(overlays = t.overlays + layer(filled[0], at)), t.overlays.size, pieces[filled[0]]!!.shape) ?: return null
        val start = TimelineModel.starts(base)[index]
        val floor = (TimelineModel.overlayLanes(base.overlays).maxOrNull() ?: -1) + 1
        val lanes = TimelineModel.overlayLanes(base.overlays)
        return base.copy(overlays = base.overlays.mapIndexed { i, o -> o.copy(lane = lanes[i]) } + filled.drop(1).mapIndexed { n, k -> layer(k, start).copy(lane = floor + n) }) to index
    }

    /**
     * Chooser ka jawab blocks me: jo ab bhi chuna hai apni jagah rahe, hata hua block khali, naye pehle `tapped` me phir baaki khali me.
     * `media` me `size` ke aage wale bhi hote hain (bade grid se chhote me aane par bache hue): wo waise hi rahte hain.
     */
    fun <T> settle(media: List<T?>, size: Int, tapped: Int, answer: List<T>, same: (T, T) -> Boolean): List<T?> {
        val out = media.mapIndexed { i, m -> if (i < size && m != null && answer.none { same(it, m) }) null else m }.toMutableList()
        while (out.size < size) out += null
        val news = answer.filter { a -> media.take(size).none { it != null && same(it, a) } }.toMutableList()
        for (k in listOf(tapped) + (0 until size)) if (k in 0 until size && out[k] == null && news.isNotEmpty()) out[k] = news.removeAt(0)
        return out
    }
}
