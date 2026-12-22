package org.droidhubworld.timeline.model

import kotlin.math.round

/**
 * Inspector ka Transform: `x`,`y` frame ke hisse me khiskav (0 = beech), `turn` degree (ghadi ki disha, koi bhi), `flipX` / `flipY` palat.
 * Kram: pehle `Clip.rotate` (90° ke kadam), phir palat, phir `turn`, zoom, khiskav. String: "x,y,turn,flipX,flipY"; "" = kuchh nahi.
 */
data class Place(val x: Double = 0.0, val y: Double = 0.0, val turn: Double = 0.0, val flipX: Boolean = false, val flipY: Boolean = false) {
    fun write(): String {
        val p = Place(r(x), r(y), r(turn), flipX, flipY)
        return if (p == Place()) "" else "${p.x},${p.y},${p.turn},${if (flipX) 1 else 0},${if (flipY) 1 else 0}"
    }

    /** `rotate` milakar ek hi baar ka ghumav (palat pehle ho chuka maan kar). */
    fun spin(rotate: Int) = if (flipX != flipY) turn - rotate else turn + rotate

    companion object {
        private fun r(v: Double) = round(v * 10000) / 10000 + 0.0   // -0.0 ko 0.0
        fun parse(text: String): Place {
            val n = text.split(',').mapNotNull(String::toDoubleOrNull)
            return if (n.size < 5) Place() else Place(n[0], n[1], n[2], n[3] > 0, n[4] > 0)
        }

        /** Kisi bhi ghumav ko -180..180 me. */
        fun wrap(degrees: Double): Double { val v = ((degrees % 360) + 360) % 360; return if (v > 180) v - 360 else v }
    }
}
