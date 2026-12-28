package org.droidhubworld.timeline.model

/**
 * Clip se nayi file banane wale kaam (`TimelineHost.remake`). `how` ka matlab core ke `RemakeChain` me bhi hai.
 * `Clip.remade` / `Overlay.remade` me har kaam ki ek line (nayi upar): "how|start|total|source|original|effects", taaki band karne par asli lautt aaye.
 */
object Remake {
    const val REVERSE = "reverse"
    const val STRAIGHT = "reverse:straight"   // tasveer ulti, aawaz seedhi
    const val STEADY = "steady"
    const val SMOOTH = "smooth"
    /** Slow motion ke beech ke naye frame: itne fps ki file jo `speed` par 30 fps chale. */
    fun smooth(speed: Double, fast: Boolean = false) = "$SMOOTH:${(30 / speed).toInt().coerceIn(60, 240)}${if (fast) ":fast" else ""}"
    /** 0 = laga nahi, 1 = Faster, 2 = Better quality. */
    fun smoothness(remade: String) = remade.lines().firstOrNull { it.startsWith("$SMOOTH:") || it.startsWith("$SMOOTH|") }?.let { if (it.substringBefore('|').endsWith(":fast")) 1 else 2 } ?: 0
    fun audio(type: String) = "audio:$type"
    val AUDIO = listOf("aac", "mp3", "wav")

    fun has(remade: String, kind: String) = remade.lines().any { it.substringBefore('|').substringBefore(':') == kind }

    fun on(c: Clip, how: String, made: String) = c.copy(source = made, start = 0.0, original = "", effects = "", remade = line(how, c.start, 0.0, c.source, c.original, c.effects, c.remade))
    fun on(o: Overlay, how: String, made: String) = (o.duration * o.speed).let { long ->
        o.copy(source = made, from = 0.0, total = long, original = "", effects = "", remade = line(how, o.from, o.total, o.source, o.original, o.effects, o.remade)) }

    /** `kind` aur uske baad lage kaam hatao; beech me kiya trim bana rehta hai. */
    fun off(c: Clip, kind: String): Clip = back(c.remade, kind)?.let { b -> c.copy(source = b.source, start = b.start + c.start, original = b.original, effects = b.effects, remade = b.rest) } ?: c
    fun off(o: Overlay, kind: String): Overlay = back(o.remade, kind)?.let { b -> o.copy(source = b.source, from = b.start + o.from, total = b.total, original = b.original, effects = b.effects, remade = b.rest) } ?: o

    private class Back(val start: Double, val total: Double, val source: String, val original: String, val effects: String, val rest: String)
    private fun line(how: String, start: Double, total: Double, source: String, original: String, effects: String, before: String) =
        listOf(how, start, total, source, original, effects).joinToString("|") + if (before.isEmpty()) "" else "\n" + before
    private fun back(remade: String, kind: String): Back? {
        val lines = remade.lines()
        val i = lines.indexOfFirst { it.substringBefore('|').substringBefore(':') == kind }
        if (i < 0) return null
        // upar wale kaam inhi files par lage the: unka shuru bhi jodo
        val f = lines[i].split('|').takeIf { it.size == 6 } ?: return null
        val above = lines.take(i).sumOf { it.split('|').getOrNull(1)?.toDoubleOrNull() ?: 0.0 }
        return Back((f[1].toDoubleOrNull() ?: 0.0) + above, f[2].toDoubleOrNull() ?: 0.0, f[3], f[4], f[5], lines.drop(i + 1).joinToString("\n"))
    }
}
