package org.droidhubworld.videomaker.tools.text2reel

import kotlinx.serialization.json.*

/** Background ka sujhav: kin shabdon par kaunsa shot, speed, motion (bg_keywords.json ki ek rule). */
data class Kw(val words: List<String>, val bg: String, val en: String, val speed: Double, val motion: String)

/** `rules` shabdon se, `roles` (hook / end / question / default) shabd na milne par. */
class KeywordSet(val rules: List<Kw>, val roles: Map<String, Kw>) {
    companion object {
        /** bg_keywords.json (desktop wali wahi file) + user ke apne rules (pehle dekhe jaate hain). */
        fun parse(baseJson: String, userRules: List<Kw> = emptyList()): KeywordSet {
            val o = Json.parseToJsonElement(baseJson).jsonObject
            fun kw(e: JsonObject, words: List<String> = emptyList()) = Kw(
                words, e["bg"]?.jsonPrimitive?.contentOrNull.orEmpty(), e["en"]?.jsonPrimitive?.contentOrNull ?: "a clear shot",
                e["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0, e["motion"]?.jsonPrimitive?.contentOrNull ?: "in",
            )
            val rules = o["rules"]?.jsonArray.orEmpty().map { it.jsonObject }.map { r -> kw(r, r["words"]!!.jsonArray.map { it.jsonPrimitive.content }) }
            val roles = o["roles"]?.jsonObject.orEmpty().mapValues { kw(it.value.jsonObject) }
            return KeywordSet(userRules.filter { it.words.isNotEmpty() } + rules, roles)
        }
    }
}

data class PlanLine(val text: String, val color: String, val anim: String, val size: Int)

data class PlanScene(
    val card: String, val words: Int, val duration: Double, val bg: String, val speed: Double, val motion: String,
    val why: String, val en: String, val search: String, val hinted: Boolean, val lines: List<PlanLine>,
)

data class Plan(val topic: String?, val scenes: List<PlanScene>) {
    val total: Double get() = scenes.sumOf { it.duration }
}

/**
 * text2reel.py ka planner (cards, samay, style, background-sujhav) jyon ka tyon Kotlin me; wahi niyam, wahi sankhyaen.
 * Python se milan ke test `Text2ReelTest` me hain.
 */
object ReelPlanner {
    const val WPS = 2.5
    const val MAX_WORDS = 12
    private val CONJ = setOf("लेकिन", "पर", "और", "क्योंकि", "फिर", "तो", "जो", "जब", "मगर", "इसलिए",
        "but", "and", "because", "then", "so", "when", "which", "while")
    private val NUM = Regex("[0-9०-९][0-9०-९,.]*")
    // Android ka regex (ICU) Java wala `(?U)` flag nahi samajhta: Unicode khali jagah seedhe \\p{Z} se
    private val WS = Regex("[\\s\\p{Z}]+")
    private val SPLIT = Regex("(?<=[।?!|])[\\s\\p{Z}]+|(?<=[a-zA-Z)\"'][.])[\\s\\p{Z}]+|\\n+")
    private val EMO = Regex("^((?:[\\x{1F000}-\\x{1FAFF}\\u2600-\\u27BF\\uFE0F\\u200D]|⟦\\d+⟧|\\s)+)")
    private val TOPIC = Regex("^\\s*(विषय|topic|TOPIC|Topic)\\s*[:：]\\s*(.+)")
    private val HINT = Regex("\\s*\\[\\[(.+?)\\]\\]")
    private val MARK = Regex("\\s*⟦\\d+⟧")
    private val EMOJI_ONLY = Regex("[\\x{1F000}-\\x{1FAFF}\\u2600-\\u27BF\\uFE0F\\u200D]")

    private fun words(s: String): List<String> = s.trim().split(WS).filter { it.isNotEmpty() }
    private fun len(s: String) = s.codePointCount(0, s.length)

    fun sentences(text0: String): List<String> {
        val text = text0.replace(Regex("[ \\t]+"), " ")
        val parts = SPLIT.split(text).map { it.trim() }.filter { it.isNotEmpty() }
        val out = mutableListOf<String>()
        for (p0 in parts) {   // "!" / "।" ke baad likha emoji usi vaakya ka hai, agle card ka nahi
            var p = p0
            val m = EMO.find(p)
            if (m != null && out.isNotEmpty()) {
                out[out.size - 1] = out.last() + " " + m.groupValues[1].trim(); p = p.substring(m.range.last + 1).trim()
            }
            if (p.isNotEmpty()) out += p
        }
        return out
    }

    fun splitLong(s: String): List<String> {
        val w = words(s)
        if (w.size <= MAX_WORDS) return listOf(s)
        val mid = w.size / 2.0
        var best: Int? = null
        for (i in 2 until w.size - 2) {
            if (w[i - 1].endsWith(",") || w[i] in CONJ) {
                if (best == null || Math.abs(i - mid) < Math.abs(best - mid)) best = i
            }
        }
        val i = best ?: mid.toInt()
        return splitLong(w.subList(0, i).joinToString(" ").trimEnd(',')) + splitLong(w.subList(i, w.size).joinToString(" "))
    }

    fun chunk(text: String): List<String> {
        val out = sentences(text).flatMap { splitLong(it) }
        val merged = mutableListOf<String>()
        for (c in out) {   // bahut chhote tukde agle card me jud jaate hain, jab tak sawaal / sankhya na ho
            val last = merged.lastOrNull()
            if (last != null && words(last).size <= 3 && !last.endsWith("?") && NUM.find(last) == null &&
                words(last).size + words(c).size <= MAX_WORDS) merged[merged.size - 1] = "$last $c"
            else merged += c
        }
        // aakhri chhoti panktiyan ("जय ...", "कमेंट करें") ek hi end-card par
        while (merged.size > 2 && words(merged.last()).size <= 3 && words(merged[merged.size - 2]).size <= 7 &&
            words(merged.last()).size + words(merged[merged.size - 2]).size <= 10) {
            val b = merged.removeAt(merged.size - 1); val a = merged.removeAt(merged.size - 1); merged += "$a $b"
        }
        return merged
    }

    fun wrap(card: String, maxChars: Int): List<String> {
        val lines = mutableListOf<String>(); var cur = ""
        for (w in words(card)) {
            if (cur.isNotEmpty() && len(cur) + 1 + len(w) > maxChars) { lines += cur; cur = w }
            else cur = "$cur $w".trim()
        }
        if (cur.isNotEmpty()) lines += cur
        return lines
    }

    fun sizeFor(line: String, width: Int, top: Int): Int = maxOf(56.0, minOf(top.toDouble(), width / (0.46 * maxOf(4, len(line))))).toInt()

    private class L(var text: String, var color: String, var anim: String, var big: Boolean = false)

    fun style(card: String, idx: Int, n: Int, width: Int): List<PlanLine> {
        val q = card.endsWith("?")
        val num = NUM.find(card)
        val maxChars = if (width < 1200) 18 else 30
        val lines = mutableListOf<L>()
        if (num != null && words(card).size <= 8) {   // sankhya ki apni bada sunehra line
            val before = card.substring(0, num.range.first).trim(); val after = card.substring(num.range.last + 1).trim()
            if (before.isNotEmpty()) lines += L(before, "white", "fl")
            val aw = words(after)
            val unit = aw.firstOrNull().orEmpty()
            lines += L("${num.value} $unit".trim(), "gold", "zin", big = true)
            for (l in wrap(aw.drop(1).joinToString(" "), maxChars)) lines += L(l, "white", "fr")
        } else {
            val ws = wrap(card, maxChars)
            ws.forEachIndexed { k, l -> lines += L(l, "white", if (k % 2 == 0) "fl" else "fr") }
            if (q) lines.forEach { it.color = "red"; it.anim = "zin" }
            else if ((ws.size > 1 || idx == 0 || idx == n - 1) && lines.isNotEmpty()) lines.last().let { it.color = "gold"; it.anim = "zin" }   // punch line sunehri
        }
        if (idx == n - 1) lines.forEach { if (it.anim == "fl" || it.anim == "fr") it.anim = "zout" }
        return lines.map { l ->
            val t = l.text.trimEnd('।', '|').trim().ifEmpty { l.text }   // screen par poorn-viram nahi
            val top = if (l.big) 300 else if (l.color == "gold") 150 else 110
            PlanLine(t, l.color, l.anim, sizeFor(t, width - 200, top))
        }
    }

    /** (bg, speed, motion, why, en) */
    fun suggest(card: String, idx: Int, n: Int, kw: KeywordSet): Triple<Kw, String, String> {
        val low = card.lowercase()
        val hit = kw.rules.firstOrNull { r -> r.words.any { it.lowercase() in low } }
        if (hit != null) return Triple(hit, "shabd: " + hit.words.filter { it.lowercase() in low }.joinToString(", "), hit.en)
        val role = if (idx == 0) "hook" else if (idx == n - 1) "end" else if (card.endsWith("?")) "question" else "default"
        val r = kw.roles[role] ?: Kw(emptyList(), "", "a clear shot", 1.0, "in")
        return Triple(r, "role: $role", r.en)
    }

    fun plan(text0: String, kw: KeywordSet, fmt: String): Plan {
        val width = if (fmt == "16:9") 1920 else 1080
        // "विषय: ..." / "topic: ..." line aur [[khoj sanket]] screen par kabhi nahi aate
        var topic: String? = null
        val keep = mutableListOf<String>()
        for (line in text0.split("\n")) {
            val m = TOPIC.find(line)
            if (m != null) topic = m.groupValues[2].trim() else keep += line
        }
        val hints = mutableListOf<String>()
        val text = HINT.replace(keep.joinToString("\n")) { m -> hints += m.groupValues[1].trim(); "⟦${hints.size - 1}⟧" }
        val cards = chunk(text).toMutableList()
        val cardHint = mutableListOf<String>()
        for (i in cards.indices) {
            val found = Regex("⟦(\\d+)⟧").findAll(cards[i]).map { hints[it.groupValues[1].toInt()] }.toList()
            cards[i] = MARK.replace(cards[i], "").trim()
            cardHint += found.joinToString("; ")
        }
        val n = cards.size
        val scenes = cards.mapIndexed { i, c ->
            val w = words(c).size
            val dur = minOf(6.0, maxOf(3.0, Math.rint((1 + w / WPS) * 2) / 2))
            val (r, why, en) = suggest(c, i, n, kw)
            val clean = EMOJI_ONLY.replace(c, "").trim()
            PlanScene(c, w, dur, r.bg, r.speed, r.motion, why, en, cardHint[i].ifEmpty { clean }, cardHint[i].isNotEmpty(), style(c, i, n, width))
        }
        return Plan(topic, scenes)
    }
}

/** User ke apne rules (Settings se jude): `config/keywords.json` ka `rules`. */
object UserKeywords {
    fun read(paths: org.droidhubworld.videomaker.storage.AppPaths): List<Kw> =
        org.droidhubworld.videomaker.storage.JsonFile(java.io.File(paths.config, "keywords.json")).read()["rules"]?.jsonArray.orEmpty().mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            Kw(o["words"]?.jsonArray.orEmpty().map { it.jsonPrimitive.content }, o["bg"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                o["en"]?.jsonPrimitive?.contentOrNull ?: "a clear shot", o["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["motion"]?.jsonPrimitive?.contentOrNull ?: "in")
        }
}
