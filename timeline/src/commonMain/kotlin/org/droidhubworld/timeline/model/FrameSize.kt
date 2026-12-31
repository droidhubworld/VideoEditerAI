package org.droidhubworld.timeline.model

/**
 * Timeline ke aakaar (`Timeline.format`: "9:16", "16:9", "1:1", "4:5", "5:4", "4:3", "21:9") ka anupaat aur naap; chhoti taraf hamesha 1080.
 * Aakaar kahin bhi seedhe "16:9" se mat milao: yahin se poochho. makereel.py me yahi `frame_size` hai.
 */
object FrameSize {
    private fun sides(format: String) = format.split(':').mapNotNull { it.toFloatOrNull()?.takeIf { v -> v > 0 } }.takeIf { it.size == 2 } ?: listOf(9f, 16f)
    /** Chaudai / unchai. */
    fun ratio(format: String): Float = sides(format).let { (a, b) -> a / b }
    fun of(format: String): Pair<Int, Int> { val (a, b) = sides(format); fun even(v: Float): Int { return kotlin.math.round(v / 2).toInt() * 2 }; return if (a <= b) 1080 to even(1080 * b / a) else even(1080 * a / b) to 1080 }
    fun floats(format: String): Pair<Float, Float> = of(format).let { (w, h) -> w.toFloat() to h.toFloat() }
    fun doubles(format: String): Pair<Double, Double> = of(format).let { (w, h) -> w.toDouble() to h.toDouble() }
    /** Badi taraf `long`: kaam ki chhoti tasveer ke liye. */
    fun within(format: String, long: Float): Pair<Float, Float> { val r = ratio(format); return if (r > 1) long to long / r else long * r to long }
}
