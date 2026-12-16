package org.droidhubworld.videomaker.tools.autocut

/**
 * Awaaz ki taakat (RMS, har `windowSec` ki) se "yahan bol raha hai" ke tukde banata hai.
 * Whisper aane se pehle ka rasta: isse sirf lambi chuppi (DEAD) kati ja sakti hai; "um" / dohrav ke liye Whisper chahiye.
 */
object SpeechGate {
    private const val MIN_ABS = 0.008          // ~ -42 dBFS se halka kuch bhi bolna nahi maana jaata
    private const val MAX_THR = 0.02
    private const val JOIN_GAP = 0.15          // itni chhoti chuppi shabdon ke beech ki hai, kaatni nahi
    private const val MIN_SPEECH = 0.10         // isse chhota "tak" bolna nahi

    fun cues(rms: DoubleArray, windowSec: Double): List<Cue> {
        if (rms.isEmpty()) return emptyList()
        val sorted = rms.sortedArray()
        val noise = sorted[(sorted.size * 0.10).toInt().coerceAtMost(sorted.size - 1)]
        // chuppi ke shor se 4 guna, par 0.02 (-34 dBFS) se upar nahi: lagatar bolne wale video me bhi bolna pakda jaye
        val thr = maxOf(minOf(noise * 4.0, MAX_THR), MIN_ABS)
        val runs = ArrayList<DoubleArray>()
        var s = -1
        for (i in 0..rms.size) {
            val on = i < rms.size && rms[i] > thr
            if (on && s < 0) s = i
            if (!on && s >= 0) { runs += doubleArrayOf(s * windowSec, i * windowSec); s = -1 }
        }
        val joined = ArrayList<DoubleArray>()
        for (r in runs) {
            val last = joined.lastOrNull()
            if (last != null && r[0] - last[1] < JOIN_GAP) last[1] = r[1] else joined += r.copyOf()
        }
        return joined.filter { it[1] - it[0] >= MIN_SPEECH }.map { Cue(it[0], it[1], "…") }
    }
}
