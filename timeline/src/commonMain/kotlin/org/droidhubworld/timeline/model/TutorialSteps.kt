package org.droidhubworld.timeline.model

import kotlin.math.*

/**
 * Editing sikhane wale video (screen recording) me kaun se option lage: screen par likhe shabdon se. Shabd padhna platform ka kaam (`Engine.readScreens`).
 * Neeche ki toolbar me har option ka naam hamesha dikhta hai, isliye wahan ka naam saboot nahi; saboot = wo shabd jo option khulne par hi aate hain, aur khoj ke khane me likha naam.
 * Abhi sirf CapCut jaisi angrezi screen.
 */
object TutorialSteps {
    /** Ek pankti; jagah 0..1, `y` upar se. */
    class Line(val text: String, val x: Double, val y: Double, val w: Double, val h: Double) { internal val plain = plain(text) }
    class Screen(val t: Double, val lines: List<Line>)
    enum class Have { YES, PART, NO }
    /** `theirs` = us app me naam, `ours` = hamare app me kahan ("" = nahi). `searched` = naam likhkar khoja gaya (effect, animation, filter). */
    data class Step(val theirs: String, val ours: String, val have: Have, val at: Double, val searched: Boolean = false, /** Hamare option ki id (effect, animation, text ki chaal). */ val id: String = "")
    /** Hamare app me milta option: dikhane ka naam aur id. */
    class Ours(val name: String, val id: String)

    /** `words` me se `need` ek hi screen par dikhein to option khula hai. `bar` = neeche ki toolbar ka shabd bhi chalega. */
    private class Rule(val theirs: String, val ours: String, val need: Int, val words: List<String>, val have: Have = Have.YES, val bar: Boolean = false)
    private fun rule(theirs: String, ours: String, need: Int, vararg words: String) = Rule(theirs, ours, need, words.toList())
    private val RULES = listOf(
        Rule("Overlay", "Overlay", 1, listOf("add overlay"), bar = true),
        rule("Remove background", "Remove BG", 1, "background removed", "remove background", "customized cutout", "auto remove "),
        rule("Quick brush", "Remove BG → Brush", 2, "quick brush", "quick erase", "brush size"),
        Rule("Cutout stroke", "Remove BG → Stroke", 2, listOf("lumines", "hand dr", "paper st", "solid col", "straight"), Have.PART),
        rule("Arrange layers", "Arrange layers", 1, "arrange layers"),
        rule("Blend", "Blend mode", 2, "normal ", "darken", "lighten", "multiply", "hard "),
        rule("Mask", "Mask", 3, "horizontal", "mirror", "circle", "rectangle", "heart", "stars", "invert"),
        rule("Adjust", "Adjust", 3, "brightness", "contrast", "saturation", "brilliance", "sharpen"),
        Rule("HSL", "Adjust → HSL", 1, listOf("lightness"), bar = true),
        rule("Keyframe graph", "Keyframe → Graphs", 2, "ease ", "quad", "cubic", "rebound"),
        rule("Position and rotate", "Keyframe", 1, "x axis", "y axis"),
        rule("Filters", "Filters", 3, "presets", "featured", "hits", "landscape", "life "),
        rule("Animation", "Animation", 1, "combo"),
        rule("Text", "Text", 2, "templates", "fonts", "styles"),
        rule("Text style", "Text → Style", 3, "stroke", "glow", "background", "shadow", "curve", "spacing"),
        rule("Text animation", "Text → Animation", 1, "in out loop", "loop "),
        rule("Extract audio", "Sound → Extract audio", 1, "extracted audio"),
        rule("Beats", "Sound → Beats", 1, "auto generate", "add beat"))
    private const val BAR = .87

    internal fun plain(s: String) = " " + s.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").trim().replace(Regex(" +"), " ") + " "
    private fun letters(s: String) = s.count { it in 'a'..'z' }

    /** 0..1: do naam kitne milte hain (likhne ki galti maaf). */
    fun like(a: String, b: String): Double { val x = plain(a).replace(" ", ""); val y = plain(b).replace(" ", ""); if (x.isEmpty() || y.isEmpty()) return 0.0
        var row = IntArray(y.length + 1) { it }
        for (i in 1..x.length) { val next = IntArray(y.length + 1); next[0] = i; for (j in 1..y.length) next[j] = minOf(row[j] + 1, next[j - 1] + 1, row[j - 1] + if (x[i - 1] == y[j - 1]) 0 else 1); row = next }
        return 1 - row[y.length].toDouble() / maxOf(x.length, y.length) }

    /** Khoj ke khane me kya likha hai ("Cancel" ke barabar wali pankti); nateejon me usi jaisa naam ho to wo (sahi hijje). */
    private fun search(s: Screen): String? {
        val cancel = s.lines.firstOrNull { it.plain.startsWith(" cancel") && it.x > .6 } ?: return null; val mid = cancel.y + cancel.h / 2
        val typed = s.lines.filter { it.x < .55 && abs(it.y + it.h / 2 - mid) < .02 && letters(it.plain) >= 3 && "people are searching" !in it.plain }.minByOrNull { it.x }?.text?.trim() ?: return null
        val best = s.lines.filter { it.y > cancel.y + .04 && letters(it.plain) >= 3 && !it.plain.startsWith(" abc") }.map { it.text.trim() to like(it.text, typed) }.maxByOrNull { it.second }
        // naam kata hua ho ("Wave Reflecti..") to likha hua hi theek
        return if (best != null && best.second >= .59 && !best.first.endsWith(".")) best.first else typed
    }

    private val NOT_WORDS = listOf("applying", "search", "cancel", "export", "saved", "background", "removal", "loading", "recent", "trending", "text", "ending", "audio", "clipper", "cover", "enter", "animation", "draft", "font", "style", "effect")
    /** Text likhte samay kya likha gaya: Fonts / Styles wale tab ke theek upar wale khane ki pankti, jo kai baar dikhe. */
    fun typed(screens: List<Screen>): String {
        val seen = HashMap<String, Pair<Int, String>>()
        for (s in screens) { val tab = s.lines.firstOrNull { (" fonts" in it.plain || " templates" in it.plain) && it.y > .3 } ?: continue
            s.lines.filter { it.y < tab.y && it.y > .08 && letters(it.plain) >= 4 && it.h > .012 && NOT_WORDS.none { w -> w in it.plain } }.map { it.text.trim().trimEnd('|', '.', ' ') to it.plain }.distinctBy { it.second }
                .forEach { (raw, key) -> seen[key] = (seen[key]?.first ?: 0) + 1 to raw } }
        return seen.values.filter { it.first >= 2 && !(it.second.lowercase().startsWith("abc")) }.maxWithOrNull(compareBy({ it.first }, { it.second.length }))?.second.orEmpty()
    }

    /** Player kahan se kahan tak (0..1, upar se): upar Export wali patti, neeche samay ("00:02 / 00:09") wali. Yahan ke shabd user ke video ke hain, app ke nahi. null = samay ki patti nahi dikhi. */
    fun stage(screens: List<Screen>): ClosedFloatingPointRange<Double>? {
        fun mid(l: List<Double>) = l.sorted()[l.size / 2]
        val clock = Regex("\\d\\d[:-]\\d\\d"); val foot = screens.mapNotNull { s -> s.lines.filter { it.y in .3..0.8 && clock.containsMatchIn(it.text) }.minOfOrNull { it.y } }; if (foot.size < maxOf(3, screens.size / 10)) return null
        val head = screens.mapNotNull { s -> s.lines.firstOrNull { it.x > .5 && it.y < .25 && " export " in it.plain }?.let { it.y + it.h } }
        val a = if (head.size < 3) .08 else mid(head) + .01; val b = mid(foot) - .035; return if (b - a < .1) null else a..b }

    /** `find` = doosri app ka naam -> (hamare app me jagah aur naam), null = nahi hai. */
    fun read(screens: List<Screen>, find: (String) -> Ours?): List<Step> {
        val out = ArrayList<Step>(); val done = HashSet<String>()
        var run: Pair<Double, String>? = null; var last = -9.0
        fun close() { val (at, name) = run ?: return; run = null; if (out.any { it.searched && like(it.theirs, name) > .8 }) return; val ours = find(name); out += Step(name, ours?.name.orEmpty(), if (ours != null) Have.YES else Have.NO, at, true, ours?.id.orEmpty()) }
        // player ke andar likhe shabd (video ka apna text) option ka saboot nahi
        val stage = stage(screens)
        for (all in screens.sortedBy { it.t }) { val s = if (stage == null) all else Screen(all.t, all.lines.filter { it.y + it.h / 2 !in stage })
            for (r in RULES) if (r.theirs !in done && r.words.count { w -> s.lines.any { l -> (r.bar || l.y + l.h / 2 < BAR) && " $w" in l.plain } } >= r.need) { done += r.theirs; out += Step(r.theirs, r.ours, r.have, s.t) }
            // likhte samay ke adhoore shabd nahi: lagataar khoj ka aakhri naam
            val q = search(s); if (q == null) { if (s.t - last > 1.6) close() } else { if (run != null && like(run!!.second, q) < .5 && !plain(q).trim().startsWith(plain(run!!.second).trim())) close(); run = (run?.first ?: s.t) to q; last = s.t }
        }
        close(); return out.sortedBy { it.at }
    }
}
