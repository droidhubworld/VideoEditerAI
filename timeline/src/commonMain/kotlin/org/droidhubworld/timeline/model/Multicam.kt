package org.droidhubworld.timeline.model

import kotlin.math.*

/** Ek hi ghatna ke 2 se 4 camere: aawaz se milao, phir playhead par camera badlo. `Timeline.cams` = file -> pehli file se kitne second aage. */
object Multicam {
    const val MOST = 4
    private const val RATE = 8000   // `TimelineHost.pcm`

    /** Har `1/hz` second ki tezi me badlav (dheemi-tez recording barabar). */
    private fun shape(pcm: ByteArray, hz: Int): FloatArray {
        val n = RATE / hz; val out = FloatArray(pcm.size / 2 / n)
        var past = 0f
        for (i in out.indices) {
            var sum = 0.0
            for (k in 0 until n) { val at = (i * n + k) * 2; val v = ((pcm[at + 1].toInt() shl 8) or (pcm[at].toInt() and 255)).toDouble(); sum += v * v }
            val loud = ln(1 + sqrt(sum / n)).toFloat(); out[i] = max(0f, loud - past); past = loud
        }
        return out
    }

    private fun score(a: FloatArray, b: FloatArray, shift: Int): Double {
        val from = max(0, -shift); val to = min(a.size, b.size - shift)
        if (to - from < 20) return 0.0
        var ab = 0.0; var aa = 1e-9; var bb = 1e-9
        for (i in from until to) { val p = a[i]; val q = b[i + shift]; ab += p * q; aa += p * p; bb += q * q }
        return ab / sqrt(aa * bb) * min(1.0, (to - from) / (.25 * min(a.size, b.size)))
    }

    /** `b` me wahi aawaz `a` se kitne second baad hai; bharosa na ho to null. */
    fun offset(a: ByteArray, b: ByteArray): Double? {
        val x = shape(a, 20); val y = shape(b, 20)
        if (x.size < 20 || y.size < 20) return null
        var best = 0; var top = 0.0; var sum = 0.0; var square = 0.0; var n = 0
        for (s in -x.size + 20..y.size - 20) { val v = score(x, y, s); sum += v; square += v * v; n++; if (v > top) { top = v; best = s } }
        val mean = sum / n
        if (top < mean + 4 * sqrt(max(1e-9, square / n - mean * mean)) || top < .25) return null
        val p = shape(a, 200); val q = shape(b, 200)
        return (best * 10 - 12..best * 10 + 12).maxBy { score(p, q, it) } / 200.0
    }

    /** Pehli clip par poori patti; uski aawaz `sound` me (alag patti), camere bina aawaz. */
    fun build(t: Timeline, offsets: Map<String, Double>, sound: String): Timeline {
        val main = t.clips.firstOrNull() ?: return t
        val rest = t.clips.drop(1).filter { it.source !in offsets }
        return t.copy(clips = listOf(main.copy(volume = 0.0, transition = "")) + rest, cams = offsets,
            voices = if (sound.isEmpty()) t.voices else t.voices + Voice(sound, 0.0, main.duration, main.volume, total = main.duration))
    }

    /** `time` se agle cut tak camera `source`. */
    fun cut(t: Timeline, time: Double, source: String): Timeline {
        val to = t.cams[source] ?: return t
        val now = t.clips.getOrNull(TimelineModel.sceneAt(t, time)) ?: return t
        if (t.cams[now.source] == null || now.source == source) return t
        val next = if (TimelineModel.canSplit(t, time)) TimelineModel.split(t, time) else t
        val i = TimelineModel.sceneAt(next, time + .01); val c = next.clips[i]
        val from = t.cams[c.source] ?: return t
        return TimelineModel.update(next, i, c.copy(source = source, start = max(0.0, c.start - from + to), original = "", effects = "", remade = "", volume = 0.0, chroma = "", transition = ""))
    }
    fun camera(t: Timeline, time: Double) = t.clips.getOrNull(TimelineModel.sceneAt(t, time))?.source
}
