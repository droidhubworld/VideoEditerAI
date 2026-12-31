package org.droidhubworld.timeline.model

/** Overlay apne neeche ki tasveer se kaise mile. Preview, phone export (`BlendEffect`) aur makereel.py teeno me yahi naam. */
object Blend {
    /** UI ke naamon (`Prop.LY_BLENDS`) ke kram me; "" = seedha upar. */
    val IDS = listOf("", "overlay", "screen", "multiply", "lighten", "darken", "hardlight")
    /** Desktop ki soochi me itne hi (naye sirf phone par). */
    const val DESK = 6
}
