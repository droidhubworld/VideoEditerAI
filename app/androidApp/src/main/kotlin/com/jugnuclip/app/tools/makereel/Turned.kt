package com.jugnuclip.app.tools.makereel

import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import org.droidhubworld.timeline.model.Framing
import org.droidhubworld.timeline.model.Place

/** `base` (null = kuchh nahi) ke baad `after` ki saari chaalein ek hi matrix me: beech me kuchh nahi katta. */
@OptIn(UnstableApi::class)
internal class Moved(private val base: MatrixTransformation?, private val after: List<MatrixTransformation>) : MatrixTransformation {
    override fun configure(inputWidth: Int, inputHeight: Int) = base?.configure(inputWidth, inputHeight) ?: Size(inputWidth, inputHeight)
    override fun getMatrix(presentationTimeUs: Long) = Matrix(base?.getMatrix(presentationTimeUs)).apply { after.forEach { postConcat(it.getMatrix(presentationTimeUs)) } }
}

/** Tasveer ko 0° wale (frame bharne wale) naap par rakhkar [degrees] (ghadi ki disha) ghumana; khali jagah kaali (preview jaisa). */
@OptIn(UnstableApi::class)
internal class Turned(private val degrees: Int, private val width: Int, private val height: Int,
                      private val zoom: Float, private val panX: Float, private val panY: Float,
                      /** true = poori tasveer frame me baithe (kinare khali), false = frame bhare */
                      private val fit: Boolean = false,
                      /** Inspector ka azaad ghumav, palat aur khiskav */
                      private val place: Place = Place(),
                      /** Frame chehre ke saath: (clip ka second, tasveer ka anupaat) -> pan */
                      private val follow: ((Double, Float) -> Pair<Double, Double>)? = null) : MatrixTransformation {
    private var first = Long.MIN_VALUE
    private var sourceWidth = 1
    private var sourceHeight = 1

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        sourceWidth = inputWidth; sourceHeight = inputHeight
        return Size(width, height)
    }

    // NDC me y upar hai, isliye ghumav ka nishan ulta
    override fun getMatrix(presentationTimeUs: Long) = Matrix().apply {
        val s = if (!fit) scale(sourceWidth, sourceHeight, width, height)
            else Framing.fit(width.toFloat(), height.toFloat(), sourceWidth.toFloat() / sourceHeight, degrees.toDouble()).second / sourceHeight   // ghumne ke baad ka naap
        postScale(sourceWidth / 2f * s, sourceHeight / 2f * s)
        postScale(if (place.flipX) -1f else 1f, if (place.flipY) -1f else 1f)
        postRotate(-place.spin(degrees).toFloat())
        postScale(zoom, zoom)
        if (first == Long.MIN_VALUE) first = presentationTimeUs
        val pan = follow?.invoke((presentationTimeUs - first) / 1e6, sourceWidth.toFloat() / sourceHeight)
        val (x, y) = shift(sourceWidth, sourceHeight, width, height, degrees, zoom, pan?.first?.toFloat() ?: panX, pan?.second?.toFloat() ?: panY, place)
        postTranslate(x, -y)
        postScale(2f / width, 2f / height)
    }

    companion object {
        /** Pan ke hisaab se khiskav, frame ke pixel me (y neeche). */
        fun shift(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int, degrees: Int, zoom: Float, panX: Float, panY: Float, place: Place = Place()): Pair<Float, Float> {
            val fill = scale(sourceWidth, sourceHeight, width, height)
            val (x, y) = Framing.spare(width.toFloat(), height.toFloat(), sourceWidth * fill, sourceHeight * fill, degrees + place.turn, zoom)
            return (0.5f - panX) * x + (place.x * width).toFloat() to (0.5f - panY) * y + (place.y * height).toFloat()
        }

        fun scale(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int) = maxOf(width.toFloat() / sourceWidth, height.toFloat() / sourceHeight)
    }
}
