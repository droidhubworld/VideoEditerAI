package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

/** Akshar ke bahar ki rekha; `width` render ke pixel me. */
data class TextStroke(val color: String = "#000000", val width: Double = 8.0)
/** `angle` 0 = daayen, 90 = neeche. */
data class TextShade(val color: String = "#000000", val blur: Double = 18.0, val far: Double = 6.0, val angle: Double = 90.0, val alpha: Double = 0.8)
/** `kind`: "" = saada dabba, warna `PlateShape.KINDS` me se. */
data class TextPlate(val color: String = "#000000", val alpha: Double = 0.6, val round: Double = 16.0, val pad: Double = 24.0, val kind: String = "")
data class TextGlow(val color: String = "#35E6FF", val size: Double = 40.0)

/**
 * Desktop ke Text Inspector ka roop, `TextItem.look` me ek string ki tarah: "k=v;k=v", sirf wahi jo default se alag ho; "" = purana seedha roop.
 * Teen jagah yahi ganit: preview (`TextCard`), Tools/textanim/card.html, Android ka `CardRenderer`.
 * Naap render ke pixel me (chaudai 1080 ya 1920); `x`,`y` = beech ka bindu, frame ke hisse me; null = clip ke baaki text ke saath kataar me.
 */
data class TextLook(
    val font: String = "", val bold: Boolean = true, val italic: Boolean = false, val underline: Boolean = false, val caps: Boolean = false,
    /** -1 baayen, 0 beech, 1 daayen, 2 justify (kai line ho to). */
    val align: Int = 0,
    /** Neeche ka rang (gradient); "" = ek hi rang. */
    val second: String = "", val opacity: Double = 1.0,
    val stroke: TextStroke? = null, val shade: TextShade? = TextShade(), val plate: TextPlate? = null, val glow: TextGlow? = null,
    val x: Double? = null, val y: Double? = null, val turn: Double = 0.0,
    /** 0 = us animation ka apna samay. */
    val inSeconds: Double = 0.0, val out: String = "", val outSeconds: Double = 0.0, val loop: String = "",
    /** Clip ke andar kab se kab tak; 0 = shuru / ant. */
    val from: Double = 0.0, val till: Double = 0.0,
    /** Mudav, degree: + = beech upar, - = beech neeche. */
    val arc: Double = 0.0,
    /** Peechhe laal aur neeli khiski parchhai. */
    val glitch: Boolean = false,
    /** Overlay ke peechhe (jaise kate hue insaan ke peechhe likha); warna text sab overlay ke upar. */
    val under: Boolean = false,
) {
    val placed get() = x != null && y != null

    fun write(): String {
        val d = TextLook()
        val out_ = mutableListOf<String>()
        fun put(k: String, v: String, on: Boolean) { if (on) out_ += "$k=$v" }
        put("f", font, font.isNotEmpty()); put("b", "0", !bold); put("i", "1", italic); put("u", "1", underline); put("c", "1", caps); put("a", "$align", align != 0)
        put("g", second, second.isNotEmpty()); put("o", r(opacity), opacity != 1.0)
        put("s", stroke?.let { "${it.color}:${r(it.width)}" }.orEmpty(), stroke != null)
        put("d", shade?.let { "${it.color}:${r(it.blur)}:${r(it.far)}:${r(it.angle)}:${r(it.alpha)}" } ?: "0", shade != d.shade)
        put("x", plate?.let { "${it.color}:${r(it.alpha)}:${r(it.round)}:${r(it.pad)}${if (it.kind.isEmpty()) "" else ":" + it.kind}" }.orEmpty(), plate != null)
        put("w", glow?.let { "${it.color}:${r(it.size)}" }.orEmpty(), glow != null)
        put("p", "${r(x ?: 0.5)}:${r(y ?: 0.5)}", placed); put("r", r(turn), turn != 0.0)
        put("n", r(inSeconds), inSeconds > 0); put("e", out, out.isNotEmpty()); put("m", r(outSeconds), outSeconds > 0); put("l", loop, loop.isNotEmpty())
        put("t", "${r(from)}:${r(till)}", from > 0 || till > 0)
        put("k", r(arc), arc != 0.0); put("h", "1", glitch); put("z", "1", under)
        return out_.joinToString(";")
    }

    companion object {
        val FONTS = listOf("", "serif", "mono", "script") + Fonts.IDS
        private fun r(v: Double): String { val n = round(v * 10000) / 10000 + 0.0; return if (n == round(n)) "${n.toLong()}" else "$n" }

        fun parse(text: String): TextLook {
            if (text.isEmpty()) return TextLook()
            val m = text.split(';').associate { it.substringBefore('=') to it.substringAfter('=', "") }
            fun n(k: String, i: Int = 0) = m[k]?.split(':')?.getOrNull(i)?.toDoubleOrNull()
            fun c(k: String) = m[k]?.substringBefore(':')?.takeIf { it.length == 7 && it[0] == '#' && it.drop(1).toLongOrNull(16) != null }
            return TextLook(
                m["f"].orEmpty(), m["b"] != "0", m["i"] == "1", m["u"] == "1", m["c"] == "1", (n("a") ?: 0.0).toInt().coerceIn(-1, 2),
                c("g").orEmpty(), (n("o") ?: 1.0).coerceIn(0.0, 1.0),
                c("s")?.let { TextStroke(it, n("s", 1) ?: 8.0) },
                if (m["d"] == "0") null else c("d")?.let { TextShade(it, n("d", 1) ?: 18.0, n("d", 2) ?: 6.0, n("d", 3) ?: 90.0, n("d", 4) ?: 0.8) } ?: TextShade(),
                c("x")?.let { TextPlate(it, n("x", 1) ?: 0.6, n("x", 2) ?: 16.0, n("x", 3) ?: 24.0, m["x"]?.split(':')?.getOrNull(4)?.takeIf { k -> k in PlateShape.KINDS }.orEmpty()) },
                c("w")?.let { TextGlow(it, n("w", 1) ?: 40.0) },
                n("p"), n("p", 1), n("r") ?: 0.0, n("n") ?: 0.0, m["e"].orEmpty(), n("m") ?: 0.0, m["l"].orEmpty(), n("t") ?: 0.0, n("t", 1) ?: 0.0,
                (n("k") ?: 0.0).coerceIn(-TextRich.MAX_ARC, TextRich.MAX_ARC), m["h"] == "1", m["z"] == "1")
        }
    }
}

val TextItem.style get() = TextLook.parse(look)
fun TextItem.styled(change: (TextLook) -> TextLook) = copy(look = change(style).write())

/** Naye tareeke se banne wala text; baaki purane CSS / kataar wale raaste se, taaki purani video jaisi ki taisi rahe. */
val TextItem.rich get() = rich(text, color, anim, look)

object TextRich {
    /** Aane ki harkat: pehle design ke chhe, phir purani do, phir seedha. */
    val INS = listOf("fade", "zout", "up", "type", "zin", "bounce", "fl", "fr", "none", "blur")
    val OUTS = listOf("", "fade", "down", "type", "small", "none")
    val LOOPS = listOf("", "pulse", "shake", "wave", "swing", "blink")
    const val MIN_SECONDS = 0.1
    const val MAX_SECONDS = 3.0
    const val LINE = 1.28
    const val MAX_ARC = 180.0
    /** Glitch ki parchhai kitni khiski: akshar ki unchai ka hissa. */
    const val GLITCH = .045f
    const val GLITCH_LEFT = "#00F0FF"
    const val GLITCH_RIGHT = "#FF2D55"
    private const val RULE = 41.0

    fun inSeconds(anim: String) = when (anim) { "zin" -> 0.6; "zout", "fl", "fr" -> 0.55; "type" -> 1.2; "bounce" -> 0.8; else -> 0.5 }
    fun wide(format: String) = if (format == "16:9") 1920.0 else 1080.0
    fun high(format: String) = if (format == "16:9") 1080.0 else 1920.0

    /** Ek text ki unchai kataar me (`TextCard` ki Column jaisi). */
    fun height(text: String, size: Int) = if (text.isEmpty()) RULE else size * LINE * (text.count { it == '\n' } + 1)

    /** Har text ka beech, y me (0..1): jo kahin rakha hai wo apni jagah, baaki beech me ek ke neeche ek. */
    fun middles(texts: List<TextItem>, format: String): List<Double> = middles(texts.map { t -> height(t.text, t.size) to t.style.takeIf { it.placed }?.y }, high(format))
    fun middles(rows: List<Pair<Double, Double?>>, high: Double): List<Double> {
        var top = (high - rows.sumOf { (h, y) -> if (y == null) h else 0.0 }) / 2
        return rows.map { (h, y) -> y ?: ((top + h / 2) / high).also { top += h } }
    }

    /** Khiskane se pehle: clip ke saare text apni abhi wali jagah par pakke, taaki ek hile to baaki na hilein. */
    fun pin(texts: List<TextItem>, format: String): List<TextItem> {
        val at = middles(texts, format)
        return texts.mapIndexed { k, t -> if (t.text.isEmpty() || t.style.placed) t else t.styled { it.copy(x = 0.5, y = at[k]) } }
    }

    /**
     * Overlay ke upar banega? Apni jagah wala har text, jab tak "Overlay ke peechhe" na ho. Beech ki kataar wale purane text (jagah nahi) peechhe:
     * unke saath halka andhera banta hai, jo sticker aur overlay par nahi aana chahiye. Preview, Android export aur makereel.py me yahi niyam.
     */
    fun onTop(look: String) = TextLook.parse(look).let { it.placed && !it.under }

    /** Text ko `at` (clip ke andar ka second) par do tukdon me: pehla wahan tak, doosra wahan se. null = yahan nahi kat'ta. */
    fun split(texts: List<TextItem>, line: Int, at: Double, duration: Double, format: String): List<TextItem>? {
        val all = pin(texts, format); val o = all.getOrNull(line)?.takeIf { it.text.isNotBlank() } ?: return null
        val till = o.style.till.takeIf { it > 0 } ?: duration
        if (at < o.style.from + SHORTEST || at > till - SHORTEST) return null
        val cut = kotlin.math.round(at * 1000) / 1000
        return all.take(line) + o.styled { it.copy(till = cut, out = "") } + o.copy(anim = "none").styled { it.copy(from = cut) } + all.drop(line + 1)
    }
    private const val SHORTEST = .2

    /** Peechhe ka halka andhera tabhi jab koi text beech ki kataar me ho. */
    fun scrim(texts: List<TextItem>) = texts.any { it.text.isNotEmpty() && !it.style.placed }

    /** Screen par dikhne wali lines. Justify me line ke siron ki khali jagah hata dete hain. */
    fun lines(text: String, look: TextLook) = (if (look.caps) text.uppercase() else text).split('\n').map { if (look.align == 2) it.trim() else it }
    /** Justify: `own` chaudi line ko `full` tak failane ke liye har khali jagah me itna aur. Ek hi shabd ya mude (arc) text par 0. */
    fun stretch(look: TextLook, line: String, own: Float, full: Float): Float {
        val spaces = if (look.align == 2 && look.arc == 0.0) line.count { it == ' ' } else 0
        return if (spaces == 0) 0f else maxOf(0f, full - own) / spaces
    }
    /** Bachi chaudai ka kitna hissa line ke baayen (justify me failayi line me kuchh bachta nahi, baaki beech me). */
    fun side(align: Int) = if (align == 2) .5f else (align + 1) / 2f

    /** Mude text ka ghera (`wide` = sabse chaudi line); sirf `arc` != 0 par. */
    fun radius(arc: Double, wide: Float) = (wide / (arc * PI / 180)).toFloat()
    /** Mudne se unchai kitni badhi. */
    fun sag(arc: Double, wide: Float) = if (arc == 0.0) 0f else abs(radius(arc, wide)) * (1 - cos(abs(arc) * PI / 360)).toFloat()
    /** Line ke beech se `s` door wala akshar: x, y (beech se) aur ghumav degree. */
    fun bend(radius: Float, s: Float): Triple<Float, Float, Float> {
        val a = (s / radius).toDouble()
        return Triple((radius * sin(a)).toFloat(), (radius * (1 - cos(a))).toFloat(), (a * 180 / PI).toFloat())
    }

    /** Typewriter ke kadam: har akshar (matra, halant aur jude akshar saath) ka aakhri index. */
    fun steps(text: String): List<Int> {
        val out = mutableListOf<Int>()
        for (i in 1..text.length) {
            val c = text.getOrNull(i); val before = text[i - 1]
            if (c == null || !(joins(c) || before == '\u094D' || before == '\u200D' || before.isHighSurrogate())) out += i
        }
        return out
    }
    private fun joins(c: Char) = c in '\u0900'..'\u0903' || c in '\u093A'..'\u093C' || c in '\u093E'..'\u094F' || c in '\u0951'..'\u0957' || c in '\u0962'..'\u0963' ||
        c in '\u0300'..'\u036F' || c == '\u200D' || c == '\uFE0F' || c.isLowSurrogate()

    /** `shown` (0..1) par har line ke kitne akshar (index) dikhein; -1 = poori line. */
    fun typed(lines: List<String>, shown: Float): List<Int> {
        if (shown >= 1f) return lines.map { -1 }
        val steps = lines.map(::steps)
        var left = ceil(steps.sumOf { it.size } * shown.toDouble() - 1e-6).toInt()
        return steps.map { s -> val k = min(left, s.size); left -= k; if (k == s.size) -1 else if (k <= 0) 0 else s[k - 1] }
    }

    /** Ek pal ka roop. `delay` = kataar ki baari (`TextAnim.delay`), jab apna samay (`from`) na ho. */
    fun pose(anim: String, look: TextLook, t: Float, delay: Float, duration: Float): TextPose {
        val end = if (look.till > 0) min(look.till.toFloat(), duration) else duration
        val start = min(if (look.from > 0) look.from.toFloat() else delay, end - .1f)
        if (t < start || t >= end) return TextPose(0f)
        val length = end - start
        // chhote text par aana aur jaana aapas me na takrayein
        val coming = min((if (look.inSeconds > 0) look.inSeconds else inSeconds(anim)).toFloat(), length * .6f)
        val going = min((if (look.outSeconds > 0) look.outSeconds else .35).toFloat(), length * .4f)
        val a = enter(anim, (t - start) / coming)
        val b = leave(look.out, ((t - (end - going)) / going).coerceIn(0f, 1f))
        val c = repeat(look.loop, t - start)
        return TextPose(a.alpha * b.alpha * c.alpha, a.scale * b.scale * c.scale, a.dx + b.dx + c.dx, a.skew, a.blur + b.blur, a.dy + b.dy + c.dy, a.turn + b.turn + c.turn, min(a.shown, b.shown))
    }

    fun enter(anim: String, x: Float): TextPose {
        if (x >= 1f) return TextPose(1f)
        val p = max(0f, x)
        val soft = 1 - (1 - p).pow(3)
        return when (anim) {
            "none" -> TextPose(1f)
            "fade" -> TextPose(p)
            "blur" -> TextPose(soft, blur = 36 * (1 - soft))
            "up" -> TextPose(soft, dy = 160 * (1 - soft))
            "type" -> TextPose(1f, shown = p)
            "bounce" -> TextPose(min(1f, p * 5), dy = -320 * (1 - Ease.at("bounce", p.toDouble()).toFloat()))
            else -> TextAnim.enter(anim, p)
        }
    }

    fun leave(out: String, p: Float): TextPose {
        if (p <= 0f) return TextPose(1f)
        val soft = p * p
        return when (out) {
            "none" -> TextPose(1f)
            "fade" -> TextPose(1 - p)
            "down" -> TextPose(1 - soft, dy = 160 * soft)
            "type" -> TextPose(1f, shown = 1 - p)
            "small" -> TextPose(1 - soft, 1 - .65f * soft)
            else -> TextAnim.bezier(.42f, 0f, 1f, 1f, p).let { TextPose(1 - it, 1 + .25f * it, blur = 10 * it) }
        }
    }

    fun repeat(loop: String, t: Float): TextPose {
        fun wave(times: Double, shift: Double = 0.0) = sin(2 * PI * times * t + shift).toFloat()
        return when (loop) {
            "pulse" -> TextPose(1f, 1 + .06f * wave(1.0))
            "shake" -> TextPose(1f, dx = 7 * sin(t * 37.0).toFloat(), dy = 5 * sin(t * 29.0 + 1).toFloat(), turn = 1.2f * sin(t * 31.0).toFloat())
            "wave" -> TextPose(1f, dy = 16 * wave(.6), turn = 2 * wave(.6, 1.0))
            "swing" -> TextPose(1f, turn = 6 * wave(.7))
            "blink" -> TextPose(.6f + .4f * sin(2 * PI * t + PI / 2).toFloat())
            else -> TextPose(1f)
        }
    }

    // ---- design ke chhe taiyar roop ----
    val STYLES = listOf("viral", "neon", "outline", "gold", "comic", "box")
    fun dress(id: String, t: TextItem): TextItem {
        val l = t.style.copy(second = "", stroke = null, shade = TextShade(), plate = null, glow = null, glitch = false)
        return when (id) {
            "viral" -> t.copy(color = "#FFD60A", look = l.copy(stroke = TextStroke(width = 8.0)).write())
            "neon" -> t.copy(color = "#35E6FF", look = l.copy(shade = null, glow = TextGlow()).write())
            "outline" -> t.copy(color = "#FFFFFF", look = l.copy(stroke = TextStroke(width = 10.0)).write())
            "gold" -> t.copy(color = "gold", look = l.write())
            "comic" -> t.copy(color = "#FFD60A", look = l.copy(stroke = TextStroke(width = 6.0), shade = TextShade("#E5392E", 0.0, 14.0, 45.0, 1.0)).write())
            "box" -> t.copy(color = "#111111", look = l.copy(shade = null, plate = TextPlate("#FFFFFF", 1.0, 12.0, 20.0)).write())
            else -> t
        }
    }
}

/** Text ke peechhe ke khaas dabbe. Bindu beech se naape; preview, card (rich.js) aur phone ka export teeno yahi. */
object PlateShape {
    val KINDS = listOf("speech", "comic", "banner", "neon")
    /** Neon ki lakeer: (motai render px, kitni dikhe), neeche se upar. */
    val NEON = listOf(22f to .12f, 15f to .18f, 9f to .3f, 4f to 1f)

    /** "speech" = sirf neeche ki poonchh (dabbe ke saath judti hai); baaki = poora aakar; khali = saada dabba. */
    fun dots(kind: String, w: Float, h: Float): List<Pair<Float, Float>> = when (kind) {
        "speech" -> listOf(-.12f * w to h / 2 - 1, -.34f * w to h / 2 + min(h * .4f, 70f), -.28f * w to h / 2 - 1)
        "comic" -> List(40) { i ->
            val a = 2 * PI * i / 40; val k = if (i % 2 == 0) 1f else .84f
            (cos(a) * .66 * w * k).toFloat() to (sin(a) * .85 * h * k).toFloat()
        }
        "banner" -> (h * .35f).let { e -> listOf(-w / 2 - e to -h / 2, w / 2 + e to -h / 2, w / 2 + e * .4f to 0f, w / 2 + e to h / 2, -w / 2 - e to h / 2, -w / 2 - e * .4f to 0f) }
        else -> emptyList()
    }
}

private val PLAIN = setOf("zin", "zout", "fl", "fr", "")
internal fun rich(text: String, color: String, anim: String, look: String) = text.isNotEmpty() && (look.isNotEmpty() || color.startsWith("#") || anim !in PLAIN || '\n' in text)
fun textIsRich(text: String, color: String, anim: String, look: String) = rich(text, color, anim, look)

/** "#RRGGBB" ya purane naam (gold / red / white) ka rang. */
fun textInk(color: String): Long = when {
    color.length == 7 && color[0] == '#' -> 0xFF000000 or (color.drop(1).toLongOrNull(16) ?: 0xFFFFFF)
    color == "gold" -> 0xFFF5C24B
    color == "red" -> 0xFFFF4433
    else -> 0xFFFFFFFF
}

/** Upar se neeche ka gradient (jagah, rang); null = ek hi rang. */
fun textFade(color: String, look: TextLook): List<Pair<Float, Long>>? = when {
    look.second.isNotEmpty() -> listOf(0f to textInk(color), 1f to textInk(look.second))
    color == "gold" -> listOf(0f to 0xFFFFF6D0, .45f to 0xFFF5C24B, 1f to 0xFFB47A17)
    else -> null
}
