package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.ln

/**
 * Export ki chuni hui settings (Timeline.export me "1080:30:8:h264:9_16:1" ki tarah; khali = default).
 * `height` chhoti taraf ke pixel (1080P = 1080 x 1920 ya 1920 x 1080), `ratio` "" = timeline jaisa.
 */
data class ExportSettings(
    val height: Int = 1080, val fps: Int = 30, val bitrate: Int = 8, val codec: String = "h264",
    val ratio: String = "", val watermark: Boolean = true,
    /** mp4 (hamesha banti hai), saath me mov / gif bhi. `codec` "prores" sirf mov me. */
    val kind: String = "mp4", val audio: Boolean = true, val gpu: Boolean = false,
) {
    fun encode() = "$height:$fps:$bitrate:$codec:${ratio.replace(':', '_')}:${if (watermark) 1 else 0}" +
        if (kind == "mp4" && audio && !gpu) "" else ":$kind:${if (audio) 1 else 0}:${if (gpu) 1 else 0}"   // ratio me ":" nahi (1_1)

    /** Output ka (chaudai, unchai), dono ju-ft; `format` timeline ka (`FrameSize`). */
    fun size(format: String): Pair<Int, Int> {
        val (a, b) = (ratio.ifEmpty { format }).split(':').map { it.toDoubleOrNull() ?: 1.0 }.let { it[0] to it.getOrElse(1) { 1.0 } }
        val short = height
        fun even(x: Double) = (kotlin.math.round(x / 2.0) * 2).toInt()
        return if (a <= b) even(short.toDouble()) to even(short * b / a) else even(short * a / b) to even(short.toDouble())
    }

    /** Bahar ka frame: chaudai / unchai. */
    fun shape(format: String): Float = ratio.ifEmpty { format }.split(':').map { it.toFloatOrNull() ?: 1f }.let { it[0] / it.getOrElse(1) { 1f } }

    /** Is ratio par timeline ka roop: lete hue ratio lete timeline par, khada khade par; baaki me jaisa tha. */
    fun format(now: String) = when (ratio) { "9:16", "16:9" -> ratio; "4:3", "21:9" -> "16:9"; else -> now }

    /** Phone: timeline ka roop bhi yahi ratio, taaki "Fill" sach me poora frame bhare (pehle 1:1 / 4:5 me kinare par patti rehti thi). */
    fun stage(now: String) = ratio.ifEmpty { now }

    /** Andaza MB me: video bitrate + 128 kbps aawaz. */
    fun megabytes(seconds: Double) = (bitrate * 1_000_000.0 + 128_000.0) / 8.0 * seconds / 1_000_000.0

    companion object {
        val HEIGHTS = listOf(480, 720, 1080, 2160, 4320)
        val KINDS = listOf("mp4", "mov", "gif")
        val FPS = listOf(24, 25, 30, 50, 60)
        /** "Original": pehle video jaisa; lagate waqt `nearest` se badal jata hai. */
        const val ORIGINAL = "original"
        /** Video ki chaudai / unchai (`shape`) ke sabse paas wala ratio. */
        fun nearest(shape: Float) = RATIOS.drop(1).minBy { r -> r.split(':').let { abs(ln(it[0].toDouble() / it[1].toDouble() / shape)) } }
        val RATIOS = listOf("", "16:9", "9:16", "1:1", "4:5", "5:4", "4:3", "21:9")
        /** Har resolution ke liye theek bitrate (Mbps). */
        fun recommended(height: Int, fps: Int = 30): Int {
            val base = when { height <= 480 -> 2; height <= 720 -> 5; height <= 1080 -> 8; height <= 2160 -> 35; else -> 100 }
            return if (fps > 30) minOf(100, base * 3 / 2) else base   // 50 / 60 fps par ~1.5 guna
        }

        fun parse(text: String): ExportSettings {
            if (text.isBlank()) return ExportSettings()
            val p = text.split(':')
            return ExportSettings(
                p.getOrNull(0)?.toIntOrNull()?.takeIf { it in 240..4320 } ?: 1080,
                p.getOrNull(1)?.toIntOrNull()?.takeIf { it in 15..120 } ?: 30,
                p.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 100) ?: 8,
                p.getOrNull(3)?.takeIf { it == "h265" || it == "prores" } ?: "h264",
                p.getOrNull(4)?.replace('_', ':')?.takeIf { it in RATIOS } ?: "",
                p.getOrNull(5) != "0",
                p.getOrNull(6)?.takeIf { it in KINDS } ?: "mp4", p.getOrNull(7) != "0", p.getOrNull(8) == "1",
            )
        }
    }
}
