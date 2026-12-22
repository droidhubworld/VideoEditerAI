package org.droidhubworld.timeline.model

private val VIDEO_EXT = setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp", "avi")

val Overlay.isVideo get() = source.substringAfterLast('.').lowercase() in VIDEO_EXT

/** Timeline ke `t` par video overlay ki file me kahan. */
fun Overlay.sourceAt(t: Double): Double {
    val local = (t - start).coerceIn(0.0, duration)
    return if (curve.isEmpty()) from + local * speed else from + duration * speed * SpeedCurve.source(curve, local / duration)
}

/** `t` par tasveer ka dikhne wala hissa: (zoom, panX, panY). Crop + Effects (`motion`); makereel.py me yahi ganit. */
fun Overlay.view(t: Double): Triple<Double, Double, Double> {
    val p = ((t - start) / duration).coerceIn(0.0, 1.0)
    val (z, x, y) = moved(t, p)
    return if (strength >= 1) Triple(z, x, y) else Triple(zoom + (z - zoom) * strength, panX + (x - panX) * strength, panY + (y - panY) * strength)
}

private fun Overlay.moved(t: Double, p: Double): Triple<Double, Double, Double> =
    when (motion) {
        "in" -> Triple(zoom * (1 + .15 * p), panX, panY)
        "out" -> Triple(zoom * (1.15 - .15 * p), panX, panY)
        "left" -> Triple(zoom * 1.15, 1 - p, panY)
        "right" -> Triple(zoom * 1.15, p, panY)
        "up" -> Triple(zoom * 1.15, panX, 1 - p)
        "down" -> Triple(zoom * 1.15, panX, p)
        "shake" -> Effects.shake(t - start).let { Triple(zoom * 1.12, it.first, it.second) }
        else -> Triple(zoom, panX, panY)
    }

/** Source ka dikhne wala dabba: Crop ke andar Effects. */
fun Overlay.window(t: Double): CropRect {
    val (z, px, py) = view(t)
    return (crop ?: CropRect()).window(z, px, py)
}
