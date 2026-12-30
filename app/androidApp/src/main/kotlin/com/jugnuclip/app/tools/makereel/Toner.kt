package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import org.droidhubworld.timeline.model.Grade
import org.droidhubworld.timeline.model.Hsl

/** Overlay ki tasveer par Graphs / rang ke pahiye (`Grade`): pehle `paint` ka rang wala matrix, phir har channel ki table. Preview ka `gradeEffect` wala hi hisaab. */
internal class Toner(grade: String, adjust: Map<String, Double> = emptyMap()) {
    /** HSL aur Vibrance: 64^3 khaanon me rang kitna badla (R, G, B); farak halke-halke badalta hai, isliye paas wala khaana hi kaafi. */
    private val shift: IntArray? = Hsl.lut(adjust)?.let { val n = Hsl.numbers(adjust) ?: FloatArray(24); val v = (adjust[Hsl.VIBRANCE] ?: 0.0).toFloat(); val c = FloatArray(3)
        IntArray(64 * 64 * 64 * 3).also { out -> for (i in 0 until 64 * 64 * 64) { val a = floatArrayOf((i shr 12) / 63f, (i shr 6 and 63) / 63f, (i and 63) / 63f); a.copyInto(c); Hsl.change(c, n, v); for (k in 0..2) out[i * 3 + k] = Math.round((c[k] - a[k]) * 255) } } }
    private val table = Grade.parse(grade).table(256).map { t -> IntArray(256) { (t[it] * 255 + .5f).toInt() } }
    private var out: Bitmap? = null
    private var pixels = IntArray(0)
    private var last: Any? = null

    /** `area` = tasveer ka hissa. `key` wahi ho (rukti tasveer, wahi rang) to dobara hisaab nahi. Nateeja agli baar tak hi sahi. */
    fun tone(picture: Bitmap, area: Rect, paint: Paint, key: Any?): Bitmap {
        val w = area.width().coerceAtLeast(1); val h = area.height().coerceAtLeast(1)
        val to = out?.takeIf { it.width == w && it.height == h }
        if (to != null && key != null && key == last) return to
        last = key
        val made = to ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { out?.recycle(); out = it }
        made.eraseColor(Color.TRANSPARENT)
        val seen = paint.alpha; paint.alpha = 255; Canvas(made).drawBitmap(picture, area, Rect(0, 0, w, h), paint); paint.alpha = seen
        if (pixels.size != w * h) pixels = IntArray(w * h)
        made.getPixels(pixels, 0, w, 0, 0, w, h); val (r, g, b) = table
        for (i in pixels.indices) { val c = pixels[i]; if (c ushr 24 != 0) { var x = r[c shr 16 and 255]; var y = g[c shr 8 and 255]; var z = b[c and 255]
            if (shift != null) { val at = ((x * 63 + 127) / 255 shl 12 or ((y * 63 + 127) / 255 shl 6) or (z * 63 + 127) / 255) * 3; x = (x + shift[at]).coerceIn(0, 255); y = (y + shift[at + 1]).coerceIn(0, 255); z = (z + shift[at + 2]).coerceIn(0, 255) }
            pixels[i] = (c and -0x1000000) or (x shl 16) or (y shl 8) or z } }
        made.setPixels(pixels, 0, w, 0, 0, w, h)
        return made
    }
    fun release() { out?.recycle(); out = null }
}
