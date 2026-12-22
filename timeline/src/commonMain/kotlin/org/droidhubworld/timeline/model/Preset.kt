package org.droidhubworld.timeline.model

/**
 * Clip ka roop ek naam ke saath: rang, effect, animation. `motion` aur animation null = jaisa hai waisa rehne do.
 * `id` khali = user ka banaya hua.
 */
data class Preset(
    val name: String, val filter: String = "", val adjust: Map<String, Double> = emptyMap(),
    val motion: String? = null, val animIn: String? = null, val animOut: String? = null, val id: String = "",
    val grade: String = "",
    /** Effect kitna (`Clip.strength`). */
    val strength: Double = 1.0,
) {
    fun on(c: Clip) = c.copy(filter = filter, adjust = adjust, grade = grade, motion = motion ?: c.motion, strength = if (motion != null) strength else c.strength, animIn = animIn ?: c.animIn, animOut = animOut ?: c.animOut)
    /** Overlay par "none" = khali. */
    fun on(o: Overlay) = o.copy(filter = filter, adjust = adjust, strength = if (motion != null) strength else o.strength, motion = motion?.let { if (it == "none") "" else it } ?: o.motion, animIn = animIn ?: o.animIn, animOut = animOut ?: o.animOut)
    val key get() = if (id.isEmpty()) "my:$name" else "preset:$id"
}

object Presets {
    /** App ke apne; naam bhasha ke shabdon se. */
    val COLOR = listOf(
        Preset("", adjust = mapOf("contrast" to 0.25, "saturation" to 0.1, "warmth" to 0.1, "vignette" to 0.35), id = "cinematic"),
        Preset("", adjust = mapOf("warmth" to 0.4, "blueTone" to 0.35, "skinTone" to 0.3, "contrast" to 0.15, "saturation" to 0.25), id = "teal"),
        Preset("", adjust = mapOf("sharpen" to 0.6, "contrast" to 0.12, "whitePoint" to 0.1), id = "crisp"),
        Preset("", adjust = mapOf("brightness" to -0.25, "contrast" to 0.3, "saturation" to -0.3, "blueTone" to 0.25, "vignette" to 0.5), id = "moody"),
    )
    val BUNDLES = listOf(
        Preset("", filter = "sepia", adjust = mapOf("saturation" to 0.3, "vignette" to 0.45), motion = "oldfilm", id = "retro"),
        Preset("", adjust = mapOf("saturation" to 0.3, "contrast" to 0.1, "brightness" to 0.1), motion = "in", id = "travel"),
    )

    fun of(name: String, c: Clip) = Preset(name, c.filter, c.adjust.filterValues { it != 0.0 }, c.motion, c.animIn, c.animOut, grade = c.grade, strength = c.strength)
    fun of(name: String, o: Overlay) = Preset(name, o.filter, o.adjust.filterValues { it != 0.0 }, o.motion.ifEmpty { "none" }, o.animIn, o.animOut, strength = o.strength)

    // ek line ek preset; naam me tab / nayi line nahi rehti
    fun encode(list: List<Preset>) = list.joinToString("\n") { p ->
        listOf(p.name.replace(Regex("[\\t\\n\\r]"), " "), p.filter, p.adjust.entries.joinToString(",") { "${it.key}=${it.value}" }, p.motion ?: "-", p.animIn ?: "-", p.animOut ?: "-", p.grade, "${p.strength}").joinToString("\t")
    }

    fun decode(text: String): List<Preset> = text.split('\n').mapNotNull { row ->
        val f = row.split('\t')
        if (f.size < 6 || f[0].isBlank()) return@mapNotNull null
        fun part(i: Int) = f[i].takeIf { it != "-" }
        val adjust = f[2].split(',').mapNotNull { one -> one.split('=').takeIf { it.size == 2 && (it[0] in Adjust.IDS || it[0] == Filters.MIX) }?.let { (k, v) -> v.toDoubleOrNull()?.let { k to it } } }.toMap()
        Preset(f[0], f[1], adjust, part(3), part(4), part(5), grade = f.getOrElse(6) { "" }, strength = f.getOrNull(7)?.toDoubleOrNull() ?: 1.0)
    }
}

/**
 * `Clip.preset` / `Overlay.preset`: kaun sa preset laga hai aur kitna: "preset:cinematic|0.8", "my:Naam", "filter:warm".
 * Asli rang `filter`, `adjust`, `grade`, `motion` me hi hai; ye sirf naam aur kitna, taaki tezi badalne par user ke apne sudhaar bache rahein.
 */
object PresetMark {
    fun write(key: String, level: Double) = if (level >= 1) key else "$key|${kotlin.math.round(level * 100) / 100}"
    fun key(mark: String) = if (level(mark) < 1) mark.substringBeforeLast('|') else mark
    fun level(mark: String) = mark.substringAfterLast('|', "").toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 1.0

    /** App ke apne aur filter; `mine` = user ke. Pata na ho (mita diya gaya) to null. */
    fun find(key: String, mine: List<Preset>): Preset? = when {
        key.startsWith("filter:") -> Preset("", filter = key.removePrefix("filter:"))
        key.startsWith("my:") -> mine.firstOrNull { it.key == key }
        else -> (Presets.COLOR + Presets.BUNDLES).firstOrNull { it.key == key }
    }

    private fun adjust(now: Map<String, Double>, p: Preset, by: Double, to: Double, filtered: Boolean): Map<String, Double> {
        val out = now.toMutableMap()
        for ((id, v) in p.adjust) if (id != Filters.MIX) { val n = ((now[id] ?: 0.0) + v * by).coerceIn(-1.0, 1.0); if (kotlin.math.abs(n) < 1e-6) out.remove(id) else out[id] = kotlin.math.round(n * 10000) / 10000 }
        val mix = (1 + (p.adjust[Filters.MIX] ?: 0.0)) * to - 1
        if (filtered && mix < 0) out[Filters.MIX] = mix else out.remove(Filters.MIX)
        return out
    }
    private fun moves(p: Preset, motion: String) = !p.motion.isNullOrEmpty() && p.motion != "none" && p.motion == motion
    private fun graded(grade: String, k: Double) = if (k >= 1 || grade.isEmpty()) grade else Grade.parse(grade).let { g -> g.copy(mix = g.mix * k, wheels = g.wheels.map { it.copy(x = it.x * k, y = it.y * k, lum = it.lum * k) }).write() }

    /** Tezi `to` (0..1) karo. */
    fun level(c: Clip, p: Preset, to: Double): Clip {
        val from = level(c.preset); val by = to - from
        return c.copy(preset = write(key(c.preset), to), adjust = adjust(c.adjust, p, by, to, p.filter.isNotEmpty() && c.filter == p.filter),
            strength = if (moves(p, c.motion)) p.strength * to else c.strength, grade = if (c.grade == graded(p.grade, from)) graded(p.grade, to) else c.grade)
    }
    fun level(o: Overlay, p: Preset, to: Double): Overlay =
        o.copy(preset = write(key(o.preset), to), adjust = adjust(o.adjust, p, to - level(o.preset), to, p.filter.isNotEmpty() && o.filter == p.filter), strength = if (moves(p, o.motion)) p.strength * to else o.strength)

    /** Library se lagao: naya preset poori tezi par, pichhle ka OFF hata kar. */
    fun put(c: Clip, p: Preset, key: String): Clip = if (key.startsWith("filter:")) c.copy(filter = p.filter, adjust = c.adjust - Filters.MIX, preset = if (p.filter.isEmpty()) "" else key, rest = Rest.set(c.rest, Rest.PRESET, false))
        else p.on(c).copy(preset = key, rest = Rest.set(c.rest, Rest.PRESET, false).let { if (p.motion != null) Rest.set(it, Rest.EFFECT, false) else it })
    fun put(o: Overlay, p: Preset, key: String): Overlay = if (key.startsWith("filter:")) o.copy(filter = p.filter, adjust = o.adjust - Filters.MIX, preset = if (p.filter.isEmpty()) "" else key, rest = Rest.set(o.rest, Rest.PRESET, false))
        else p.on(o).copy(preset = key, rest = Rest.set(o.rest, Rest.PRESET, false).let { if (p.motion != null) Rest.set(it, Rest.EFFECT, false) else it })

    /** Preset aur uska rang hatao; usi ka laya effect bhi. */
    fun strip(c: Clip): Clip {
        val own = find(key(c.preset), emptyList())?.let { moves(it, c.motion) } == true
        return c.copy(filter = "", adjust = emptyMap(), grade = "", preset = "", rest = Rest.set(c.rest, Rest.PRESET, false), motion = if (own) "none" else c.motion, strength = if (own) 1.0 else c.strength)
    }
    fun strip(o: Overlay): Overlay {
        val own = find(key(o.preset), emptyList())?.let { moves(it, o.motion) } == true
        return o.copy(filter = "", adjust = emptyMap(), preset = "", rest = Rest.set(o.rest, Rest.PRESET, false), motion = if (own) "" else o.motion, strength = if (own) 1.0 else o.strength)
    }
}
