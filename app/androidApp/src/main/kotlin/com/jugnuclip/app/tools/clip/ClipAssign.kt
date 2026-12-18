package com.jugnuclip.app.tools.clip

/** Ek card ke liye chuna gaya pal: kaun si video, kahan se, kitna mel (cosine). */
data class ClipChoice(val video: String, val start: Double, val similarity: Double)

/**
 * clipmatch.py ka chunav jyon ka tyon: `sim[card][candidate]`, `quality` 0.03 ke wazan se (barabari me achha pal),
 * lalchi tareeke se har card ko sabse achha pal, ek pal do baar nahi; fir `ensureAll`: har video kam se kam ek card me.
 */
object ClipAssign {
    fun assign(sim: Array<DoubleArray>, quality: DoubleArray, videos: List<String>, starts: DoubleArray, ensureAll: Boolean = true): List<ClipChoice?> {
        val cards = sim.size; val cands = quality.size
        if (cards == 0 || cands == 0) return List(cards) { null }
        val lo = quality.min(); val hi = quality.max()
        val bonus = DoubleArray(cands) { 0.03 * (quality[it] - lo) / (hi - lo + 1e-6) }
        data class T(val s: Double, val i: Int, val j: Int)
        val order = ArrayList<T>(cards * cands)
        for (i in 0 until cards) for (j in 0 until cands) order += T(sim[i][j] + bonus[j], i, j)
        order.sortWith(compareByDescending<T> { it.s }.thenByDescending { it.i }.thenByDescending { it.j })
        val pick = HashMap<Int, Int>(); val usedCand = HashSet<Int>()
        for (t in order) {
            if (t.i in pick || t.j in usedCand) continue
            pick[t.i] = t.j; usedCand += t.j
            if (pick.size == cards) break
        }
        val res = MutableList(cards) { i -> pick[i]?.let { j -> ClipChoice(videos[j], starts[j], sim[i][j]) } }
        if (ensureAll) {
            val all = videos.distinct()
            repeat(all.size) {
                val count = res.filterNotNull().groupingBy { it.video }.eachCount()
                val missing = all.filter { (count[it] ?: 0) == 0 }
                if (missing.isEmpty()) return@repeat
                var best: Triple<Double, Int, Int>? = null
                for (v in missing) {
                    val js = videos.indices.filter { videos[it] == v }
                    for (i in res.indices) {
                        val r = res[i]
                        if (r != null && (count[r.video] ?: 0) < 2) continue   // sirf us video ke card jo do+ baar aayi
                        for (j in js) {
                            val loss = (r?.similarity ?: 0.0) - sim[i][j]
                            if (best == null || loss < best.first) best = Triple(loss, i, j)
                        }
                    }
                }
                val b = best ?: return res
                res[b.second] = ClipChoice(videos[b.third], starts[b.third], sim[b.second][b.third])
            }
        }
        return res
    }
}
