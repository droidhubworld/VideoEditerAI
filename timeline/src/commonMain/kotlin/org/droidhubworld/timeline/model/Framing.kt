package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Frame me tasveer ka naap aur kitna khisak sakti hai. Preview, crop screen aur phone ka export yahi use karte hain. */
object Framing {
    /** [shape] (chaudai / unchai) wali tasveer frame ko bharne ke liye kitni badi (0° par). */
    fun media(width: Float, height: Float, shape: Float) = if (shape > width / height) height * shape to height else width to width / shape

    /** Ghumane aur zoom ke baad frame se bahar kitna bacha (x, y): pan 0..1 isi ke andar chalta hai. */
    fun spare(width: Float, height: Float, mediaWidth: Float, mediaHeight: Float, degrees: Int, zoom: Float): Pair<Float, Float> {
        val rad = degrees * PI / 180
        val c = abs(cos(rad)).toFloat(); val s = abs(sin(rad)).toFloat()
        return max(0f, (mediaWidth * c + mediaHeight * s) * zoom - width) to max(0f, (mediaWidth * s + mediaHeight * c) * zoom - height)
    }
}
