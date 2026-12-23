package org.droidhubworld.timeline.model

/** `.cube` file ka rang-roop. `Clip.lut` = "path" ya "path|pratishat". makereel.py me yahi hisaab (`lut_filter`). */
class Lut(val size: Int, /** laal sabse tez badalta hai: (b*n*n + g*n + r) * 3 */ val table: FloatArray) {

    /** Asli rang aur LUT ka mel (0..1). */
    fun mixed(amount: Double): Lut {
        if (amount >= .999) return this
        val a = amount.toFloat(); val last = (size - 1).toFloat()
        return Lut(size, FloatArray(table.size) { i -> val k = i / 3; val own = when (i % 3) { 0 -> k % size; 1 -> k / size % size; else -> k / size / size } / last; own + (table[i] - own) * a })
    }

    companion object {
        val TYPES = setOf("cube")
        fun path(lut: String) = lut.substringBeforeLast('|')
        fun amount(lut: String) = if ('|' in lut) (lut.substringAfterLast('|').toDoubleOrNull() ?: 100.0) / 100 else 1.0
        fun write(path: String, amount: Double) = if (path.isEmpty()) "" else if (amount >= .995) path else "$path|${(amount * 100).toInt()}"
        fun name(lut: String) = path(lut).substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.')

        /** 3D .cube padho; kharab / 1D file = null. */
        fun parse(text: String): Lut? {
            var n = 0; var low = floatArrayOf(0f, 0f, 0f); var high = floatArrayOf(1f, 1f, 1f)
            var out = FloatArray(0); var at = 0
            for (raw in text.lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty() || line[0] == '#') continue
                if (line[0].isLetter()) {
                    val part = line.split(Regex("\\s+"))
                    fun three() = part.drop(1).mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 3 }?.toFloatArray()
                    when (part[0]) {
                        "LUT_3D_SIZE" -> { n = part.getOrNull(1)?.toIntOrNull() ?: 0; if (n !in 2..65) return null; out = FloatArray(n * n * n * 3) }
                        "DOMAIN_MIN" -> low = three() ?: return null
                        "DOMAIN_MAX" -> high = three() ?: return null
                        "LUT_1D_SIZE" -> return null
                    }
                    continue
                }
                if (n == 0 || at + 3 > out.size) return null
                for (p in line.split(' ', '\t')) if (p.isNotEmpty()) out[at++] = (p.toFloatOrNull() ?: return null).coerceIn(0f, 1f)
            }
            // sirf 0..1 wali: baaki video par sahi nahi baithti
            return if (n > 0 && at == out.size && low.all { it == 0f } && high.all { it == 1f }) Lut(n, out) else null
        }
    }
}
