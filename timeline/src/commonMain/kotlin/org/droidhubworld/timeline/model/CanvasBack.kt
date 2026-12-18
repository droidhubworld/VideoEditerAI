package org.droidhubworld.timeline.model

/**
 * Canvas: clip jahan poori screen na bhare (crop, ghumav, khiskav) wahan peechhe kya dikhe. Poore project ka ek.
 * `Timeline.canvas`: "" = kaala, "#RRGGBB" = rang, "blur:P" (P = 1..100 pratishat) = usi clip ka dhundhla (chalta hua video).
 * Purana "blur:1..3" ab bhi padhta hai (20 / 40 / 70 %).
 * reel.json me top-level `canvas`; Android (Media3), desktop (makereel.py) aur preview teeno yahi padhte hain.
 */
class CanvasBack(val color: String?, val blur: Int?, val image: String? = null) {
    /** Dhundhle ki had: 0..1 (100 % = 1). */
    val amount get() = (blur ?: 0) / 100f

    companion object {
        val GRAYS = listOf("#FFFFFF", "#C8C8C8", "#8E8E8E", "#5A5A5A", "#222222", "#000000")
        val COLORS = GRAYS + listOf("#D32F2F", "#F57C00", "#FBC02D", "#2E7D32", "#00897B", "#1565C0", "#6A1B9A", "#D81B60", "#5D4037")
        val BLURS = listOf(10, 30, 50, 70, 100)
        /** Apni tasveer: "img:<source>" (source ka naam wahi jo overlay ka hota hai). */
        fun image(source: String) = "img:$source"
        fun blur(percent: Int) = "blur:${percent.coerceIn(1, 100)}"

        /** null = kaala (kuch nahi chuna). */
        fun parse(value: String): CanvasBack? = when {
            value.length == 7 && value[0] == '#' && value.drop(1).all { it.isDigit() || it.lowercaseChar() in 'a'..'f' } -> CanvasBack(value.uppercase(), null)
            value.startsWith("img:") && value.length > 4 -> CanvasBack(null, null, value.drop(4))
            value.startsWith("blur") -> CanvasBack(null, value.substringAfter(':', "2").toIntOrNull()?.let { if (it in 1..3) intArrayOf(20, 40, 70)[it - 1] else it.coerceIn(1, 100) } ?: 40)
            else -> null
        }
    }
}
