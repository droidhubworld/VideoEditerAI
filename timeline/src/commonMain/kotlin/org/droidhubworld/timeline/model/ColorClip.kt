package org.droidhubworld.timeline.model

/** Ek hi rang ki clip (kaali, safed, apna rang): project ke andar us rang ki tasveer, baaki har tarah aam photo clip. Naam me rang aur shakl hai, isliye ek rang ki file ek hi baar banti hai. */
object ColorClip {
    private val NAME = Regex("color-([0-9A-F]{6})-(916|169)\\.png")
    fun file(hex: String, format: String) = "color-${hex.removePrefix("#").uppercase()}-${if (format == "16:9") "169" else "916"}.png"
    /** "#RRGGBB"; rang wali clip na ho to null. */
    fun hex(source: String) = NAME.matchEntire(source.substringAfterLast('/'))?.let { "#" + it.groupValues[1] }
    fun isColor(source: String) = hex(source) != null
}
