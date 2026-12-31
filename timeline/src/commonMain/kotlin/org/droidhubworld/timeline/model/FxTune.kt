package org.droidhubworld.timeline.model

import kotlin.math.*

/** Patti ke effect ke apne slider. Maan -1..1 (`Fx.adjust` me, rang wali patti ke maan se alag naam), 0 = jaisa bana hai. makereel.py ka `fx_tune` yahi hisaab maanta hai. */
object FxTune {
    const val SPEED = "fxSpeed"; const val GLOW = "fxGlow"; const val TURN = "fxTurn"; const val SIZE = "fxSize"
    val KEYS = listOf(SPEED, GLOW, TURN, SIZE)
    /** Is effect par kaun se: Speed har chalne wale par, baaki jahan shader maanta hai. */
    fun of(id: String): List<String> = if (id.startsWith(FxTrack.LOOK)) emptyList() else listOfNotNull(SPEED.takeIf { Effects.moves(id) || Pro.has(id) }) + when (id) { "wall3d" -> listOf(GLOW, TURN, SIZE); "camcorder", "sparklegrain" -> listOf(SIZE); else -> emptyList() }
    /** Kitna tez: 1/4 se 4 guna. */
    fun speed(f: Fx) = 4.0.pow((f.adjust[SPEED] ?: 0.0).coerceIn(-1.0, 1.0))
    /** Shader ke liye (`uRow0`): chamak 0..1, ghumav -1..1, naap kitna badla (-0.5..1). null = sab waise hi. */
    fun row(f: Fx): FloatArray? { val g = (f.adjust[GLOW] ?: 0.0).coerceIn(0.0, 1.0); val t = (f.adjust[TURN] ?: 0.0).coerceIn(-1.0, 1.0); val s = 2.0.pow((f.adjust[SIZE] ?: 0.0).coerceIn(-1.0, 1.0)) - 1
        return if (g == 0.0 && t == 0.0 && s == 0.0) null else FloatArray(12).also { it[0] = g.toFloat(); it[1] = t.toFloat(); it[2] = s.toFloat() } }
}

/** Effect, filter ya Adjust ki patti samay ke saath kitni lage: "samay,kitna;..." (samay patti ke shuru se, kitna 0..1). Khali = poori patti par ek sa. */
object FxKeys {
    const val NEAR = .1
    private fun r(v: Double) = round(v * 1000) / 1000
    fun parse(s: String): List<Pair<Double, Double>> = if (s.isEmpty()) emptyList() else s.split(';').mapNotNull { x -> val p = x.split(',').mapNotNull(String::toDoubleOrNull); if (p.size == 2) p[0] to p[1].coerceIn(0.0, 1.0) else null }.sortedBy { it.first }
    fun write(l: List<Pair<Double, Double>>) = l.sortedBy { it.first }.joinToString(";") { "${r(it.first)},${r(it.second)}" }
    /** Beech me seedhi chaal; pehle aur aakhri ke bahar wahi maan. */
    fun value(l: List<Pair<Double, Double>>, t: Double): Double { if (l.isEmpty()) return 1.0; if (t <= l[0].first) return l[0].second
        val i = l.indexOfLast { it.first <= t }; val a = l[i]; val b = l.getOrNull(i + 1) ?: return a.second; return a.second + (b.second - a.second) * (t - a.first) / (b.first - a.first) }
    fun at(f: Fx, local: Double) = value(parse(f.keys), local)
    fun near(f: Fx, local: Double) = parse(f.keys).firstOrNull { abs(it.first - local) <= NEAR / 2 + 1e-6 }
    fun put(f: Fx, local: Double, v: Double): Fx { val t = near(f, local)?.first ?: local.coerceIn(0.0, f.duration); return f.copy(keys = write(parse(f.keys).filter { it.first != t } + (t to v.coerceIn(0.0, 1.0)))) }
    fun drop(f: Fx, local: Double): Fx = near(f, local)?.let { k -> f.copy(keys = write(parse(f.keys) - k)) } ?: f
    /** Patti ka shuru `by` second aage khisak gaya (baayan kinara, do tukde): wahi jagah wahi maan. */
    fun shift(keys: String, by: Double): String { val l = parse(keys); if (l.isEmpty() || by == 0.0) return keys; val at = value(l, by); val rest = l.filter { it.first > by + 1e-6 }.map { it.first - by to it.second }; return write(listOf(0.0 to at) + rest) }
}
