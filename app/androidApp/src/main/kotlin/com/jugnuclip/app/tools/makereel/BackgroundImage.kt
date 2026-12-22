package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import org.droidhubworld.timeline.model.CanvasBack
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Background ki gradient / texture / tasveer ke badlav ko W×H ki ek tasveer me badlo (hisaab `CanvasBack` aur makereel.py jaisa). */
internal object BackgroundImage {
    fun make(back: CanvasBack, picture: ByteArray?, width: Int, height: Int, out: File): File? {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.BLACK)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val g = back.gradient
        if (g != null) {
            val from = Color.parseColor(g.from); val to = Color.parseColor(g.to)
            val cx = width / 2f; val cy = height / 2f
            val dx = cos(Math.toRadians(g.angle.toDouble())).toFloat(); val dy = sin(Math.toRadians(g.angle.toDouble())).toFloat()
            val half = (abs(width * dx) + abs(height * dy)) / 2
            paint.shader = if (g.radial) RadialGradient(cx, cy, hypot(width.toFloat(), height.toFloat()) / 2, from, to, Shader.TileMode.CLAMP)
                else LinearGradient(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half, from, to, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        } else {
            val bytes = picture ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, this) }
            val sample = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 2048)
            val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            val sx = width.toFloat() / source.width; val sy = height.toFloat() / source.height
            val scale = if (back.fit) minOf(sx, sy) else maxOf(sx, sy)
            val w = source.width * scale; val h = source.height * scale
            val place = RectF((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
            val b = back.brightness / 100f
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setScale(b, b, b, 1f) })
            canvas.drawBitmap(source, null, place, paint)
            source.recycle()
        }
        // dhundhla: chhota karke wapas bada (halka aur har Android par ek sa)
        var last = result
        if (back.imageBlur > 0) {
            val shrink = 1f + minOf(width, height) * CanvasBack.MAX_IMAGE_BLUR * back.imageBlur / 100f
            val small = Bitmap.createScaledBitmap(result, maxOf(2, (width / shrink).toInt()), maxOf(2, (height / shrink).toInt()), true)
            last = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(last).drawBitmap(small, Matrix().apply { setScale(width.toFloat() / small.width, height.toFloat() / small.height) }, Paint(Paint.FILTER_BITMAP_FLAG))
            small.recycle(); result.recycle()
        }
        out.parentFile?.mkdirs()
        val ok = out.outputStream().use { last.compress(Bitmap.CompressFormat.PNG, 100, it) }
        last.recycle()
        return out.takeIf { ok }
    }
}
