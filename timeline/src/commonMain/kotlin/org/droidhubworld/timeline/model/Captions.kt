package org.droidhubworld.timeline.model

import kotlin.math.roundToInt

/** Ek caption line: samay timeline ke second me. */
data class Caption(val start: Double, val end: Double, val text: String)

/** Sunne ke liye file ka ek tukda (source ke second). */
data class SpeechPart(val path: String, val from: Double, val length: Double)

/** Caption ka roop. Rang 0xAARRGGBB. `word` = ek baar me ek shabd; `typing` = shabd ek-ek karke aayein. */
data class CaptionStyle(
    val id: String, val word: Boolean = false, val color: Long = 0xFFFFFFFF, val active: Long? = null, val activeBg: Long? = null,
    val bg: Long? = null, val outline: Long? = null, val font: String = "sans", val italic: Boolean = false, val upper: Boolean = false,
    val typing: Boolean = false,
    val enter: String = "", val exit: String = "", val loop: String = "",   // `CaptionAnim`
    val size: Double = 1.0, val shadow: Boolean = false,
) {
    /** `glow` ka rang. */
    val shine get() = active ?: activeBg ?: color
}

/** Apna roop, bane hue style ke upar. Rang: "" = style ka apna, `NONE` = bilkul nahi, warna "#RRGGBB". */
data class CaptionOwn(val size: Double = 1.0, val font: String = "", val color: String = "", val active: String = "", val outline: String = "", val bg: String = "", val shadow: Boolean = false) {
    fun write() = listOfNotNull("s=${(size * 100).roundToInt() / 100.0}".takeIf { size != 1.0 }, "f=$font".takeIf { font.isNotEmpty() }, "c=$color".takeIf { color.isNotEmpty() }, "a=$active".takeIf { active.isNotEmpty() },
        "o=$outline".takeIf { outline.isNotEmpty() }, "b=$bg".takeIf { bg.isNotEmpty() }, "d=1".takeIf { shadow }).joinToString(",")

    fun on(look: CaptionStyle): CaptionStyle {
        fun ink(own: String, was: Long?) = if (own.isEmpty()) was else if (own == NONE) null else textInk(own)
        return look.copy(size = size, font = font.ifEmpty { look.font }, color = ink(color, look.color) ?: look.color, outline = ink(outline, look.outline), bg = ink(bg, look.bg), shadow = shadow,
            // jis style me shabd ke peechhe patti hai usme wahi rang badle
            active = if (look.activeBg == null) ink(active, look.active) else look.active, activeBg = if (look.activeBg == null) null else ink(active, look.activeBg))
    }

    companion object {
        const val NONE = "-"
        const val SMALL = 0.6
        const val BIG = 1.8
        val FONTS = listOf("sans", "serif", "mono") + Fonts.IDS
        fun parse(text: String): CaptionOwn {
            val m = text.split(',').associate { it.substringBefore('=') to it.substringAfter('=', "") }
            return CaptionOwn((m["s"]?.toDoubleOrNull() ?: 1.0).coerceIn(SMALL, BIG), m["f"].orEmpty(), m["c"].orEmpty(), m["a"].orEmpty(), m["o"].orEmpty(), m["b"].orEmpty(), m["d"] == "1")
        }
    }
}

/** Kisi pal par kya dikhana hai: saare shabd, abhi wala, aur kitne dikhane hain. */
data class CaptionFrame(val words: List<String>, val active: Int, val shown: Int, val pose: CaptionPose = CaptionPose.REST)

/**
 * Captions ka saara hisaab yahin: preview aur phone export ise hi use karte hain; makereel.py me yahi sutra dohraya hai.
 * Whisper line ka samay deta hai, shabdon ka samay unki lambai ke anupaat me baanta jaata hai.
 */
object Captions {
    val styles = listOf(
        CaptionStyle("box", active = 0xFF64A8FF, bg = 0xE6111111),
        CaptionStyle("pill", activeBg = 0xFF4A90FF, outline = 0xFF111111),
        CaptionStyle("pink", word = true, outline = 0xFFC2186B, upper = true),
        CaptionStyle("type", color = 0xFFFFD54F, bg = 0xF0101010, font = "mono", typing = true),
        CaptionStyle("punch", word = true, outline = 0xFF000000, italic = true, upper = true),
        CaptionStyle("bubble", word = true, color = 0xFFAD1457, bg = 0xFFFFFFFF, font = "serif"),
        CaptionStyle("mono", word = true, bg = 0xFF111111, font = "mono"),
        CaptionStyle("paper", color = 0xFF111111, bg = 0xFFFFFFFF),
        CaptionStyle("comic", word = true, outline = 0xFF7B1FA2, italic = true, font = "serif"),
        CaptionStyle("violet", active = 0xFFE0A0FF, bg = 0xFF33267A, upper = true),
        CaptionStyle("outline", word = true, outline = 0xFF000000),
        CaptionStyle("cream", color = 0xFF111111, activeBg = 0xFFFFE08A, bg = 0xFFFFF6CC, font = "serif"),
        CaptionStyle("plain", word = true, outline = 0x99000000),
        CaptionStyle("yellow", color = 0xFFFFFFFF, active = 0xFFFFD600, outline = 0xFF000000),
    )
    /** Chaal alag se chuni ho to id ke baad: "yellow+word" (ek shabd), "+type" (likhta hua), "+line" (poori line). */
    val MODES = listOf("line", "word", "type")
    fun base(id: String) = id.substringBefore('+')
    /** Animation bhi isi me: "yellow+word+in.pop+out.fade+loop.pulse" (`CaptionAnim`). */
    const val IN = "in."
    const val OUT = "out."
    const val LOOP = "loop."
    private fun parts(id: String) = id.split('+').drop(1)
    fun mode(id: String) = parts(id).firstOrNull { it in MODES } ?: style(id).let { if (it.word) "word" else if (it.typing) "type" else "line" }
    fun withMode(id: String, mode: String) = (listOf(base(id), mode) + parts(id).filter { it !in MODES }).joinToString("+")
    /** `slot` = `IN` / `OUT` / `LOOP`; khali = koi nahi. */
    fun anim(id: String, slot: String) = parts(id).firstOrNull { it.startsWith(slot) }?.removePrefix(slot).orEmpty()
    fun withAnim(id: String, slot: String, anim: String) =
        (listOf(base(id)) + parts(id).filter { !it.startsWith(slot) } + listOfNotNull(anim.takeIf { it.isNotEmpty() }?.let { slot + it })).joinToString("+")
    /** Apna rang / size ("my.s=1.2,c=#FF0000"); naya style chunne par hat jata hai. */
    private const val MY = "my."
    fun own(id: String) = CaptionOwn.parse(anim(id, MY))
    fun withOwn(id: String, change: (CaptionOwn) -> CaptionOwn) = withAnim(id, MY, change(own(id)).write())
    /** Naya roop `id`; `old` me chaal aur animation khud chune the to wahi rahein. */
    fun keepMode(id: String, old: String) = (listOf(id) + parts(old).filter { !it.startsWith(MY) }).joinToString("+")
    /** Naya roop apni chaal ke saath, animation wahi. */
    fun keepAnims(id: String, old: String) = (listOf(id) + parts(old).filter { it !in MODES && !it.startsWith(MY) }).joinToString("+")

    fun style(id: String): CaptionStyle {
        val look = own(id).on(styles.firstOrNull { it.id == base(id) } ?: styles.first()).copy(enter = anim(id, IN), exit = anim(id, OUT), loop = anim(id, LOOP))
        return when (parts(id).firstOrNull { it in MODES }) {
            "line" -> look.copy(word = false, typing = false)
            "word" -> look.copy(word = true, typing = false)
            "type" -> look.copy(word = false, typing = true)
            else -> look
        }
    }

    private const val WORDS = 6
    private const val CHARS = 32

    fun words(text: String) = text.split(' ', '\n', '\t').filter { it.isNotBlank() }

    /** Har shabd ka (shuru, khatm). */
    fun timed(c: Caption): List<Pair<Double, Double>> {
        val w = words(c.text)
        val total = w.sumOf { it.length + 1 }.toDouble()
        var t = c.start
        return w.map { val from = t; t += (c.end - c.start) * (it.length + 1) / total; from to t }
    }

    fun frame(lines: List<Caption>, style: CaptionStyle, t: Double): CaptionFrame? {
        val line = lines.lastOrNull { t >= it.start && t < it.end } ?: return null
        var w = words(line.text).ifEmpty { return null }
        if (style.upper) w = w.map { it.uppercase() }
        val times = timed(line)
        val at = times.indexOfLast { t >= it.first }.coerceIn(0, w.lastIndex)
        val whole = line.start to line.end
        val pose = CaptionAnim.pose(style, if (style.word) times[at] else whole, whole, t)
        return if (style.word) CaptionFrame(listOf(w[at]), 0, 1, pose) else CaptionFrame(w, at, if (style.typing) at + 1 else w.size, pose)
    }

    /** Lambi baat ko chhoti lines me (6 shabd / 32 akshar tak). */
    fun split(c: Caption): List<Caption> {
        val w = words(c.text)
        if (w.isEmpty()) return emptyList()
        val times = timed(c)
        val out = mutableListOf<Caption>()
        var from = 0
        for (i in w.indices) {
            val size = w.subList(from, i + 1).sumOf { it.length + 1 }
            val last = i == w.lastIndex || i - from + 1 >= WORDS || size + w[i + 1].length > CHARS
            if (last) { out += Caption(times[from].first, times[i].second, w.subList(from, i + 1).joinToString(" ")); from = i + 1 }
        }
        return out
    }

    /** Saare tukde jodkar ek hi aawaz banti hai (Whisper 30s ke hisse me chalta hai); beech me itni khamoshi. CaptionsTool / captions.py me bhi yahi. */
    const val GAP = 1.0

    /** Jodi hui aawaz ki lines -> har tukde ki apni lines (source ke samay me). */
    fun unjoin(heard: List<Caption>, parts: List<SpeechPart>): List<List<Caption>> {
        val offsets = parts.runningFold(0.0) { at, p -> at + p.length + GAP }
        fun part(t: Double) = (parts.indices.lastOrNull { t >= offsets[it] - GAP / 2 } ?: 0)
        val out = List(parts.size) { mutableListOf<Caption>() }
        heard.forEach { line ->
            val w = words(line.text)
            timed(line).withIndex().groupBy { part((it.value.first + it.value.second) / 2) }.forEach { (i, group) ->
                val a = (group.first().value.first - offsets[i]).coerceIn(0.0, parts[i].length)
                val b = (group.last().value.second - offsets[i]).coerceIn(0.0, parts[i].length)
                if (b > a) out[i] += Caption(parts[i].from + a, parts[i].from + b, group.joinToString(" ") { w[it.index] })
            }
        }
        return out
    }

    /** Voiceover: har record ki apni lines -> timeline ke samay par. */
    fun fromVoices(voices: List<Voice>, heard: List<List<Caption>>): List<Caption> = voices.indices.flatMap { i ->
        val v = voices[i]
        heard.getOrNull(i).orEmpty().filter { !tag.matches(it.text) }.flatMap(::split).mapNotNull { line ->
            val b = minOf(line.end, v.duration)
            if (b - line.start < 0.15) null else Caption(v.start + line.start, v.start + b, line.text)
        }
    }.sortedBy { it.start }

    /** `[संगीत]`, `(music)` jaise tag bola hua nahi. */
    private val tag = Regex("""^\s*[\[(♪*].*[\])♪*]?\s*$""")

    /** Har clip ki apni source wali lines -> timeline ke samay par (clip ke kaat aur speed ke hisaab se). */
    fun fromClips(r: Timeline, heard: Map<Int, List<Caption>>): List<Caption> {
        val starts = TimelineModel.starts(r)
        return r.clips.indices.flatMap { i ->
            val c = r.clips[i]
            val to = c.start + c.duration * c.speed
            heard[i].orEmpty().filter { !tag.matches(it.text) }.flatMap(::split).mapNotNull { line ->
                val a = maxOf(line.start, c.start); val b = minOf(line.end, to)
                if (b - a < 0.15) null else Caption(starts[i] + TimelineModel.localTime(c, a), starts[i] + TimelineModel.localTime(c, b), line.text)
            }
        }
    }

    private val marks = Regex("""[.,!?;:…।॥"“”]+""")

    /** Bani hui lines par do chunav: `gaps` = khamoshi me caption hat jaye (nahi to agli line tak ruke); `punctuation` = viram chihn rahein. */
    fun tidy(lines: List<Caption>, gaps: Boolean, punctuation: Boolean): List<Caption> = lines.mapIndexed { i, c ->
        val end = if (gaps) c.end else maxOf(c.end, lines.getOrNull(i + 1)?.start ?: c.end)
        c.copy(end = end, text = if (punctuation) c.text else c.text.replace(marks, " ").replace(Regex(" +"), " ").trim())
    }.filter { it.text.isNotBlank() }
}
