package org.droidhubworld.timeline.model

import kotlin.math.round

/** Text ke taiyar roop (Style ki upar wali qataar): rekha, dabba ya thos parchhai. Naap akshar ke hisaab se, isliye chhote-bade text par ek jaise. */
object TextReady {
    private class Wear(val ink: String, val edge: String = "", val plate: String = "", val drop: String = "", val thin: Boolean = false)
    private val ALL = listOf(
        Wear("#FFFFFF"),
        Wear("#FFFFFF", edge = "#000000"), Wear("#000000", edge = "#FFFFFF"), Wear("#6B3FA0", edge = "#FFFFFF"), Wear("#8BA896", edge = "#FFFFFF"), Wear("#F7DC3C", edge = "#000000"),
        Wear("#FFFFFF", edge = "#DE837F"), Wear("#B3D4F0", edge = "#000000"), Wear("#F8D5E3", edge = "#E95B90"), Wear("#C0EDF8", edge = "#5591E0"), Wear("#B9C94C", edge = "#3F5428"),
        Wear("#93B4C6", edge = "#3E4C66"), Wear("#FFFFFF", edge = "#D63336"), Wear("#8C4534", edge = "#FFFFFF"), Wear("#FFFFFF", edge = "#065A18"), Wear("#DFFDB0", edge = "#17331F"),
        Wear("#FFFFFF", plate = "#000000"), Wear("#000000", plate = "#FFFFFF"), Wear("#000000", plate = "#F7DC3C"), Wear("#FFFFFF", plate = "#A62733"), Wear("#FFFFFF", plate = "#065A18"),
        Wear("#FFFFFF", drop = "#5591E0"), Wear("#FFFFFF", drop = "#E95B90"), Wear("#F2B237", drop = "#A62733"), Wear("#FDF8CD", drop = "#DE837F"), Wear("#EB5F50", edge = "#FFFFFF", drop = "#4FC0F2", thin = true),
    )
    /** 0 = saada (halki chhaya ke saath). */
    val count = ALL.size
    fun edge(size: Int) = round(size * .075)

    fun dress(i: Int, t: TextItem): TextItem {
        val w = ALL[i]
        return t.copy(color = w.ink, look = t.style.copy(second = "", glow = null, glitch = false, art = "",
            stroke = if (w.edge.isEmpty()) null else TextStroke(w.edge, if (w.thin) round(t.size * .02) else edge(t.size)),
            shade = if (w.drop.isNotEmpty()) TextShade(w.drop, 0.0, round(t.size * .13), 40.0, 1.0) else if (i == 0) TextShade() else null,
            plate = if (w.plate.isEmpty()) null else TextPlate(w.plate, 1.0, round(t.size * .2), round(t.size * .28), tall = round(t.size * .1))).write())
    }
    /** Is text par abhi kaunsa roop hai; koi nahi = -1. */
    fun worn(t: TextItem) = (0 until count).firstOrNull { val d = dress(it, t); d.color == t.color && d.look == t.style.write() } ?: -1

    /** Text ke hisse jinka apna rang hai (`TextDesk.paint`). */
    const val TEXT = 0; const val EDGE = 1; const val PLATE = 2; const val SHADE = 3; const val GLOW = 4
    fun ink(t: TextItem, part: Int): String = t.style.let { l -> when (part) { TEXT -> if (l.second.isEmpty() && l.art.isEmpty()) hex(t.color) else ""; EDGE -> l.stroke?.color; PLATE -> l.plate?.color; SHADE -> l.shade?.color; else -> l.glow?.color }.orEmpty() }
    fun paint(t: TextItem, part: Int, hex: String): TextItem = (if (part == PLATE) t else plain(t)).let { t -> when (part) {
        TEXT -> t.copy(color = hex).styled { it.copy(second = "", art = "") }
        EDGE -> t.styled { it.copy(stroke = (it.stroke ?: TextStroke(width = edge(t.size))).copy(color = hex)) }
        PLATE -> t.styled { it.copy(plate = (it.plate ?: TextPlate(alpha = 1.0)).copy(color = hex)) }
        SHADE -> t.styled { it.copy(shade = (it.shade ?: TextShade()).copy(color = hex)) }
        else -> t.styled { it.copy(glow = (it.glow ?: TextGlow()).copy(color = hex)) }
    } }
    /** Rang, rekha ya chhaya haath se badli: Art hat jata hai (warna badlav dikhega hi nahi). */
    private fun plain(t: TextItem) = if (t.style.art.isEmpty()) t else t.styled { it.copy(art = "") }
    fun bare(t: TextItem, part: Int): TextItem = t.styled { when (part) { EDGE -> it.copy(stroke = null); PLATE -> it.copy(plate = null); SHADE -> it.copy(shade = null); GLOW -> it.copy(glow = null); else -> it } }
    private fun hex(c: String) = if (c.startsWith("#")) c else when (c) { "gold" -> ""; "red" -> "#FF4433"; else -> "#FFFFFF" }

    /** Das jagah ka kram: neeche, beech, upar, upar-baayen, neeche-baayen, upar-daayen, neeche-daayen, baayen, daayen. (x, y) = -1, 0, 1. */
    val SPOTS = listOf(0 to 1, 0 to 0, 0 to -1, -1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0)
    /** `w`, `h` = dabbe samet text ka naap, `wide`, `high` = frame (render px). Kinare se thoda andar. */
    fun spot(i: Int, w: Double, h: Double, wide: Double, high: Double): Pair<Double, Double> {
        val (sx, sy) = SPOTS[i]
        val x = maxOf(0.0, wide / 2 - wide * .05 - w / 2) * sx; val y = maxOf(0.0, high / 2 - high * .07 - h / 2) * sy
        return round((wide / 2 + x) / wide * 10000) / 10000 to round((high / 2 + y) / high * 10000) / 10000
    }
}
