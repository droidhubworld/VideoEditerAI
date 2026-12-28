package org.droidhubworld.timeline.preview

import kotlin.math.abs

/**
 * Upar ka video (overlay) aur main video alag player hain aur alag der se shuru hote hain; bina milaye 0.4 second tak ka farq rahta tha
 * (cutout ke peechhe wahi video ho to har cheez do-do dikhti thi). Farq = overlay kitna peechhe hai (second, + = peechhe).
 */
internal object Together {
    /** Itna farq theek hai (ek frame se kam). */
    const val CLOSE = .02
    /** Isse zyada: seedha sahi jagah par koodo. */
    const val FAR = .6

    /** Is farq par chaal kitne guna ho; null = koodna hai. `now` = abhi ki chaal (chhota sudhar chal raha ho to poora hone do). */
    fun pace(behind: Double, now: Float): Float? = when {
        abs(behind) > FAR -> null
        abs(behind) > CLOSE * 1.6 || now != 1f && abs(behind) > CLOSE * .5 && (behind > 0) == (now > 1f) ->
            (1 + (behind * 2.5).coerceIn(-.4, .4)).toFloat().let { (it * 20).toInt() / 20f }.let { if (it == 1f) (if (behind > 0) 1.05f else .95f) else it }
        else -> 1f
    }
}
