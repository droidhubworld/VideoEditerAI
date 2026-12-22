package org.droidhubworld.timeline.model

import kotlin.math.abs

/** Media ka kata hua hissa, 0..1 (baayen-upar se). */
data class CropRect(val x: Double = 0.0, val y: Double = 0.0, val w: Double = 1.0, val h: Double = 1.0) {
    val isFull get() = x < 0.001 && y < 0.001 && w > 0.999 && h > 0.999
    fun list() = listOf(x, y, w, h)

    /** Iske andar `zoom` / `panX` / `panY` wala hissa. */
    fun window(zoom: Double, panX: Double, panY: Double): CropRect {
        val sw = w / zoom; val sh = h / zoom
        return CropRect(x + (w - sw) * panX, y + (h - sh) * panY, sw, sh)
    }

    /**
     * Kone / kinare (`hx`,`hy` = -1, 0, 1) ko `dx`,`dy` khincho; dono 0 = poora dabba khiskao.
     * `lock` = w/h (fraction me) barkarar rakho; null = azaad.
     * `slide` = bada karte waqt saamne wale kinare par mat ruko: media ke kinare se takraye to dabba andar khisak jaye.
     */
    fun drag(hx: Int, hy: Int, dx: Double, dy: Double, lock: Double?, slide: Boolean = false): CropRect {
        if (hx == 0 && hy == 0) return copy(x = (x + dx).coerceIn(0.0, 1.0 - w), y = (y + dy).coerceIn(0.0, 1.0 - h))
        // jo kinara nahi pakda wo jagah par; beech wala kinara ho to doosri disha beech se badhe
        val ax = if (hx < 0) x + w else if (hx > 0) x else x + w / 2
        val ay = if (hy < 0) y + h else if (hy > 0) y else y + h / 2
        val roomW = if (slide) 1.0 else if (hx < 0) ax else if (hx > 0) 1 - ax else 2 * minOf(ax, 1 - ax)
        val roomH = if (slide) 1.0 else if (hy < 0) ay else if (hy > 0) 1 - ay else 2 * minOf(ay, 1 - ay)
        var nw = if (hx != 0) w + hx * dx else w
        var nh = if (hy != 0) h + hy * dy else h
        if (lock != null) {
            // kone se: ungli khadi chale to bhi asar ho
            val wide = if (slide && hx != 0 && hy != 0) (if (abs(nh * lock - w) > abs(nw - w)) nh * lock else nw) else if (hx != 0) nw else nh * lock
            nw = wide.coerceIn(minOf(MIN * maxOf(1.0, lock), minOf(roomW, roomH * lock)), minOf(roomW, roomH * lock))
            nh = nw / lock
        } else {
            if (hx != 0) nw = nw.coerceIn(minOf(MIN, roomW), roomW)
            if (hy != 0) nh = nh.coerceIn(minOf(MIN, roomH), roomH)
        }
        val nx = if (hx < 0) ax - nw else if (hx > 0) ax else if (lock != null) ax - nw / 2 else x
        val ny = if (hy < 0) ay - nh else if (hy > 0) ay else if (lock != null) ay - nh / 2 else y
        return CropRect(nx.coerceIn(0.0, maxOf(0.0, 1 - nw)), ny.coerceIn(0.0, maxOf(0.0, 1 - nh)), nw, nh)
    }

    /**
     * Dabba screen par wahi rahe, video `z` guna bada ho (`fx`,`fy` = ungliyon ke beech wala bindu, media me) aur
     * `dx`,`dy` utna saraka: media me dabba chhota hota hai aur ulti taraf khisakta hai.
     */
    fun zoomed(z: Double, fx: Double, fy: Double, dx: Double, dy: Double): CropRect {
        val k = z.coerceIn(minOf(1.0, maxOf(w, h)), maxOf(1.0, minOf(w, h) / MIN))
        val nw = w / k; val nh = h / k
        return CropRect((fx + (x - fx) / k - dx / k).coerceIn(0.0, maxOf(0.0, 1 - nw)), (fy + (y - fy) / k - dy / k).coerceIn(0.0, maxOf(0.0, 1 - nh)), nw, nh)
    }

    /** `t` = 0 to yahi, 1 to `to`. */
    fun toward(to: CropRect, t: Double) = CropRect(x + (to.x - x) * t, y + (to.y - y) * t, w + (to.w - w) * t, h + (to.h - h) * t)

    companion object {
        const val MIN = 0.1
        fun from(v: List<Double>) = v.takeIf { it.size == 4 && it[2] > 0 && it[3] > 0 }?.let { CropRect(it[0].coerceIn(0.0, 1.0), it[1].coerceIn(0.0, 1.0), it[2].coerceIn(0.0, 1.0), it[3].coerceIn(0.0, 1.0)) }

        /** `ratio` (chaudai/unchai, pixel me) wala sabse bada beech ka dabba, `media` anupaat ki tasveer par. */
        fun centred(ratio: Double, media: Double): CropRect {
            val k = ratio / media
            val w = minOf(1.0, k); val h = w / k
            return CropRect((1 - w) / 2, (1 - h) / 2, w, h)
        }
    }
}
