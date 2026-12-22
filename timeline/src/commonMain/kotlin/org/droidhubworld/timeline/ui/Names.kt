package org.droidhubworld.timeline.ui

import kotlin.math.roundToInt

/* File ke naam aur samay likhne ke saanjhe tareeke. */

/** Path se file ka naam; import ke waqt lagi 13 ank ki mohar ke bina. */
internal fun fileName(path: String) = path.substringAfterLast('/').replace(Regex("^\\d{13}-"), "")

/** `fileName` bina extension. */
internal fun fileTitle(path: String) = fileName(path).substringBeforeLast('.')

/** Apni record ki hui aawaz (voiceover)? */
internal fun isTake(source: String) = source.substringAfterLast('/').startsWith("voice-")

/** 0:02.5 */
internal fun tenths(seconds: Double): String {
    val d = (seconds * 10).roundToInt()
    return "${d / 600}:${(d / 10 % 60).toString().padStart(2, '0')}.${d % 10}"
}
