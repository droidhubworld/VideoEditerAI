package org.droidhubworld.videomaker.tools.autocut

/** Chunk-dar seedha (linear) resample: kisi bhi sample rate se 16 kHz (Whisper ki zaroorat). Chunks ke beech sahi jodta hai. */
class Resampler(private val inRate: Int, private val outRate: Int = 16000) {
    private val step = inRate.toDouble() / outRate
    private var pos = 0.0           // agle output sample ki jagah, current chunk ke hisaab se
    private var prev = 0f; private var hasPrev = false

    /** `n` mono samples do, naye output samples `out` me jodta hai. */
    fun feed(input: FloatArray, n: Int, out: MutableList<Float>) {
        if (n == 0) return
        if (inRate == outRate) { for (i in 0 until n) out += input[i]; return }
        // virtual array: [prev] + input; pos -1 .. n-1
        while (true) {
            val i = Math.floor(pos).toInt()
            if (i + 1 >= n) break
            val a = if (i < 0) prev else input[i]; val b = input[i + 1]
            val fr = (pos - i).toFloat()
            out += a + (b - a) * fr
            pos += step
        }
        pos -= n; prev = input[n - 1]; hasPrev = true
    }
}
