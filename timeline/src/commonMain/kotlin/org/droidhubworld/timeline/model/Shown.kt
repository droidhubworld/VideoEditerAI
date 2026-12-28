package org.droidhubworld.timeline.model

/**
 * Inspector ka ON / OFF: OFF par clip bina kisi badlav ke dikhti hai (preview aur export dono me), par sab kuchh yaad rehta hai.
 * Samay wali cheezein (speed, trim), awaaz, effect aur text waise hi.
 */
/** `Clip.rest`: poori clip nahi, sirf ek cheez band. */
object Rest {
    const val EFFECT = "e"
    const val TRANSITION = "t"
    const val PRESET = "p"
    fun set(rest: String, id: String, off: Boolean) = (rest.replace(id, "") + if (off) id else "").toList().sorted().joinToString("")
}

private fun Clip.rested(): Clip {
    var c = this
    if (Rest.EFFECT in rest) c = c.copy(motion = "none")
    if (Rest.TRANSITION in rest) c = c.copy(transition = "")
    if (Rest.PRESET in rest) c = c.copy(filter = "", adjust = emptyMap(), grade = "")
    return c
}

private fun Overlay.rested(): Overlay {
    var o = this
    if (Rest.EFFECT in rest) o = o.copy(motion = "")
    if (Rest.PRESET in rest) o = o.copy(filter = "", adjust = emptyMap())
    return o
}

fun Clip.shown(): Clip = if (off || rest.isNotEmpty()) rested().unlessOff() else this
fun Overlay.shown(): Overlay = if (off || rest.isNotEmpty()) rested().unlessOff() else this

private fun Clip.unlessOff() = if (!off) this else copy(filter = "", adjust = emptyMap(), grade = "", mask = "", keys = "", animIn = "", animOut = "", zoom = 1.0, panX = 0.5, panY = 0.5,
    place = "", rotate = 0, opacity = 1.0, crop = null, follow = "")

/** Overlay apni jagah aur chaudai par hi rehta hai. */
private fun Overlay.unlessOff() = if (!off) this else copy(filter = "", adjust = emptyMap(), mask = "", keys = "", animIn = "", animOut = "", zoom = 1.0, panX = 0.5, panY = 0.5, place = "", opacity = 1.0, crop = null)

/** Timeline ki wo pattiyan jinki aankh poori patti par lagti hai (`Timeline.hiddenRows`). */
object Rows {
    const val TEXT = "t"
    const val CAPTIONS = "c"
    /** Sirf tasveer; aawaz chalti rehti hai. */
    const val VIDEO = "v"
}
fun Timeline.toggleRow(row: String) = copy(hiddenRows = Rest.set(hiddenRows, row, row !in hiddenRows))

fun Timeline.shown(): Timeline = if (hiddenRows.isEmpty()) worn() else worn().let { t ->
    t.copy(words = if (Rows.TEXT in hiddenRows) emptyList() else t.words, captions = if (Rows.CAPTIONS in hiddenRows) emptyList() else t.captions, clips = t.clips.map { c ->
        val quiet = if (Rows.TEXT in hiddenRows) c.copy(texts = emptyList()) else c
        if (Rows.VIDEO in hiddenRows) quiet.copy(opacity = 0.0, motion = "none", transition = "") else quiet
    })
}

private fun Timeline.worn() = if (clips.none { it.off || it.rest.isNotEmpty() } && overlays.none { it.off || it.rest.isNotEmpty() }) this else copy(clips = clips.map { it.shown() }, overlays = overlays.map { it.shown() })
