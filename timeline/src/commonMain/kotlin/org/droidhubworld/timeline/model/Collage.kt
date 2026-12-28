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
    fun put(t: Timeline, pieces: List<Piece>, plan: Int, shape: String, gap: Double, at: Double): Pair<Timeline, Int>? {
        val cells = cells(pieces.size, plan)
        if (cells.isEmpty()) return null
        val (w, h) = if (t.format == "16:9") 1920.0 to 1080.0 else 1080.0 to 1920.0
        val wide = shape.takeIf { it.isNotEmpty() }?.split(':')?.let { it[0].toDouble() / it[1].toDouble() } ?: (w / h)
        val gw = minOf(w, h * wide); val gh = gw / wide
        val space = gap.coerceIn(0.0, GAP) * minOf(w, h)
        val seconds = TimelineModel.round1(pieces.minOf { it.clip.duration }).coerceAtLeast(TimelineModel.MIN)
        fun layer(k: Int, start: Double): Overlay {
            val c = pieces[k].clip; val r = cells[k]
            // bahar ke kinare par poori jagah, do khaanon ke beech aadhi-aadhi
            val x0 = r.x * (gw - space) + space; val y0 = r.y * (gh - space) + space
            val cw = r.w * (gw - space) - space; val ch = r.h * (gh - space) - space
            val need = cw / ch; val own = pieces[k].shape.toDouble()
            val cut = if (own > need) CropRect((1 - need / own) / 2, 0.0, need / own, 1.0) else CropRect(0.0, (1 - own / need) / 2, 1.0, own / need)
            return Overlay(c.source, start, seconds, ((w - gw) / 2 + x0 + cw / 2) / w, ((h - gh) / 2 + y0 + ch / 2) / h, cw / w, from = c.start, crop = cut, volume = if (k == 0) 1.0 else 0.0)
        }
        val (base, index) = Layers.toMain(t.copy(overlays = t.overlays + layer(0, at)), t.overlays.size, pieces[0].shape) ?: return null
        val start = TimelineModel.starts(base)[index]
        val floor = (TimelineModel.overlayLanes(base.overlays).maxOrNull() ?: -1) + 1
        val lanes = TimelineModel.overlayLanes(base.overlays)
        return base.copy(overlays = base.overlays.mapIndexed { i, o -> o.copy(lane = lanes[i]) } + (1 until pieces.size).map { layer(it, start).copy(lane = floor + it - 1) }) to index
    }
}
