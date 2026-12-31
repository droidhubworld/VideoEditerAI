package org.droidhubworld.timeline.model

/**
 * Kate insaan ka kinara narm chale: mask ek second me 8 hi bante hain (AI ka kaam mehnga), video 30 frame ka. Do mask ke beech kitna khiska / bada hua
 * naapkar dono ko us pal ki jagah laao aur milao. Preview (`TwinVideo`), phone export (`Media3ReelRenderer.cut`) aur makereel.py (`smooth_masks`) me yahi ganit.
 */
object MatteFlow {
    /** Mask kaise rakhna: naya = .5 + (purana - .5) * size + (x, y), sab 0..1 me. */
    data class Lay(val size: Double, val x: Double, val y: Double)
    /** Is pal ke do mask (`Cutout.index` jaise number) aur doosre ka hissa. */
    fun at(seconds: Double): Triple<Int, Int, Double> { val v = maxOf(0.0, seconds * Cutout.FPS); val i = kotlin.math.floor(v + 1e-6).toInt(); return Triple(i, i + 1, (v - i).coerceIn(0.0, 1.0)) }

    /** `alpha(x, y)` = 0..255, `Blueprint.W` x `H` ke khane. */
    fun small(alpha: (Int, Int) -> Int) = Blueprint.Frame(0.0, IntArray(Blueprint.W * Blueprint.H) { i -> val a = alpha(i % Blueprint.W, i / Blueprint.W).coerceIn(0, 255); (a shl 16) or (a shl 8) or a })
    /** a se b tak ki chaal; itni alag ho ki naap bharose ka nahi (kataav, insaan nikal gaya) to null. */
    fun move(a: Blueprint.Frame, b: Blueprint.Frame): Blueprint.Shift? = Blueprint.shift(a, b).takeIf { it.rest < 14 && it.zoom in .85..1.18 && kotlin.math.abs(it.x) < .15 && kotlin.math.abs(it.y) < .07 }
    /** `f` = a se b ke beech kahan (0..1): (a kaise, b kaise). */
    fun lay(m: Blueprint.Shift, f: Double): Pair<Lay, Lay> { val grow = 1 + f * (m.zoom - 1); val s = grow / m.zoom; return Lay(grow, f * m.x, f * m.y) to Lay(s, f * m.x - m.x * s, f * m.y - m.y * s) }
}
