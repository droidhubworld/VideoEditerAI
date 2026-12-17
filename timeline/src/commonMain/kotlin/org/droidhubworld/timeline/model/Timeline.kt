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
    val transition: String = "", val transitionSeconds: Double = 0.5,
)

/**
 * Video ke upar rakhi tasveer. Samay timeline ka (clips se bandha nahi). Jagah frame ke hisse me:
 * `x`, `y` beech ka bindu, `width` chaudai; unchai tasveer ke anupaat se.
 */
data class Overlay(
    val source: String, val start: Double = 0.0, val duration: Double = 3.0,
    val x: Double = 0.5, val y: Double = 0.5, val width: Double = 0.5,
    val extra: Any? = null,
    val lane: Int = 0,   // timeline par patti (0 = neeche); upar wali patti video par bhi upar
    val hidden: Boolean = false,   // patti ki aankh band: preview aur final video dono me nahi
) {
    fun shows(t: Double) = t >= start - 1e-6 && t < start + duration - 1e-6
}

/** Timeline ke upar record ki hui aawaz; samay timeline ka (clips se bandha nahi). */
data class Voice(val source: String, val start: Double = 0.0, val duration: Double = 1.0, val volume: Double = 1.0)

data class Timeline(
    val format: String = "9:16", val music: String? = null, val clips: List<Clip> = emptyList(),
    val extra: Any? = null,
    val overlays: List<Overlay> = emptyList(),
    val captions: List<Caption> = emptyList(),
    val captionStyle: String = "",
    val voices: List<Voice> = emptyList(),
) {
    val totalSeconds get() = clips.sumOf { it.duration }
}
