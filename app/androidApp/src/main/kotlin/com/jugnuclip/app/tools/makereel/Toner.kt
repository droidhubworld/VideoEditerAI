package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import org.droidhubworld.timeline.model.Grade

/** Overlay ki tasveer par Graphs / rang ke pahiye (`Grade`): pehle `paint` ka rang wala matrix, phir har channel ki table. Preview ka `gradeEffect` wala hi hisaab. */
internal class Toner(grade: String) {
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
        for (i in pixels.indices) { val c = pixels[i]; if (c ushr 24 != 0) pixels[i] = (c and -0x1000000) or (r[c shr 16 and 255] shl 16) or (g[c shr 8 and 255] shl 8) or b[c and 255] }
        made.setPixels(pixels, 0, w, 0, 0, w, h)
        return made
    }
    fun release() { out?.recycle(); out = null }
}
