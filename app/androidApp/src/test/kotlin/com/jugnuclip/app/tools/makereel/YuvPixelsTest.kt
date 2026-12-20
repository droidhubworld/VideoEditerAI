package com.jugnuclip.app.tools.makereel

import org.junit.Assert.assertEquals
import org.junit.Test

class YuvPixelsTest {
    private fun one(y: Int, u: Int, v: Int, full: Boolean): Int {
        val out = IntArray(1)
        fun p(value: Int) = YuvPixels.Plane(ByteArray(4) { value.toByte() }, 2, 1)
        YuvPixels.toArgb(p(y), p(u), p(v), 0, 0, 2, 2, out, 1, 1, bt709 = false, full = full)
        return out[0] and 0xFFFFFF
    }

    @Test fun blackWhiteAndRed() {
        assertEquals(0x000000, one(16, 128, 128, false))
        assertEquals(0xFFFFFF, one(235, 128, 128, false))
        assertEquals(0xFFFFFF, one(255, 128, 128, true))
        val red = one(81, 90, 240, false)   // BT.601 ka shuddh laal
        assertEquals(true, (red shr 16) >= 250 && (red and 0xFF00) <= 0x0500 && (red and 0xFF) <= 5)
    }

    @Test fun shrinkingAveragesNeighbours() {
        // 2x2 safed/kaala chaukhana ek pixel me: beech ka bhoora, koi ek rang nahi
        val y = YuvPixels.Plane(byteArrayOf(0, -1, -1, 0), 2, 1)
        val grey = YuvPixels.Plane(ByteArray(1) { 128.toByte() }, 1, 1)
        val out = IntArray(1)
        YuvPixels.toArgb(y, grey, grey, 0, 0, 2, 2, out, 1, 1, bt709 = false, full = true)
        assertEquals(128, out[0] and 255)
    }

    @Test fun skipsPaddingAndCrops() {
        // 4 chaudi row me asli frame column 2 se: wahi padhna hai
        val y = YuvPixels.Plane(byteArrayOf(16, 16, -21, -21, 16, 16, -21, -21), 4, 1)
        val grey = YuvPixels.Plane(ByteArray(4) { 128.toByte() }, 2, 1)
        val out = IntArray(4)
        YuvPixels.toArgb(y, grey, grey, 2, 0, 2, 2, out, 2, 2, bt709 = true, full = false)
        assertEquals(List(4) { -1 }, out.toList())
    }
}
