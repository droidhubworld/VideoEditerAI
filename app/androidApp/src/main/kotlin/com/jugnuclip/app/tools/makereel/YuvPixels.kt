package com.jugnuclip.app.tools.makereel

/** Decoder ke YUV 4:2:0 frame ko ARGB me (chhota karte hue). Android se alag, taaki JVM test ho sake. */
internal object YuvPixels {
    class Plane(val bytes: ByteArray, val rowStride: Int, val pixelStride: Int)

    /**
     * `left/top/width/height` = frame ka asli hissa (decoder kinare par padding deta hai); `out` = outWidth × outHeight.
     * `bt709` / `full` = rang ka paimana (HD video aam taur par 709, limited range).
     */
    fun toArgb(
        y: Plane, u: Plane, v: Plane, left: Int, top: Int, width: Int, height: Int,
        out: IntArray, outWidth: Int, outHeight: Int, bt709: Boolean, full: Boolean,
    ) {
        // 10 bit fixed point
        val gain = if (full) 1024 else 1192
        val rv = if (full) (if (bt709) 1613 else 1436) else (if (bt709) 1836 else 1634)
        val gu = if (full) (if (bt709) 192 else 352) else (if (bt709) 218 else 401)
        val gv = if (full) (if (bt709) 479 else 731) else (if (bt709) 546 else 833)
        val bu = if (full) (if (bt709) 1900 else 1815) else (if (bt709) 2163 else 2066)
        val black = if (full) 0 else 16
        val column = IntArray(outWidth) { left + it * width / outWidth }
        // bahut chhota karte waqt ek hi pixel uthane se dhaariyan banti hain: chamak (Y) ke 4 namoone ka ausat
        val smooth = width * 2 >= outWidth * 3
        val half = IntArray(outWidth) { if (smooth) left + (it * 2 + 1) * width / (outWidth * 2) else column[it] }
        fun line(row: Int) {
            var i = row * outWidth
            val sy = top + row * height / outHeight
            val yRow = sy * y.rowStride
            val yRow2 = if (smooth) (top + (row * 2 + 1) * height / (outHeight * 2)) * y.rowStride else yRow
            val uRow = (sy / 2) * u.rowStride
            val vRow = (sy / 2) * v.rowStride
            for (x in 0 until outWidth) {
                val sx = column[x]
                var luma = y.bytes[yRow + sx * y.pixelStride].toInt() and 255
                if (smooth) luma = (luma + (y.bytes[yRow + half[x] * y.pixelStride].toInt() and 255)
                    + (y.bytes[yRow2 + sx * y.pixelStride].toInt() and 255) + (y.bytes[yRow2 + half[x] * y.pixelStride].toInt() and 255) + 2) shr 2
                val l = gain * (luma - black) + 512   // gol karne ke liye
                val cb = (u.bytes[uRow + (sx / 2) * u.pixelStride].toInt() and 255) - 128
                val cr = (v.bytes[vRow + (sx / 2) * v.pixelStride].toInt() and 255) - 128
                val r = ((l + rv * cr) shr 10).coerceIn(0, 255)
                val g = ((l - gu * cb - gv * cr) shr 10).coerceIn(0, 255)
                val b = ((l + bu * cb) shr 10).coerceIn(0, 255)
                out[i++] = -0x1000000 or (r shl 16) or (g shl 8) or b
            }
        }
        // har row alag: phone ke saare core lagao (1080p par ek core bahut dheema tha)
        java.util.stream.IntStream.range(0, outHeight).parallel().forEach { line(it) }
    }
}
