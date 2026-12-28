package org.droidhubworld.timeline.ui

/** Home ke template se khule project me editor khulte hi kaunsa panel saamne ho. Ek hi baar kaam aata hai. */
object StartPanel {
    const val CAPTIONS = "captions"
    const val PRESETS = "presets"
    const val COLLAGE = "collage"
    /** `LOOK` + `Looks` ki id + "|" + shuruaati shabd: user ki cheezein us roop me saj kar khulein. */
    const val LOOK = "look:"
    private var next: String? = null
    fun ask(panel: String) { next = panel }
    fun take() = next.also { next = null }
}
