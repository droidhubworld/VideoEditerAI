package org.droidhubworld.timeline.model

/** `.srt` aur `.vtt` file -> captions. */
object Subtitles {
    val TYPES = setOf("srt", "vtt")
    private const val STAMP = """(?:(\d+):)?(\d{1,2}):(\d{1,2})[.,](\d{1,3})"""
    private val line = Regex("""^\s*$STAMP\s*-->\s*$STAMP.*$""")
    private val tag = Regex("""<[^>]*>|\{\\[^}]*}""")

    private fun seconds(h: String, m: String, s: String, part: String) =
        (h.toIntOrNull() ?: 0) * 3600 + m.toInt() * 60 + s.toInt() + part.padEnd(3, '0').toInt() / 1000.0

    /** Samay wali line ke baad khali line tak ka matn; samajh na aaye wo hissa chhoot jata hai. */
    fun parse(text: String): List<Caption> {
        val out = mutableListOf<Caption>()
        val rows = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        var i = 0
        while (i < rows.size) {
            val m = line.find(rows[i++])?.groupValues ?: continue
            val words = mutableListOf<String>()
            while (i < rows.size && rows[i].isNotBlank() && !line.matches(rows[i])) words += rows[i++].replace(tag, "").trim()
            val said = words.filter { it.isNotEmpty() }.joinToString(" ")
            val from = seconds(m[1], m[2], m[3], m[4]); val to = seconds(m[5], m[6], m[7], m[8])
            if (said.isNotEmpty() && to > from) out += Caption(from, to, said)
        }
        return out.sortedBy { it.start }
    }
}
