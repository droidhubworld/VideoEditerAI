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
    fun on(c: Clip) = c.copy(filter = filter, adjust = adjust + c.adjust.filterKeys { it == Filters.SPACE }, grade = grade, motion = motion ?: c.motion, strength = if (motion != null) strength else c.strength, animIn = animIn ?: c.animIn, animOut = animOut ?: c.animOut)
    /** Overlay par "none" = khali. */
    fun on(o: Overlay) = o.copy(filter = filter, grade = grade, adjust = adjust + o.adjust.filterKeys { it == Filters.SPACE }, strength = if (motion != null) strength else o.strength, motion = motion?.let { if (it == "none") "" else it } ?: o.motion, animIn = animIn ?: o.animIn, animOut = animOut ?: o.animOut)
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

    /** Sirf phone ke popup me (computer ki soochi waisi hi). "4K": filter ke saath tez kinare aur khile rang, dipp.14 ki video ke maan. */
    val PHONE = listOf(Preset("4K", filter = "f_4k", adjust = mapOf("brightness" to .11, "contrast" to .12, "saturation" to .3, "brilliance" to .29, "sharpen" to 1.0, "clarity" to .3, "warmth" to -.08), id = "4k"))

    fun of(name: String, c: Clip) = Preset(name, c.filter, c.adjust.filterValues { it != 0.0 } - Filters.SPACE, c.motion, c.animIn, c.animOut, grade = c.grade, strength = c.strength)
    fun of(name: String, o: Overlay) = Preset(name, o.filter, o.adjust.filterValues { it != 0.0 } - Filters.SPACE, o.motion.ifEmpty { "none" }, o.animIn, o.animOut, grade = o.grade, strength = o.strength)

    // ek line ek preset; naam me tab / nayi line nahi rehti
    fun encode(list: List<Preset>) = list.joinToString("\n") { p ->
        listOf(p.name.replace(Regex("[\\t\\n\\r]"), " "), p.filter, p.adjust.entries.joinToString(",") { "${it.key}=${it.value}" }, p.motion ?: "-", p.animIn ?: "-", p.animOut ?: "-", p.grade, "${p.strength}").joinToString("\t")
    }

    fun decode(text: String): List<Preset> = text.split('\n').mapNotNull { row ->
        val f = row.split('\t')
        if (f.size < 6 || f[0].isBlank()) return@mapNotNull null
        fun part(i: Int) = f[i].takeIf { it != "-" }
        val adjust = f[2].split(',').mapNotNull { one -> one.split('=').takeIf { it.size == 2 && (Adjust.known(it[0]) || it[0] == Filters.MIX) }?.let { (k, v) -> v.toDoubleOrNull()?.let { k to it } } }.toMap()
        Preset(f[0], f[1], adjust, part(3), part(4), part(5), grade = f.getOrElse(6) { "" }, strength = f.getOrNull(7)?.toDoubleOrNull() ?: 1.0)
    }
}

/**
 * `Clip.preset` / `Overlay.preset`: kaun sa preset laga hai aur kitna: "preset:cinematic|0.8", "my:Naam", "filter:warm".
 * Asli rang `filter`, `adjust`, `grade`, `motion` me hi hai; ye sirf naam aur kitna, taaki tezi badalne par user ke apne sudhaar bache rahein.
 *
 * `under` = preset lagne se pehle ki clip ki apni setting. "Keep original clip tone" chalu ho (pehle se chalu) to preset usi ke upar judta hai,
 * aur preset hatane par wahi lautti hai.
 */
object PresetMark {
    fun write(key: String, level: Double) = if (level >= 1) key else "$key|${kotlin.math.round(level * 100) / 100}"
    fun key(mark: String) = if (level(mark) < 1) mark.substringBeforeLast('|') else mark
    fun level(mark: String) = mark.substringAfterLast('|', "").toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 1.0

    /** App ke apne aur filter; `mine` = user ke. Pata na ho (mita diya gaya) to null. */
    fun find(key: String, mine: List<Preset>): Preset? = when {
        key.startsWith("filter:") -> Preset("", filter = key.removePrefix("filter:"))
        key.startsWith("my:") -> mine.firstOrNull { it.key == key }
        else -> (Presets.COLOR + Presets.BUNDLES + Presets.PHONE).firstOrNull { it.key == key }
    }

    private fun adjust(now: Map<String, Double>, p: Preset, by: Double, to: Double, filtered: Boolean): Map<String, Double> {
        val out = now.toMutableMap()
        for ((id, v) in p.adjust) if (id != Filters.MIX) { val n = ((now[id] ?: 0.0) + v * by).coerceIn(-1.0, 1.0); if (kotlin.math.abs(n) < 1e-6) out.remove(id) else out[id] = kotlin.math.round(n * 10000) / 10000 }
        val mix = (1 + (p.adjust[Filters.MIX] ?: 0.0)) * to - 1
        if (filtered && mix < 0) out[Filters.MIX] = mix else if (p.filter.isNotEmpty()) out.remove(Filters.MIX)
        return out
    }

    // `under` preset jaisa hi likha jata hai; naam "off" = apni setting preset ke saath nahi jodni
    private fun note(keep: Boolean, filter: String = "", adjust: Map<String, Double> = emptyMap(), grade: String = "") =
        Presets.encode(listOf(Preset(if (keep) "on" else "off", filter, adjust.filterValues { it != 0.0 } - Filters.SPACE, grade = grade)))
    private fun own(under: String) = Presets.decode(under).firstOrNull()
    fun keeps(under: String) = own(under)?.name != "off"
    private fun under(preset: String, under: String, filter: String, adjust: Map<String, Double>, grade: String) = when {
        preset.isEmpty() -> note(keeps(under), filter, adjust, grade)
        under.isEmpty() -> note(true)   // purana project: preset ke neeche kya tha, pata nahi
        else -> under
    }
    /** Apni setting ka wo hissa jo preset ke saath jud sakta hai (preset ka apna filter ho to hamari filter-tezi us par nahi). */
    private fun mine(own: Preset, p: Preset) = if (p.filter.isEmpty()) own.adjust else own.adjust - Filters.MIX
    private fun plus(now: Map<String, Double>, more: Map<String, Double>, sign: Double = 1.0): Map<String, Double> {
        val out = now.toMutableMap()
        for ((id, v) in more) { val n = ((now[id] ?: 0.0) + v * sign).coerceIn(-1.0, 1.0); if (kotlin.math.abs(n) < 1e-6) out.remove(id) else out[id] = kotlin.math.round(n * 10000) / 10000 }
        return out
    }

    /** "Keep original clip tone" chalu / band: apni setting preset ke upar jodo ya nikaalo. */
    fun keep(c: Clip, p: Preset, on: Boolean): Clip {
        if (keeps(c.under) == on) return c
        if (c.preset.isEmpty()) return c.copy(under = note(on))
        val own = own(c.under) ?: Preset("")
        return c.copy(under = note(on, own.filter, own.adjust, own.grade), adjust = plus(c.adjust, mine(own, p), if (on) 1.0 else -1.0),
            filter = if (on) c.filter.ifEmpty { own.filter } else if (c.filter == own.filter) p.filter else c.filter,
            grade = if (on) c.grade.ifEmpty { own.grade } else if (c.grade == own.grade) graded(p.grade, level(c.preset)) else c.grade)
    }
    fun keep(o: Overlay, p: Preset, on: Boolean): Overlay {
        if (keeps(o.under) == on) return o
        if (o.preset.isEmpty()) return o.copy(under = note(on))
        val own = own(o.under) ?: Preset("")
        return o.copy(under = note(on, own.filter, own.adjust, own.grade), grade = if (on) o.grade.ifEmpty { own.grade } else if (o.grade == own.grade) graded(p.grade, level(o.preset)) else o.grade, adjust = plus(o.adjust, mine(own, p), if (on) 1.0 else -1.0),
            filter = if (on) o.filter.ifEmpty { own.filter } else if (o.filter == own.filter) p.filter else o.filter)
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
        o.copy(preset = write(key(o.preset), to), adjust = adjust(o.adjust, p, to - level(o.preset), to, p.filter.isNotEmpty() && o.filter == p.filter), strength = if (moves(p, o.motion)) p.strength * to else o.strength, grade = if (o.grade == graded(p.grade, level(o.preset))) graded(p.grade, to) else o.grade)

    /** Library se lagao: naya preset poori tezi par, pichhle ka OFF hata kar. */
    fun put(c: Clip, p: Preset, key: String): Clip {
        val under = under(c.preset, c.under, c.filter, c.adjust, c.grade)
        val rest = Rest.set(c.rest, Rest.PRESET, false)
        // sirf filter: baaki sudhaar waise hi
        if (key.startsWith("filter:")) return c.copy(filter = p.filter, adjust = c.adjust - Filters.MIX, preset = if (p.filter.isEmpty()) "" else key, rest = rest, under = under)
        val own = own(under)?.takeIf { keeps(under) }
        val made = p.on(c)
        return made.copy(preset = key, under = under, rest = if (p.motion != null) Rest.set(rest, Rest.EFFECT, false) else rest,
            adjust = if (own == null) made.adjust else plus(made.adjust, mine(own, p)), filter = made.filter.ifEmpty { own?.filter.orEmpty() }, grade = made.grade.ifEmpty { own?.grade.orEmpty() })
    }
    fun put(o: Overlay, p: Preset, key: String): Overlay {
        val under = under(o.preset, o.under, o.filter, o.adjust, o.grade)
        val rest = Rest.set(o.rest, Rest.PRESET, false)
        if (key.startsWith("filter:")) return o.copy(filter = p.filter, adjust = o.adjust - Filters.MIX, preset = if (p.filter.isEmpty()) "" else key, rest = rest, under = under)
        val own = own(under)?.takeIf { keeps(under) }
        val made = p.on(o)
        return made.copy(preset = key, under = under, rest = if (p.motion != null) Rest.set(rest, Rest.EFFECT, false) else rest,
            adjust = if (own == null) made.adjust else plus(made.adjust, mine(own, p)), filter = made.filter.ifEmpty { own?.filter.orEmpty() }, grade = made.grade.ifEmpty { own?.grade.orEmpty() })
    }

    /** Preset aur uska rang hatao (usi ka laya effect bhi); clip ki apni setting lautti hai. Preset laga hi na ho to sirf filter hatta hai. */
    fun strip(c: Clip): Clip {
        val moved = find(key(c.preset), emptyList())?.let { moves(it, c.motion) } == true
        val own = own(c.under)
        val bare = if (c.preset.isEmpty()) c.copy(filter = "")
            else c.copy(filter = own?.filter.orEmpty(), adjust = own?.adjust.orEmpty() + c.adjust.filterKeys { it == Filters.SPACE }, grade = own?.grade.orEmpty())
        return bare.copy(preset = "", under = "", rest = Rest.set(c.rest, Rest.PRESET, false), motion = if (moved) "none" else c.motion, strength = if (moved) 1.0 else c.strength)
    }
    fun strip(o: Overlay): Overlay {
        val moved = find(key(o.preset), emptyList())?.let { moves(it, o.motion) } == true
        val own = own(o.under)
        val bare = if (o.preset.isEmpty()) o.copy(filter = "") else o.copy(filter = own?.filter.orEmpty(), adjust = own?.adjust.orEmpty() + o.adjust.filterKeys { it == Filters.SPACE }, grade = own?.grade.orEmpty())
        return bare.copy(preset = "", under = "", rest = Rest.set(o.rest, Rest.PRESET, false), motion = if (moved) "" else o.motion, strength = if (moved) 1.0 else o.strength)
    }
}
