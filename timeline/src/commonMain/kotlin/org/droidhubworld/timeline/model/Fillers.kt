package org.droidhubworld.timeline.model

import kotlin.math.sqrt

/** "umm", "aa..." jaise bharti ke shabd: caption ki lines se dhoondho, aawaz ki khamoshi tak kinare milao, phir timeline se kaato. */
object Fillers {
    class Hit(val from: Double, val to: Double, val word: String)

    private val exact = setOf("um", "uh", "er", "erm", "ah", "eh", "hm", "mhm", "uhh", "uhm", "umm", "aah", "aaa", "अं", "अँ", "अम", "अम्म", "उम", "उम्म", "हम्म", "हम्", "ऊँ", "उह", "अह", "आं", "एं", "एर")
    // "हम" (hum) asli shabd hai, "हम्म" nahi
    // "ummm", "uhhh", "hmmm", "अम्म्म" ... kitna bhi lamba
    private val drawn = Regex("""u+m+|u+h+m*|e+r+m+|a+h+m*|h+m+|m+h*m+|अ+म(्म)*्?|उ+म(्म)*्?|ह(्म)+्?|हम(्म)+्?|अ+[ंँ]+""")
    private val marks = Regex("""[^\p{L}\p{M}]+""")

    fun isFiller(word: String) = word.lowercase().replace(marks, "").let { it.isNotEmpty() && (it in exact || drawn.matches(it)) }

    /** Lines me har filler; saath-saath wale ek. */
    fun find(lines: List<Caption>): List<Hit> = lines.flatMap { c ->
        val words = Captions.words(c.text); val times = Captions.timed(c)
        val out = mutableListOf<Hit>()
        var i = 0
        while (i < words.size) {
            if (!isFiller(words[i])) { i++; continue }
            val first = i
            while (i + 1 < words.size && isFiller(words[i + 1])) i++
            out += Hit(times[first].first, times[i].second, words.subList(first, i + 1).joinToString(" "))
            i++
        }
        out
    }

    /**
     * Shabd ka samay line me baant kar nikala andaaza hai: dono kinare paas (`reach` second) ki sabse shaant jagah par le jao.
     * `loud` = har `step` second ki aawaz, `began` se shuru.
     */
    fun settle(hit: Hit, loud: FloatArray, step: Double, began: Double, reach: Double = .18): Hit {
        fun quiet(at: Double, low: Double, high: Double): Double {
            val a = ((maxOf(at - reach, low) - began) / step).toInt().coerceAtLeast(0); val b = ((minOf(at + reach, high) - began) / step).toInt().coerceAtMost(loud.lastIndex)
            if (b <= a) return at
            // barabar shaant me se paas wali
            val best = (a..b).minByOrNull { loud[it] + .02f * kotlin.math.abs(began + it * step - at).toFloat() } ?: return at
            return began + (best + .5) * step
        }
        val mid = (hit.from + hit.to) / 2
        val from = quiet(hit.from, 0.0, mid); val to = quiet(hit.to, mid, Double.MAX_VALUE)
        return if (to - from < .08) hit else Hit(from, to, hit.word)
    }

    /** 16-bit mono pcm -> har `size` namoone ki aawaz (0..1). */
    fun loudness(pcm: ByteArray, size: Int): FloatArray = FloatArray(pcm.size / 2 / size) { k ->
        var sum = 0.0
        for (i in k * size until (k + 1) * size) { val v = ((pcm[i * 2 + 1].toInt() shl 8) or (pcm[i * 2].toInt() and 255)) / 32768.0; sum += v * v }
        sqrt(sum / size).toFloat()
    }

    /** Line me se filler shabd hatao; khali line hat jaye. */
    fun clean(lines: List<Caption>) = lines.mapNotNull { c -> Captions.words(c.text).filterNot(::isFiller).joinToString(" ").takeIf { it.isNotBlank() }?.let { c.copy(text = it) } }

    /** Saare tukde kaato (peechhe se, taaki aage ke samay na badlein) aur unke shabd captions se hatao. (nayi timeline, kitne kate). */
    fun cut(t: Timeline, hits: List<Hit>): Pair<Timeline, Int> {
        var now = t; var done = 0
        for (h in hits.sortedByDescending { it.from }) {
            val next = TimelineModel.snip(now, h.from, h.to) ?: continue
            now = next.copy(captions = next.captions.flatMap { c -> if (c.start <= h.from + .05 && c.end >= h.from - .05) clean(listOf(c)) else listOf(c) }); done++
        }
        return now to done
    }
}
