package org.droidhubworld.timeline.model

import kotlin.math.hypot
import kotlin.math.roundToInt

/** Ek lakeer. `points` = x, y, x, y... frame ke hisse me (0..1); `size` = chaudai, frame ke chhote kinare ka hissa. */
class Ink(val brush: String, val color: String, val size: Float, val alpha: Float, val points: FloatArray, val erase: Boolean = false) {
    val count get() = points.size / 2
    /** Lambai (frame `wide` : `high`); ek bindu bhi kuchh samay leta hai. */
    fun length(wide: Float, high: Float): Float {
        var sum = size * minOf(wide, high)
        for (i in 1 until count) sum += hypot((points[i * 2] - points[i * 2 - 2]) * wide, (points[i * 2 + 1] - points[i * 2 - 1]) * high)
        return sum
    }
}

/**
 * Haath se banayi cheez (Draw tool): project me do tasveer aur lakeeron ka text. Timeline par wo aam overlay hai (khisakna, ghumna, katna, keyframe, blend sab wahi).
 * `draw-<id>.png` = drawing, `draw-<id>.map.png` = har pixel kab bana (kaala shuru me, safed aakhir me ya kabhi nahi), `draw-<id>.txt` = dobara badalne ke liye.
 * Naam me "-in": ulta roop, poora frame kaala aur lakeeron ki jagah khali, yaani likhai ke andar se video dikhta hai.
 */
object Drawing {
    val BASIC = listOf("pen", "dots", "thin", "marker", "neon", "brush", "dash", "outline", "rainbow")
    /** Do bindu ke beech khinchi aakritiyan (kisi bhi Basic brush se). */
    val SHAPES = listOf("line", "arrow", "box", "round", "heart", "star", "tick", "cross")
    val PATTERN = listOf("star", "heart", "flower", "sparkle", "arrow", "note", "leaf", "ring")
    val COLORS = listOf("#FFFFFF", "#B8B8B8", "#7A7A7A", "#3C3C3C", "#000000", "#FFC107", "#FF8A00", "#FF3B30", "#FF2D87", "#D426D9", "#7C3AED", "#2D5BFF", "#00B8E6", "#00C48C", "#4CD030", "#C6F24E", "#7A4A30")

    /** `kind` ki lakeerein, bindu (ax, ay) se (bx, by) tak; sab frame ke hisse me, `wide` : `high` frame ka anupaat. */
    fun shape(kind: String, ax: Float, ay: Float, bx: Float, by: Float, wide: Float, high: Float): List<FloatArray> {
        fun at(vararg p: Float) = FloatArray(p.size) { if (it % 2 == 0) ax + (bx - ax) * p[it] else ay + (by - ay) * p[it] }
        /** Seedhi bhuja me bhi beech ke bindu: kone tez rahein aur "banta hua" barabar chale. */
        fun lines(vararg p: Float): FloatArray { val out = ArrayList<Float>(); val n = p.size / 2
            for (i in 1 until n) for (k in 0..12) { val t = k / 12f; out += p[i * 2 - 2] + (p[i * 2] - p[i * 2 - 2]) * t; out += p[i * 2 - 1] + (p[i * 2 + 1] - p[i * 2 - 1]) * t }
            return at(*out.toFloatArray()) }
        fun curve(n: Int, f: (Double) -> Pair<Double, Double>) = at(*FloatArray(2 * (n + 1)) { k -> f(k / 2 / n.toDouble()).let { if (k % 2 == 0) it.first else it.second }.toFloat() })
        return when (kind) {
            "arrow" -> {
                val dx = (bx - ax) * wide; val dy = (by - ay) * high; val long = hypot(dx, dy).coerceAtLeast(1f); val turn = kotlin.math.atan2(dy, dx); val head = minOf(long * .4f, minOf(wide, high) * .14f)
                fun tip(a: Float) = floatArrayOf(bx - kotlin.math.cos(turn + a) * head / wide, by - kotlin.math.sin(turn + a) * head / high)
                val p = tip(.55f); val q = tip(-.55f)
                fun join(x: Float, y: Float) = FloatArray(26) { k -> val t = k / 2 / 12f; if (k % 2 == 0) x + (bx - x) * t else y + (by - y) * t }
                listOf(lines(0f, 0f, 1f, 1f), join(p[0], p[1]), join(q[0], q[1]))
            }
            "box" -> listOf(lines(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f, 0f, 0f))
            "round" -> listOf(curve(48) { t -> .5 - .5 * kotlin.math.cos(t * 6.2832 + 1.5708) to .5 - .5 * kotlin.math.sin(t * 6.2832 + 1.5708) })
            "heart" -> listOf(curve(56) { t -> val a = t * 6.2832; val s = kotlin.math.sin(a); .5 + .5 * s * s * s to .45 - (13 * kotlin.math.cos(a) - 5 * kotlin.math.cos(2 * a) - 2 * kotlin.math.cos(3 * a) - kotlin.math.cos(4 * a)) / 29 })
            "star" -> listOf(lines(*FloatArray(22) { k -> val i = k / 2; val a = -1.5708 + i * .62832; val q = if (i % 2 == 0) .5 else .21; (.5 + q * if (k % 2 == 0) kotlin.math.cos(a) else kotlin.math.sin(a)).toFloat() }))
            "tick" -> listOf(lines(0f, .55f, .36f, 1f, 1f, 0f))
            "cross" -> listOf(lines(0f, 0f, 1f, 1f), lines(1f, 0f, 0f, 1f))
            else -> listOf(lines(0f, 0f, 1f, 1f))
        }
    }

    /** Jis kram me banaya usi me dikhe; ulte kram me; baar-baar banta rahe. */
    const val ORDER = "order"; const val BACK = "orderback"; const val LOOP = "c_order"
    val IDS = listOf(ORDER, BACK, LOOP)

    fun file(id: String, inside: Boolean) = "draw-$id${if (inside) "-in" else ""}.png"
    fun isDrawing(source: String) = source.substringAfterLast('/').let { it.startsWith("draw-") && it.endsWith(".png") && !it.endsWith(MAP) }
    fun isInside(source: String) = isDrawing(source) && source.endsWith("-in.png")
    private const val MAP = ".map.png"
    fun map(source: String) = source.removeSuffix(".png") + MAP
    fun notes(source: String) = source.removeSuffix(".png") + ".txt"

    /** Kinara kitna naram (0..1 samay). */
    const val SOFT = .03f
    /** Ek kadam: kitna bana (`part` 0..1), shuru se ya aakhir se (`back`). */
    data class Step(val back: Boolean, val part: Float) {
        /** `at` = nakshe ka maan 0..1 -> kitna dikhe. Alpha = at * slope + base (rang badalne wali matrix se bhi yahi). */
        val slope get() = if (back) 1 / SOFT else -1 / SOFT
        val base get() = (part * (1 + SOFT) - if (back) 1f else 0f) / SOFT
        fun alpha(at: Float) = (at * slope + base).coerceIn(0f, 1f)
    }

    /** Is pal ke kadam; poori drawing dikhti ho to khali. `t` = overlay ke shuru se. */
    fun at(animIn: String, animOut: String, t: Double, duration: Double, animSeconds: Double): List<Step> {
        if (animIn == LOOP) {
            val long = animSeconds.coerceAtLeast(.2); val now = t.coerceAtLeast(0.0) % (long * 1.6)   // bana, phir thoda ruka, phir se
            return if (now < long) listOf(Step(false, (now / long).toFloat())) else emptyList()
        }
        val long = ClipAnim.seconds(duration, animSeconds).coerceAtLeast(.01)
        return listOfNotNull(
            if (t < long && (animIn == ORDER || animIn == BACK)) Step(animIn == BACK, (t / long).toFloat().coerceIn(0f, 1f)) else null,
            // jaate waqt wahi hissa pehle mitta hai jo pehle bana tha (ulte me ulta)
            if (duration - t < long && (animOut == ORDER || animOut == BACK)) Step(animOut == ORDER, ((duration - t) / long).toFloat().coerceIn(0f, 1f)) else null)
    }

    // ---- lakeeron ka text: pehli line "w:h:x:y:bw:bh:inside", phir har line ek lakeer ----
    /** `box` = drawing frame ke kis hisse me thi (dobara badalne par overlay ka khiskav aur naap bana rahe). */
    class Saved(val box: CropRect, val inside: Boolean, val inks: List<Ink>)

    private fun r(v: Float) = (v * 10000).roundToInt()
    fun write(d: Saved) = (listOf(listOf(d.box.x, d.box.y, d.box.w, d.box.h).joinToString(":") + ":" + if (d.inside) 1 else 0) +
        d.inks.map { i -> listOf(i.brush, i.color, r(i.size), r(i.alpha), if (i.erase) 1 else 0, i.points.joinToString(",") { r(it).toString() }).joinToString(";") }).joinToString("\n")

    fun parse(text: String): Saved? {
        val lines = text.lines().filter { it.isNotBlank() }
        val head = lines.firstOrNull()?.split(':')?.takeIf { it.size == 5 } ?: return null
        val n = head.map { it.toDoubleOrNull() ?: return null }
        return Saved(CropRect(n[0], n[1], n[2], n[3]), n[4] == 1.0, lines.drop(1).mapNotNull { l ->
            val p = l.split(';'); if (p.size != 6) return@mapNotNull null
            val at = p[5].split(',').mapNotNull { it.toIntOrNull() }
            if (at.size < 2 || at.size % 2 != 0) null else Ink(p[0], p[1], (p[2].toIntOrNull() ?: 100) / 10000f, (p[3].toIntOrNull() ?: 10000) / 10000f, FloatArray(at.size) { at[it] / 10000f }, p[4] == "1")
        })
    }
}
