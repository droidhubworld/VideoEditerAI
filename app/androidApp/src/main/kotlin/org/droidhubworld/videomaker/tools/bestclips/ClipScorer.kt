package org.droidhubworld.videomaker.tools.bestclips

import org.droidhubworld.videomaker.i18n.tr
import kotlin.math.*

/** Ek video ke har namoone (5 per second) ke ank: halchal, tez-pan, roshni, rang, awaaz (dB). */
class VideoStats(val motion: DoubleArray, val sharp: DoubleArray, val bright: DoubleArray, val sat: DoubleArray, val loud: DoubleArray) {
    val frames: Int get() = motion.size
}

/** `frame(gray 96x96, sat)` se VideoStats: poori video yaad me rakhne ki zaroorat nahi. */
class StatsBuilder(private val side: Int = SIDE) {
    private val motion = ArrayList<Double>(); private val sharp = ArrayList<Double>(); private val bright = ArrayList<Double>(); private val sat = ArrayList<Double>()
    private var prev: FloatArray? = null

    fun add(gray: FloatArray, saturation: Double) {
        var sum = 0.0; var diff = 0.0; val p = prev
        for (i in gray.indices) { sum += gray[i]; if (p != null) diff += abs(gray[i] - p[i]) }
        var ls = 0.0; var ls2 = 0.0
        for (y in 1 until side - 1) for (x in 1 until side - 1) {
            val i = y * side + x
            val l = abs(gray[i - side] + gray[i + side] + gray[i - 1] + gray[i + 1] - 4 * gray[i]).toDouble()
            ls += l; ls2 += l * l
        }
        val n = ((side - 2) * (side - 2)).toDouble()
        motion += if (p == null) 0.0 else diff / gray.size
        sharp += maxOf(0.0, ls2 / n - (ls / n) * (ls / n)); bright += sum / gray.size; sat += saturation
        prev = gray.copyOf()
    }

    /** `rms` = har 0.2s ki awaaz (-1..1 paimana); null = awaaz hi nahi. */
    fun build(rms: DoubleArray?): VideoStats {
        val loud = DoubleArray(motion.size) { i -> val r = rms?.getOrNull(i) ?: return@DoubleArray 0.0; val a = r * 32768.0; 20 * log10(sqrt(a * a + 1)) }
        return VideoStats(motion.toDoubleArray(), sharp.toDoubleArray(), bright.toDoubleArray(), sat.toDoubleArray(), loud)
    }

    companion object { const val SIDE = 96; const val FPS = 5 }
}

data class Pick(val score: Double, val video: String, val start: Double)

/** Har video ka haal (report ke liye). */
data class VideoNote(val video: String, val seconds: Double, val used: Boolean, val why: String)

/** bestclips.py ka score aur chunav, jyon ka tyon. */
object ClipScorer {
    private fun mean(a: DoubleArray) = if (a.isEmpty()) 0.0 else a.sum() / a.size
    private fun std(a: DoubleArray): Double { val m = mean(a); return sqrt(a.sumOf { (it - m) * (it - m) } / maxOf(1, a.size)) }
    private fun z(a: DoubleArray): DoubleArray { val m = mean(a); val s = std(a); return DoubleArray(a.size) { if (s > 1e-6) (a[it] - m) / s else 0.0 } }

    /** (har namoone ka score, kahan scene badla) */
    fun score(v: VideoStats): Pair<DoubleArray, BooleanArray> {
        val n = v.frames
        val zm = z(v.motion); val zs = z(DoubleArray(n) { ln(1 + v.sharp[it]) })
        val rise = DoubleArray(n) { if (it == 0) 0.0 else maxOf(0.0, v.loud[it] - v.loud[it - 1]) }
        val zr = z(rise); val zc = z(v.sat)
        val cutAt = mean(v.motion) + 4 * std(v.motion) + 8
        val cut = BooleanArray(n) { v.motion[it] > cutAt }
        val s = DoubleArray(n) { i ->
            val expo = -maxOf(0.0, abs(v.bright[i] - 125) - 70) / 20            // bahut andhera / jala hua
            val shake = -maxOf(0.0, zm[i] - 2.5)                                // hilta phone
            val blur = -2.0 * maxOf(0.0, -zs[i] - 0.3)                          // dhundhla: bahut neeche
            blur + 0.35 * zm[i].coerceIn(-2.0, 2.0) + 0.30 * zs[i] + 0.15 * zr[i] + 0.10 * zc[i] + 0.10 * expo + 0.5 * shake
        }
        return s to cut
    }

    /** `videos` me stats null = padha nahi gaya. Har kaam ki video ko kam se kam ek jagah milti hai. */
    fun best(videos: List<Pair<String, VideoStats?>>, clipLen: Double, top: Int): Pair<List<Pick>, List<VideoNote>> {
        val win = maxOf(1, (clipLen * StatsBuilder.FPS).toInt())
        val cands = mutableListOf<Pick>(); val notes = mutableListOf<VideoNote>()
        for ((path, st) in videos) {
            if (st == null) { notes += VideoNote(path, 0.0, false, tr("could not read the file", "फ़ाइल पढ़ नहीं पाया", "file पढ़ नहीं पाया")); continue }
            val secs = st.frames.toDouble() / StatsBuilder.FPS
            if (st.frames < win + 8) { notes += VideoNote(path, secs, false, tr("too short (%.1fs)", "बहुत छोटा (%.1fs)", "बहुत छोटा (%.1fs)").format(secs)); continue }
            val (s, cut) = score(st)
            val c = DoubleArray(st.frames - win + 1) { i ->
                var sum = 0.0; var crosses = false
                for (k in i until i + win) { sum += s[k]; if (cut[k]) crosses = true }
                sum / win - if (crosses) 1.5 else 0.0                           // scene badalne ke paar nahi
            }
            val mine = (3 until c.size - 3).map { Pick(c[it], path, it.toDouble() / StatsBuilder.FPS) }   // pehle/aakhri 0.6s chhodo
            cands += mine
            val best = mine.maxOfOrNull { it.score }
            notes += VideoNote(path, secs, best != null, if (best == null) tr("too short", "बहुत छोटा", "बहुत छोटा") else if (best < -0.8) tr("mostly blurry/dark/shaky", "ज़्यादातर धुंधला/अँधेरा/हिलता", "ज़्यादातर धुंधला/अँधेरा/हिलता") else "")
        }
        val sorted = cands.sortedByDescending { it.score }
        val perVideo = maxOf(2, ceil(top.toDouble() / maxOf(1, videos.size) * 1.6).toInt())
        val firsts = LinkedHashMap<String, Pick>()
        for (p in sorted) if (p.video !in firsts) firsts[p.video] = p
        val chosen = firsts.values.sortedByDescending { it.score }.toMutableList()
        val used = chosen.associate { it.video to 1 }.toMutableMap()
        for (p in sorted) {
            if (chosen.size >= maxOf(top, firsts.size)) break
            if ((used[p.video] ?: 0) >= perVideo || chosen.any { it.video == p.video && abs(p.start - it.start) < clipLen + 0.5 }) continue
            chosen += p; used[p.video] = (used[p.video] ?: 0) + 1
        }
        return chosen to notes
    }

    /** Cards ke liye kram: pehle har video ka sabse achha pal (achhi video pehle), phir baaki score se. */
    fun forCards(picks: List<Pick>): List<Pick> {
        val seen = HashSet<String>(); val first = mutableListOf<Pick>(); val rest = mutableListOf<Pick>()
        for (p in picks.sortedByDescending { it.score }) if (seen.add(p.video)) first += p else rest += p
        return first + rest
    }
}
