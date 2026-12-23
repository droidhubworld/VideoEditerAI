package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

internal const val LEAP = 96f   // itne dp sarakne par hi timeline ki cheezein dobara banti hain
internal const val HANDLE = 18f
internal const val RULER = 26f    // samay ki patti; iske neeche se scroll wala hissa
internal const val ROW = 35f      // overlay patti
internal const val AUDIO = 32f        // aawaz / text ki patti ki oonchai
internal const val AUDIO_STEP = 35f   // ek patti se doosri tak
internal const val VIDEO = 50f    // mukhya video patti
internal const val HEADS = 76f    // baayen ka sthir khana: patti ka nishan, aankh, awaaz
internal const val MAX_ZOOM = 480f   // dp / second: ek frame ~16dp
internal const val FRAME_ZOOM = 120f // isse zyada zoom par ruler frame me
internal const val FPS = 30
internal const val TOP_GAP = 14f  // sabse upar ki patti aur samay ke pill ke beech

private const val WIDEST = 200_000f   // px; Compose 262142 se chaudi cheez par crash karta hai
private const val BESIDE = 400f       // dp; chhoti ki hui patti screen ke bahar itni bani rahe

/** Screen se chaudi cheez bhi poori chaudai ki bane, shuruaat apni jagah par rahe. */
internal fun Modifier.wide(width: Dp) = wrapContentWidth(Alignment.Start, unbounded = true).width(width)

/** Patti ka banne wala hissa: `cut` = baayin taraf kitna chhoda. */
internal class Strip(val x: Float, val w: Float, val cut: Float)

/**
 * Samay se jagah (dp). Sab kuch `anchor` wale samay par ek baar lagta hai; beech ki chaal sirf `shift` se.
 * `held` = baayan kinara khinchte waqt kitna samay kam hua: daayan kinara (aur aage ki clips) apni jagah rahein.
 */
@Immutable
internal class TrackGeo(val width: Float, val anchor: Double, val pps: Float, private val held: Double, private val density: Float, val shift: Modifier) {
    fun x(t: Double) = (width / 2 + (t - anchor + held) * pps).toFloat()
    fun wide(seconds: Double) = (seconds * pps).toFloat()
    /** Screen se bahar: banane ki zaroorat nahi. */
    fun away(left: Float, w: Float) = left > width + LEAP || left + w < 0

    /** Aam patti jaisi ki taisi; bahut lambi ka sirf screen ke aas-paas wala hissa. */
    fun strip(left: Float, w: Float): Strip {
        if (w * density <= WIDEST) return Strip(left, w, 0f)
        val a = (-left - BESIDE).coerceIn(0f, w - 1f)
        val b = (width - left + BESIDE).coerceIn(a + 1f, w)
        return Strip(left + a, b - a, a)
    }
}
