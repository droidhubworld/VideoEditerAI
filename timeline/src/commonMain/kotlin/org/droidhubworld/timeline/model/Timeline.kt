package org.droidhubworld.timeline.model

/**
 * Editor ka apna model. Clips ek ke baad ek chalte hain (shuru = pehle walon ki duration ka jod).
 * `extra` host ka apna data hai: library use padhti nahi, bas edit ke saath saath rakhti hai.
 */
data class TextItem(
    val text: String = "", val color: String = "white", val anim: String = "zin", val size: Int = 110,
    val extra: Any? = null,
)

data class Clip(
    /** Video/photo ka naam ya path; asli path host batata hai. */
    val source: String = "", val start: Double = 0.0, val speed: Double = 1.0,
    val motion: String = "out", val duration: Double = 3.0, val texts: List<TextItem> = emptyList(),
    val extra: Any? = null,
    /** Clip ki apni aawaz 0..1. */
    val volume: Double = 1.0,
    /** `Filters.IDS` me se; khali = koi nahi. */
    val filter: String = "",
    /** Pichhli clip se is clip me aane ka tareeka (`Transitions.IDS`); khali = seedha cut. */
    val transition: String = "",
)

data class Timeline(
    val format: String = "9:16", val music: String? = null, val clips: List<Clip> = emptyList(),
    val extra: Any? = null,
) {
    val totalSeconds get() = clips.sumOf { it.duration }
}
