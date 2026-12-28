package org.droidhubworld.timeline.model

import kotlin.math.abs

/**
 * Velocity: ek dabane par speed ka utaar-chadhav aur usi taal par jhatke (zoom, chamak...). Alag se kuchh nahi banta: speed = clip ki `curve`,
 * jhatke = Effects ki patti ke chhote tukde (`HIT` second), isliye preview aur dono export apne aap ek jaise, aur user har jhatka khud khiska / hata sakta hai.
 */
object Velocity {
    /** `hits`: video ke kis hisse (0..1) par kaunse effect. */
    class Kind(val id: String, val points: List<SpeedCurve.Point>, val hits: List<Pair<Double, List<String>>>, val strength: Double = 1.0) { val curve = SpeedCurve.custom(points) }

    /** Ek jhatke ki lambai: beat wale effect isme theek ek baar chalte hain. */
    const val HIT = .48
    private fun kind(id: String, points: List<Pair<Double, Double>>, vararg hits: Pair<Double, List<String>>, strength: Double = 1.0) = Kind(id, points.map { SpeedCurve.Point(it.first, it.second) }, hits.toList(), strength)

    /** Kram = `Prop.VELOCITY_NAMES`. Jhatka wahan jahan tez se dheema hota hai. */
    val KINDS = listOf(
        kind("flashhit", listOf(0.0 to 2.0, .3 to 4.0, .42 to .4, .7 to .5, 1.0 to 2.0), .38 to listOf("whiteflash", "zoombeat")),
        kind("zoomhit", listOf(0.0 to 3.0, .2 to .5, .4 to 3.5, .6 to .5, .8 to 3.5, 1.0 to .6), .16 to listOf("zoombeat"), .56 to listOf("zoombeat")),
        kind("beatpulse", listOf(0.0 to .5, .12 to 3.0, .25 to .5, .37 to 3.0, .5 to .5, .62 to 3.0, .75 to .5, .87 to 3.0, 1.0 to .5),
            .2 to listOf("zoombeat", "chromatic"), .45 to listOf("zoombeat", "chromatic"), .7 to listOf("zoombeat", "chromatic")),
        kind("shakedrop", listOf(0.0 to .6, .35 to .6, .5 to 5.0, .62 to .4, 1.0 to 1.0), .56 to listOf("quake", "whiteflash")),
        kind("darkcut", listOf(0.0 to 3.5, .25 to 3.5, .38 to .5, .68 to .5, .8 to 3.0, 1.0 to 1.0), .33 to listOf("blackflash", "zoombeat"), .74 to listOf("blackflash")),
        kind("slowglow", listOf(0.0 to 1.5, .3 to 2.5, .42 to .25, .6 to .25, .75 to 1.5, 1.0 to 1.5), .38 to listOf("whiteflash"), strength = .6),
        kind("strobedrop", listOf(0.0 to 1.0, .45 to 1.0, .6 to 6.0, .72 to .5, 1.0 to .5), .5 to listOf("strobe"), .68 to listOf("zoombeat")),
        kind("coloursplit", listOf(0.0 to 2.5, .18 to .5, .5 to .6, .62 to 4.0, .74 to .5, 1.0 to 1.0), .14 to listOf("chromatic"), .7 to listOf("chromatic", "zoombeat")),
    )

    fun of(curve: String): Kind? = if (curve.isEmpty()) null else curve.substringBefore('@').let { c -> KINDS.firstOrNull { it.curve == c } }

    /** Clip ke jhatke, timeline ke samay me. Ant ke itna paas ho ki dikhe hi na, to wo nahi. */
    fun hits(clip: Clip, start: Double): List<Fx> = of(clip.curve)?.let { k ->
        k.hits.flatMap { (u, ids) ->
            val at = round3(SpeedCurve.time(clip.curve, u) * clip.duration); val long = minOf(HIT, round3(clip.duration - at))
            if (long < .1) emptyList() else ids.map { Fx(it, round3(start + at), long, k.strength) }
        }
    }.orEmpty()

    /** Ye tukda is clip ka jhatka hai? User ne samay badla ho (khiskaya, lamba kiya) to uska apna ho gaya. */
    private fun owns(clip: Clip, start: Double, f: Fx) = hits(clip, start).any { it.id == f.id && abs(it.start - f.start) < .06 && abs(it.duration - f.duration) < .01 }

    /** `clips` jahan-jahan `on`, unke jhatke hatao. */
    fun clear(t: Timeline, on: (Int) -> Boolean = { true }): Timeline {
        if (t.fx.isEmpty()) return t
        val at = TimelineModel.starts(t)
        return t.copy(fx = t.fx.filterNot { f -> t.clips.indices.any { on(it) && owns(t.clips[it], at[it], f) } })
    }

    /** `before` ki clips badal kar `after` bani (ginti wahi): badli hui clip ke purane jhatke hatao aur naye rakho; baaki clip ke apni clip ke saath khiskao. */
    fun carry(before: Timeline, after: Timeline): Timeline {
        if (before.clips.size != after.clips.size) return after
        val old = TimelineModel.starts(before); val new = TimelineModel.starts(after)
        fun changed(k: Int) = before.clips[k].let { a -> after.clips[k].let { b -> a.curve != b.curve || abs(a.duration - b.duration) > 1e-6 } }
        val kept = after.fx.mapNotNull { f ->
            val k = before.clips.indices.firstOrNull { owns(before.clips[it], old[it], f) } ?: return@mapNotNull f
            if (changed(k)) null else f.copy(start = round3(f.start + new[k] - old[k]))
        }
        return after.copy(fx = kept + after.clips.indices.filter(::changed).flatMap { hits(after.clips[it], new[it]) })
    }

    private fun round3(v: Double) = kotlin.math.round(v * 1000) / 1000
}
