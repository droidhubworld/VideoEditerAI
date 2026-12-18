package com.jugnuclip.app.tools.makereel

import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import org.droidhubworld.timeline.model.Framing

/** Tasveer ko 0° wale (frame bharne wale) naap par rakhkar [degrees] (ghadi ki disha) ghumana; khali jagah kaali (preview jaisa). */
@OptIn(UnstableApi::class)
internal class Turned(private val degrees: Int, private val width: Int, private val height: Int,
                      private val zoom: Float, private val panX: Float, private val panY: Float,
                      /** true = poori tasveer frame me baithe (kinare khali), false = frame bhare */
                      private val fit: Boolean = false) : MatrixTransformation {
    private var sourceWidth = 1
    private var sourceHeight = 1

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        sourceWidth = inputWidth; sourceHeight = inputHeight
        return Size(width, height)
    }

    // NDC me y upar hai, isliye ghumav ka nishan ulta
    override fun getMatrix(presentationTimeUs: Long) = Matrix().apply {
        val s = if (!fit) scale(sourceWidth, sourceHeight, width, height)
            else if (degrees % 180 != 0) minOf(width.toFloat() / sourceHeight, height.toFloat() / sourceWidth)   // ghumne ke baad ka naap
            else minOf(width.toFloat() / sourceWidth, height.toFloat() / sourceHeight)
        postScale(sourceWidth / 2f * s, sourceHeight / 2f * s)
        postRotate(-degrees.toFloat())
        postScale(zoom, zoom)
        val (x, y) = shift(sourceWidth, sourceHeight, width, height, degrees, zoom, panX, panY)
        postTranslate(x, -y)
        postScale(2f / width, 2f / height)
    }

    companion object {
        /** Pan ke hisaab se khiskav, frame ke pixel me (y neeche). */
        fun shift(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int, degrees: Int, zoom: Float, panX: Float, panY: Float): Pair<Float, Float> {
            val fill = scale(sourceWidth, sourceHeight, width, height)
            val (x, y) = Framing.spare(width.toFloat(), height.toFloat(), sourceWidth * fill, sourceHeight * fill, degrees, zoom)
            return (0.5f - panX) * x to (0.5f - panY) * y
        }

        fun scale(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int) = maxOf(width.toFloat() / sourceWidth, height.toFloat() / sourceHeight)
    }
}
