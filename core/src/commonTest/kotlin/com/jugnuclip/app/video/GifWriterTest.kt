package com.jugnuclip.app.video

import kotlin.random.Random
import kotlin.test.*

class GifWriterTest {
    @Test fun paletteFindsEveryColor() {
        val three = intArrayOf(0xFF0000, 0x00FF00, 0x0000FF)
        val found = GifWriter.palette(IntArray(900) { three[it % 3] })
        assertTrue(three.all { it in found.toList() }, found.take(5).joinToString { it.toString(16) })
    }

    /** Bani LZW ko khud khol kar dekho: har pixel wahi rang (table bharne aur dobara shuru hone ke baad bhi). */
    @Test fun framesDecodeBack() {
        val w = 160; val h = 120; val random = Random(4)
        val colors = IntArray(255) { random.nextInt(0x1000000) }
        val pixels = IntArray(w * h) { colors[random.nextInt(255)] }
        val out = mutableListOf<Byte>()
        val gif = GifWriter(w, h, colors) { out += it.toList() }
        gif.frame(pixels, 7); gif.frame(pixels, 7); gif.end()
        val b = out.toByteArray()
        assertEquals("GIF89a", b.decodeToString(0, 6))
        val start = 13 + 768 + 19 + 8 + 10
        val first = unpack(b, start)
        assertEquals(w * h, first.first.size)
        assertTrue(first.first.all { it != 255 })
        // doosra frame wahi tasveer: sab "pichhle jaisa"
        val second = unpack(b, first.second + 8 + 10)
        assertEquals(w * h, second.first.size); assertTrue(second.first.all { it == 255 })
        assertEquals(0x3B, b.last().toInt())
    }

    private fun unpack(b: ByteArray, at: Int): Pair<List<Int>, Int> {
        assertEquals(8, b[at].toInt())
        var i = at + 1; val data = mutableListOf<Int>()
        while (b[i].toInt() != 0) { val n = b[i].toInt() and 255; repeat(n) { data += b[i + 1 + it].toInt() and 255 }; i += n + 1 }
        var bit = 0; var size = 9
        fun read(): Int { var v = 0; for (k in 0 until size) v = v or ((data[(bit + k) / 8] shr ((bit + k) % 8) and 1) shl k); bit += size; return v }
        val table = ArrayList<List<Int>>(); fun reset() { table.clear(); for (k in 0..257) table += listOf(k); size = 9 }
        reset(); val out = ArrayList<Int>(); var past: List<Int>? = null
        while (true) {
            val c = read()
            if (c == 257) break
            if (c == 256) { reset(); past = null; continue }
            val now = if (c < table.size) table[c] else past!! + past.first()
            out += now
            if (past != null && table.size < 4096) table += past + now.first()
            if (table.size == (1 shl size) && size < 12) size++
            past = now
        }
        return out to i + 1
    }
}
