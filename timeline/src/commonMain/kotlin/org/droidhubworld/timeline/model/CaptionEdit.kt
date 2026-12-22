package org.droidhubworld.timeline.model

/** Caption lines par haath se kaam: dhoondho-badlo, baanto, jodo, nayi line, samay, aur SRT likhna. */
object CaptionLines {
    /** `find` ki har jagah `with`; badi-chhoti akshar ek barabar. Nayi lines aur kitni jagah badli. Khali ho gayi line hat jati hai. */
    fun replace(lines: List<Caption>, find: String, with: String): Pair<List<Caption>, Int> {
        if (find.isBlank()) return lines to 0
        var count = 0
        val pattern = Regex(Regex.escape(find), RegexOption.IGNORE_CASE)
        val next = lines.map { c ->
            val found = pattern.findAll(c.text).count()
            if (found == 0) c else { count += found; c.copy(text = pattern.replace(c.text) { with }.replace(Regex(" +"), " ").trim()) }
        }
        return next.filter { it.text.isNotBlank() } to count
    }

    /** Line ko beech ke shabd se do: samay shabdon ke hisaab se. Ek hi shabd ho to waisi hi. */
    fun split(lines: List<Caption>, i: Int): List<Caption> {
        val c = lines.getOrNull(i) ?: return lines
        val words = Captions.words(c.text)
        if (words.size < 2) return lines
        val half = words.size / 2
        val cut = Captions.timed(c)[half].first
        return lines.take(i) + Caption(c.start, cut, words.take(half).joinToString(" ")) + Caption(cut, c.end, words.drop(half).joinToString(" ")) + lines.drop(i + 1)
    }

    /** Line ko agli ke saath jodo. */
    fun join(lines: List<Caption>, i: Int): List<Caption> {
        val a = lines.getOrNull(i) ?: return lines
        val b = lines.getOrNull(i + 1) ?: return lines
        return lines.take(i) + Caption(a.start, maxOf(a.end, b.end), "${a.text} ${b.text}".trim()) + lines.drop(i + 2)
    }

    /** `at` par nayi line (2 second tak, agli line se pehle). Us pal pehle se line ho ya jagah na ho to null. */
    fun add(lines: List<Caption>, at: Double, total: Double, text: String): List<Caption>? {
        if (lines.any { at >= it.start && at < it.end }) return null
        val end = minOf(at + 2.0, total, lines.filter { it.start > at }.minOfOrNull { it.start } ?: total)
        if (end - at < 0.2) return null
        return (lines + Caption(at, end, text)).sortedBy { it.start }
    }

    /** Shuru ya khatm `by` second sarkao; padosi line aur video ke andar, kam se kam 0.2s. */
    fun nudge(lines: List<Caption>, i: Int, start: Boolean, by: Double, total: Double): List<Caption> {
        val c = lines.getOrNull(i) ?: return lines
        val before = lines.getOrNull(i - 1)?.end ?: 0.0
        val after = lines.getOrNull(i + 1)?.start ?: total
        val next = if (start) c.copy(start = (c.start + by).coerceIn(minOf(before, c.start), c.end - 0.2))
        else c.copy(end = (c.end + by).coerceIn(c.start + 0.2, maxOf(after, c.end)))
        return lines.toMutableList().also { it[i] = next }
    }

    fun srt(lines: List<Caption>): String = lines.filter { it.text.isNotBlank() }.mapIndexed { i, c ->
        "${i + 1}\n${stamp(c.start)} --> ${stamp(c.end)}\n${c.text}\n"
    }.joinToString("\n")

    private fun stamp(t: Double): String {
        val ms = kotlin.math.round(t * 1000).toLong().coerceAtLeast(0)
        fun two(v: Long) = v.toString().padStart(2, '0')
        return "${two(ms / 3_600_000)}:${two(ms / 60_000 % 60)}:${two(ms / 1000 % 60)},${(ms % 1000).toString().padStart(3, '0')}"
    }
}
