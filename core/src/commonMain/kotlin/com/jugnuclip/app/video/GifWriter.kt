package com.jugnuclip.app.video

/**
 * Chalti GIF likhna (phone ke chhote ffmpeg me GIF nahi). Rang: sab frame ke namune se ek 255 rang ki table (median cut), 256va = "pichhle jaisa".
 * `emit` me tukde seedhe file me likho, poori GIF yaad me nahi rehti.
 */
class GifWriter(private val width: Int, private val height: Int, palette: IntArray, private val emit: (ByteArray) -> Unit) {
    private val colors = palette.copyOf(255)
    private val near = ShortArray(1 shl 15) { -1 }   // 15 bit rang -> table ka ank
    private var past: IntArray? = null

    init {
        val head = Bytes()
        head.text("GIF89a"); head.short(width); head.short(height)
        head.byte(0xF7); head.byte(0); head.byte(0)
        for (i in 0..255) { val c = if (i < 255) colors[i] else 0; head.byte(c shr 16); head.byte(c shr 8); head.byte(c) }
        // hamesha dohrao
        head.byte(0x21); head.byte(0xFF); head.byte(11); head.text("NETSCAPE2.0"); head.byte(3); head.byte(1); head.short(0); head.byte(0)
        emit(head.take())
    }

    /** `pixels` ARGB, `centis` = kitne 1/100 second dikhe. */
    fun frame(pixels: IntArray, centis: Int) {
        val out = Bytes()
        out.byte(0x21); out.byte(0xF9); out.byte(4); out.byte(0x05); out.short(centis); out.byte(255); out.byte(0)
        out.byte(0x2C); out.short(0); out.short(0); out.short(width); out.short(height); out.byte(0)
        val before = past
        val index = ByteArray(width * height)
        for (y in 0 until height) for (x in 0 until width) {
            val i = y * width + x; val c = pixels[i]
            if (before != null && close(c, before[i])) { index[i] = 255.toByte(); continue }
            // 4x4 daane: kam rang me bhi dhalaan saaf
            val d = DITHER[(y and 3) * 4 + (x and 3)]
            fun v(shift: Int) = ((c shr shift and 255) + d).coerceIn(0, 255)
            index[i] = nearest(v(16), v(8), v(0)).toByte()
        }
        val kept = before ?: IntArray(pixels.size)
        for (i in index.indices) if (index[i] != 255.toByte()) kept[i] = pixels[i]
        past = kept
        lzw(index, out)
        emit(out.take())
    }

    fun end() = emit(byteArrayOf(0x3B))

    private fun close(a: Int, b: Int): Boolean {
        fun d(s: Int) = kotlin.math.abs((a shr s and 255) - (b shr s and 255))
        return d(16) < 6 && d(8) < 5 && d(0) < 7
    }

    private fun nearest(r: Int, g: Int, b: Int): Int {
        val key = (r shr 3 shl 10) or (g shr 3 shl 5) or (b shr 3)
        near[key].toInt().let { if (it >= 0) return it }
        var best = 0; var least = Int.MAX_VALUE
        for (i in 0 until 255) {
            val c = colors[i]; val dr = (c shr 16 and 255) - r; val dg = (c shr 8 and 255) - g; val db = (c and 255) - b
            val d = 2 * dr * dr + 4 * dg * dg + db * db
            if (d < least) { least = d; best = i }
        }
        near[key] = best.toShort()
        return best
    }

    private fun lzw(data: ByteArray, out: Bytes) {
        out.byte(8)
        val block = ByteArray(255); var filled = 0
        fun put(b: Int) { block[filled++] = b.toByte(); if (filled == 255) { out.byte(255); out.bytes(block, 255); filled = 0 } }
        var bits = 0; var held = 0; var size = 9
        fun code(c: Int) { bits = bits or (c shl held); held += size; while (held >= 8) { put(bits and 255); bits = bits ushr 8; held -= 8 } }
        val table = IntArray(1 shl 14) { -1 }; val value = IntArray(1 shl 14)   // hash: (upsarg shl 8) or agla
        var next = 258
        code(256)
        var prefix = data[0].toInt() and 255
        for (i in 1 until data.size) {
            val k = data[i].toInt() and 255; val key = (prefix shl 8) or k
            var at = (key * 40503 ushr 4) and 0x3FFF
            while (table[at] != -1 && table[at] != key) at = (at + 1) and 0x3FFF
            if (table[at] == key) { prefix = value[at]; continue }
            code(prefix)
            if (next < 4096) { table[at] = key; value[at] = next; if (next == (1 shl size) && size < 12) size++; next++ }
            else { code(256); table.fill(-1); next = 258; size = 9 }
            prefix = k
        }
        code(prefix); code(257)
        if (held > 0) put(bits and 255)
        if (filled > 0) { out.byte(filled); out.bytes(block, filled) }
        out.byte(0)
    }

    private class Bytes {
        private var a = ByteArray(1 shl 12); private var n = 0
        private fun room(k: Int) { if (n + k > a.size) a = a.copyOf(maxOf(a.size * 2, n + k)) }
        fun byte(v: Int) { room(1); a[n++] = v.toByte() }
        fun short(v: Int) { byte(v); byte(v shr 8) }
        fun text(t: String) = t.forEach { byte(it.code) }
        fun bytes(b: ByteArray, k: Int) { room(k); b.copyInto(a, n, 0, k); n += k }
        fun take() = a.copyOf(n)
    }

    companion object {
        private val DITHER = intArrayOf(-8, 0, -6, 2, 4, -4, 6, -2, -5, 3, -7, 1, 7, -1, 5, -3)

        /** Namune ke pixel (ARGB) se zyada se zyada 255 rang. */
        fun palette(samples: IntArray): IntArray {
            if (samples.isEmpty()) return IntArray(255)
            class Box(val from: Int, val to: Int) {
                var channel = 0; var spread = 0
                init {
                    for (s in intArrayOf(16, 8, 0)) {
                        var lo = 255; var hi = 0
                        for (i in from until to) { val v = samples[i] shr s and 255; if (v < lo) lo = v; if (v > hi) hi = v }
                        if (hi - lo > spread) { spread = hi - lo; channel = s }
                    }
                }
            }
            val boxes = mutableListOf(Box(0, samples.size))
            while (boxes.size < 255) {
                val big = boxes.filter { it.spread > 0 && it.to - it.from > 1 }.maxByOrNull { it.spread.toLong() * (it.to - it.from) } ?: break
                val part = samples.copyOfRange(big.from, big.to).sortedBy { it shr big.channel and 255 }
                part.forEachIndexed { i, v -> samples[big.from + i] = v }
                val mid = (big.from + big.to) / 2
                boxes.remove(big); boxes += Box(big.from, mid); boxes += Box(mid, big.to)
            }
            return IntArray(255) { i ->
                val b = boxes.getOrNull(i) ?: return@IntArray 0
                val n = b.to - b.from
                fun mean(s: Int) = (b.from until b.to).sumOf { samples[it] shr s and 255 } / n
                (mean(16) shl 16) or (mean(8) shl 8) or mean(0)
            }
        }
    }
}
