package org.droidhubworld.videomaker.tools.autocut

import kotlin.math.max

/** Ek bolne wala tukda (Whisper ka segment, ya awaaz se bana). */
data class Cue(val start: Double, val end: Double, val text: String)

data class Cut(val kind: String, val start: Double, val end: Double, val why: String) {
    val length get() = end - start
}

/**
 * Tools/deadair.py ka Kotlin roop (wahi 3 cheezein): DEAD (lambi chuppi), FILLER (sirf "um", "so yeah"), REPEAT (wahi vakya dobara).
 * Ek farq: REPEAT ki tulna me Devanagari akshar bhi gine jaate hain (Python sirf a-z dekhta tha, isliye Hindi me repeat nahi pakadta tha).
 */
object DeadAir {
    private val FILLER_ONLY = Regex(
        """^[\s,.-]*((um+|uh+|er+|ah+|so|okay|ok|right|yeah|like|anyway|basically|actually|you know|i mean|let me see|hold on)[\s,.-]*)+$""",
        RegexOption.IGNORE_CASE)

    private fun isFiller(t: String) = FILLER_ONLY.matches(t)

    /** Chhote akshar, sirf aksharon aur khali jagah; shabdon ki suchi. */
    internal fun norm(t: String): List<String> =
        t.lowercase().replace(Regex("""[^\p{L}\p{M} ]"""), "").split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun r3(x: Double) = Math.round(x * 1000.0) / 1000.0

    /** `pad`: har chuppi ke dono taraf kitna ruka-sa (ठहराव) chhodna hai. Default floor/2 (Python jaisa); tight me 0.1s. */
    fun plan(cues: List<Cue>, floor: Double = 0.45, pad: Double = floor / 2): List<Cut> {
        val cuts = ArrayList<Cut>()
        for ((i, c) in cues.withIndex()) {
            if (isFiller(c.text)) cuts += Cut("FILLER", c.start, c.end, c.text.trim().take(48))
            if (i > 0) {
                val gap = c.start - cues[i - 1].end
                if (gap > floor) {
                    val keep = minOf(pad, gap / 2)
                    cuts += Cut("DEAD", r3(cues[i - 1].end + keep), r3(c.start - keep), "%.2fs gap".format(gap))
                }
            }
            // restart: pichhle asli bolne wale tukde se tulna (beech me "um" ho tab bhi)
            if (c.text.isNotBlank() && !isFiller(c.text)) {
                var j = i - 1
                while (j >= 0 && (isFiller(cues[j].text) || cues[j].text.isBlank())) j--
                if (j >= 0) {
                    val a = norm(cues[j].text).take(5); val b = norm(c.text).take(5)
                    if (a.size >= 3 && a == b) cuts += Cut("REPEAT", cues[j].start, cues[j].end, "restart of \"${a.joinToString(" ")}\"")
                }
            }
        }
        return cuts.filter { it.end > it.start }.sortedBy { it.start }
    }

    /** autocut.py: kaatne ke baad jo hissa bachta hai (start, end) ki suchi, `duration` video ki poori lambai. */
    fun keepRanges(cuts: List<Cut>, duration: Double): List<Pair<Double, Double>> {
        val keep = ArrayList<Pair<Double, Double>>(); var t = 0.0
        for (c in cuts.sortedBy { it.start }) {
            if (c.start > t + 0.02) keep += t to c.start
            t = max(t, c.end)
        }
        if (duration > t + 0.02) keep += t to duration
        return keep
    }
}
