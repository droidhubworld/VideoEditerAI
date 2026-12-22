package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.TextRich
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

/** Text ki harkat ke naam: 0 aana, 1 jaana, 2 baar-baar (`TextRich.INS`, `OUTS`, `LOOPS` ke kram me). */
internal fun EditorLabels.textMoves(part: Int) = when (part) {
    0 -> prop(Prop.A_FADE, TextRich.INS.size - 1) + prop(Prop.TX_BLUR_IN)
    1 -> prop(Prop.O_ZOOM, TextRich.OUTS.size)
    else -> prop(Prop.L_NONE, TextRich.LOOPS.size)
}
