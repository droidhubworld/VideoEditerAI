package org.droidhubworld.timeline.model

import org.droidhubworld.timeline.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.roundToInt

/** Do rang ka gradient. `angle`: 0° = baaye se daaye, 90° = upar se neeche. */
data class Gradient(val from: String, val to: String, val angle: Int = 45, val radial: Boolean = false)

/**
 * Background: clip jahan poori screen na bhare (crop, ghumav, khiskav) wahan peechhe kya dikhe. Poore project ka ek.
 * `Timeline.canvas`:
 *  "" kaala · "#RRGGBB" rang · "#RRGGBB*P" rang P% gehrai par (kaale ke upar) · "blur:P" usi clip ka dhundhla (chalta hua video)
 *  "grad:#A,#B,angle,l|r" · "img:<source>" apni tasveer · "img:<source>|fit,blur,bright" · "tex:<id>" bana-banaya texture
 *  "off:<upar me se koi>" band (chunav yaad rehta hai, dikhta kaala).
 * Purana "blur:1..3" ab bhi padhta hai (20 / 40 / 70 %).
 * reel.json me top-level `canvas`; Android (Media3), desktop (makereel.py) aur preview teeno yahi padhte hain.
 */
class CanvasBack(
    val color: String?, val blur: Int?, val image: String? = null, val gradient: Gradient? = null, val texture: String? = null,
    /** Chuna hua asli rang aur uski opacity (`color` me opacity lag chuki hoti hai). */
    val base: String? = color, val opacity: Int = 100,
    val fit: Boolean = false, val imageBlur: Int = 0, val brightness: Int = 100,
) {
    /** Dhundhle ki had: 0..1 (100 % = 1). */
    val amount get() = (blur ?: 0) / 100f

    /** Export se pehle ek tasveer banani padti hai? (gradient, texture, ya tasveer par badlav) */
    val baked get() = gradient != null || texture != null || (image != null && (fit || imageBlur > 0 || brightness != 100))

    companion object {
        val GRAYS = listOf("#FFFFFF", "#C8C8C8", "#8E8E8E", "#5A5A5A", "#222222", "#000000")
        val COLORS = GRAYS + listOf("#D32F2F", "#F57C00", "#FBC02D", "#2E7D32", "#00897B", "#1565C0", "#6A1B9A", "#D81B60", "#5D4037")
        val BLURS = listOf(10, 30, 50, 70, 100)
        val GRADIENTS = listOf(Gradient("#6A5ACD", "#FF8A5B"), Gradient("#05070D", "#16324F"), Gradient("#14466B", "#4FD8D2"),
            Gradient("#E3B341", "#26262B"), Gradient("#4B2FD6", "#C83CF0"), Gradient("#24493F", "#A5C296"))
        /** scripts/make_backgrounds.py ke banaye texture. */
        val TEXTURES = listOf("studio", "bokeh", "paper", "wave", "wood", "grid")
        /** Tasveer par sabse zyada dhundhla: frame ki chhoti bhuja ka itna hissa. */
        const val MAX_IMAGE_BLUR = 0.04f

        /** Apni tasveer: "img:<source>" (source ka naam wahi jo overlay ka hota hai). */
        fun image(source: String, fit: Boolean = false, blur: Int = 0, brightness: Int = 100) =
            "img:$source" + if (!fit && blur == 0 && brightness == 100) "" else "|${if (fit) 1 else 0},${blur.coerceIn(0, 100)},${brightness.coerceIn(0, 200)}"
        fun blur(percent: Int) = "blur:${percent.coerceIn(1, 100)}"
        fun color(hex: String, opacity: Int = 100) = if (opacity >= 100) hex else "$hex*${opacity.coerceIn(0, 100)}"
        fun gradient(g: Gradient) = "grad:${g.from},${g.to},${g.angle},${if (g.radial) "r" else "l"}"
        fun texture(id: String) = "tex:$id"

        fun on(value: String) = !value.startsWith("off:")
        fun switched(value: String, on: Boolean) = if (on) value.removePrefix("off:") else if (value.isEmpty() || !on(value)) value else "off:$value"

        private fun hex(s: String) = s.length == 7 && s[0] == '#' && s.drop(1).all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }

        /** null = kaala (kuch nahi chuna, ya band). */
        fun parse(value: String): CanvasBack? = when {
            hex(value) -> CanvasBack(value.uppercase(), null)
            value.startsWith("#") && value.length > 8 && value[7] == '*' && hex(value.take(7)) -> value.substring(8).toIntOrNull()?.coerceIn(0, 100)?.let { p ->
                val dim = "#" + listOf(1, 3, 5).joinToString("") { i -> (value.substring(i, i + 2).toInt(16) * p / 100.0).roundToInt().toString(16).padStart(2, '0') }.uppercase()
                CanvasBack(dim, null, base = value.take(7).uppercase(), opacity = p)
            }
            value.startsWith("grad:") -> value.drop(5).split(',').let { p ->
                if (p.size == 4 && hex(p[0]) && hex(p[1])) p[2].toIntOrNull()?.let { CanvasBack(null, null, gradient = Gradient(p[0].uppercase(), p[1].uppercase(), ((it % 360) + 360) % 360, p[3] == "r")) } else null
            }
            value.startsWith("tex:") -> value.drop(4).takeIf { it in TEXTURES }?.let { CanvasBack(null, null, texture = it) }
            value.startsWith("img:") && value.length > 4 -> {
                val body = value.drop(4)
                val extra = body.substringAfterLast('|', "").split(',').mapNotNull { it.toIntOrNull() }
                if (extra.size != 3) CanvasBack(null, null, body)
                else CanvasBack(null, null, body.substringBeforeLast('|'), fit = extra[0] == 1, imageBlur = extra[1].coerceIn(0, 100), brightness = extra[2].coerceIn(0, 200))
            }
            value.startsWith("blur") -> CanvasBack(null, value.substringAfter(':', "2").toIntOrNull()?.let { if (it in 1..3) intArrayOf(20, 40, 70)[it - 1] else it.coerceIn(1, 100) } ?: 40)
            else -> null
        }
    }
}

@OptIn(ExperimentalResourceApi::class)
suspend fun CanvasBack.Companion.textureBytes(id: String): ByteArray = Res.readBytes("files/backgrounds/$id.jpg")
