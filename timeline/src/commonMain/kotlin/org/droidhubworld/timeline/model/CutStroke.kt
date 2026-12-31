package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Kati hui cheez ke charon or ki lakeer. `Clip.chroma` / `Overlay.chroma` ke peechhe judi rahti hai: "cut#st:solid,ffffff,35,100"
 * (`Cutout.stroke`). `size` aur `opacity` 0..100. makereel.py ka `stroke_line` yahi hisaab maanta hai.
 */
data class CutStroke(val kind: String = "solid", val rgb: Int = 0xFFFFFF, val size: Int = 35, val opacity: Int = 100) {
    fun write() = "$kind,${rgb.toString(16).padStart(6, '0')},$size,$opacity"

    /** Mask (`alpha` 0..255) ke naap par lakeer kitni gaadhi hai (0..255); cheez ke andar bhi, taaki naram kinare ke neeche khaali na dikhe. */
    fun line(alpha: IntArray, w: Int, h: Int): IntArray {
        val unit = max(w, h) / 384f; val thick = (1 + size * .13f) * unit
        val soft = ObjectCut.box(FloatArray(w * h) { alpha[it] / 255f }, w, h, max(1, (2 * unit).roundToInt()))
        val on = BooleanArray(w * h) { soft[it] >= .5f }
        val gap = thick * .8f + 2 * unit
        val out = when (kind) {
            "straight" -> distance(on, w, h, thick + 1, true).let { d -> FloatArray(d.size) { (thick + .5f - d[it]).coerceIn(0f, 1f) } }
            "offset" -> distance(on, w, h, gap + thick + 1, false).let { d -> FloatArray(d.size) { (gap + thick + .5f - d[it]).coerceIn(0f, 1f) * (d[it] - gap + .5f).coerceIn(0f, 1f) } }
            // chamak: kinare par gaadhi, bahar ko dheere-dheere ghulti
            "glow" -> distance(on, w, h, thick * GLOW + 1, false).let { d -> FloatArray(d.size) { i -> if (d[i] > thick * GLOW) 0f else kotlin.math.exp(-max(0f, d[i] - thick * .35f) / (thick * .95f)) * (1 - d[i] / (thick * GLOW)).coerceIn(0f, 1f).let { v -> min(1f, v * 1.6f) } } }
            "dotted" -> dots(distance(on, w, h, gap + 1, false).let { d -> BooleanArray(d.size) { d[it] <= gap } }, w, h, max(.8f, thick * .6f))
            else -> distance(on, w, h, thick + 1, false).let { d -> FloatArray(d.size) { (thick + .5f - d[it]).coerceIn(0f, 1f) } }
        }
        val smooth = if (kind == "dotted") out else ObjectCut.box(out, w, h, 1)
        return IntArray(w * h) { (smooth[it] * opacity / 100f * 255 + .5f).toInt().coerceIn(0, 255) }
    }

    /** `on` se doori, `reach` tak (aage sab dur). `sharp` = aath-kona naap: seedhi dhaar aur nukile kone. */
    private fun distance(on: BooleanArray, w: Int, h: Int, reach: Float, sharp: Boolean): FloatArray {
        val far = 1e6f; val n = ceil(reach).toInt(); val row = FloatArray(w * h) { far }
        for (y in 0 until h) {
            var last = -1; for (x in 0 until w) { if (on[y * w + x]) last = x; if (last >= 0) row[y * w + x] = (x - last).toFloat() }
            last = -1; for (x in w - 1 downTo 0) { if (on[y * w + x]) last = x; if (last >= 0) row[y * w + x] = min(row[y * w + x], (last - x).toFloat()) }
        }
        val out = FloatArray(w * h) { far }
        for (y in 0 until h) for (v in max(0, y - n)..min(h - 1, y + n)) {
            val dy = abs(v - y).toFloat(); val a = y * w; val b = v * w
            for (x in 0 until w) { val dx = row[b + x]; if (dx <= n) { val d = if (sharp) max(max(dx, dy), (dx + dy) * .7071f) else dx * dx + dy * dy; if (d < out[a + x]) out[a + x] = d } }
        }
        if (!sharp) for (i in out.indices) if (out[i] < far) out[i] = sqrt(out[i])
        return out
    }

    /** `on` ke kinare par barabar doori se gol bindu, sabse upar wale bindu se shuru (video me idhar-udhar na kude). Tasveer ke kinare par nahi. */
    private fun dots(on: BooleanArray, w: Int, h: Int, r: Float): FloatArray {
        val out = FloatArray(w * h); val seen = BooleanArray(w * h)
        val dx = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1); val dy = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
        fun at(x: Int, y: Int) = x in 0 until w && y in 0 until h && on[y * w + x]
        val space = r * 2 * 1.9f
        for (sy in 0 until h) for (sx in 0 until w) {
            if (!at(sx, sy) || at(sx - 1, sy) || seen[sy * w + sx]) continue
            val px = ArrayList<Int>(); val py = ArrayList<Int>(); val run = ArrayList<Float>(); var x = sx; var y = sy; var back = 4; var long = 0f
            while (px.size < w * h) {
                px.add(x); py.add(y); run.add(long); seen[y * w + x] = true
                var go = -1; for (k in 1..8) { val d = (back + k) % 8; if (at(x + dx[d], y + dy[d])) { go = d; break } }
                if (go < 0) break
                x += dx[go]; y += dy[go]; back = (go + if (go % 2 == 0) 6 else 5) % 8; long += if (go % 2 == 0) 1f else 1.4142f
                if (x == sx && y == sy) break
            }
            val count = (long / space).toInt(); if (count < 6) continue
            var i = 0
            for (k in 0 until count) {
                val want = k * long / count; while (i + 1 < run.size && run[i + 1] <= want) i++
                val cx = px[i]; val cy = py[i]; if (cx < 2 || cy < 2 || cx > w - 3 || cy > h - 3) continue
                val m = ceil(r + 1).toInt()
                for (v in max(0, cy - m)..min(h - 1, cy + m)) for (u in max(0, cx - m)..min(w - 1, cx + m)) {
                    val c = (r + .5f - hypot((u - cx).toFloat(), (v - cy).toFloat())).coerceIn(0f, 1f); if (c > out[v * w + u]) out[v * w + u] = c }
            }
        }
        return out
    }

    companion object {
        /** Chamak kitni motaiyon tak jaye. */
        const val GLOW = 3.6f
        val KINDS = listOf("straight", "solid", "offset", "dotted", "glow")
        fun parse(s: String): CutStroke? { val p = s.split(','); if (p.size != 4 || p[0] !in KINDS) return null
            return CutStroke(p[0], p[1].toIntOrNull(16) ?: return null, p[2].toIntOrNull()?.coerceIn(1, 100) ?: return null, p[3].toIntOrNull()?.coerceIn(0, 100) ?: return null) }
    }
}
