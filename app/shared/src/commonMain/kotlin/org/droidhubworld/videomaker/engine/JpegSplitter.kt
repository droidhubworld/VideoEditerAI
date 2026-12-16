package org.droidhubworld.videomaker.engine

/** Judi hui JPEG tasveeron (MJPEG) ko alag karta hai; tukde kahin se bhi kate hue aa sakte hain. */
class JpegSplitter {
    private var buf = ByteArray(64 * 1024)
    private var size = 0
    private var scanned = 0

    fun feed(chunk: ByteArray, length: Int = chunk.size): List<ByteArray> {
        if (size + length > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, size + length))
        chunk.copyInto(buf, size, 0, length)
        size += length
        val out = mutableListOf<ByteArray>()
        var start = 0
        var i = maxOf(scanned, 1)
        while (i < size) {
            // FF D9 = tasveer khatam (data ke andar FF ke baad hamesha 00 hota hai)
            if (buf[i] == 0xD9.toByte() && buf[i - 1] == 0xFF.toByte()) { out += buf.copyOfRange(start, i + 1); start = i + 1 }
            i++
        }
        if (start > 0) { buf.copyInto(buf, 0, start, size); size -= start }
        scanned = size
        return out
    }
}
