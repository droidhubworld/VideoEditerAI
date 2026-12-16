package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.engine.JpegSplitter
import kotlin.test.Test
import kotlin.test.assertEquals

class JpegSplitterTest {
    private fun jpeg(v: Int) = byteArrayOf(-1, -40, v.toByte(), -1, 0, -1, -39)

    @Test fun splitsFramesCutAnywhere() {
        val all = jpeg(1) + jpeg(2) + jpeg(3)
        for (step in 1..all.size) {
            val split = JpegSplitter()
            val out = all.toList().chunked(step).flatMap { split.feed(it.toByteArray()) }
            assertEquals(listOf(1, 2, 3), out.map { it[2].toInt() }, "step $step")
            assertEquals(7, out[0].size)
        }
    }
}
