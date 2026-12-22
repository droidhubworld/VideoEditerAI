package org.droidhubworld.timeline.model

/**
 * Text library ka ek namuna: har line ka rang, harkat aur aakaar (matn bhasha ke shabdon se aata hai).
 * `lines` khali aur `sticker` bhi nahi = design me hai, abhi bana nahi. `sticker` = text ki jagah ye sticker.
 */
data class TitleStyle(val id: String, val lines: List<TextItem> = emptyList(), val groups: Set<String> = emptySet(), val sticker: String = "") {
    val ready get() = lines.isNotEmpty() || sticker.isNotEmpty()
}

object TitleStyles {
    private fun line(color: String, anim: String, size: Int, look: String = "") = TextItem(color = color, anim = anim, size = size, look = look)
    /** Card par inka apna chitra (`TextLibrary.Sketch`): asli roop itne chhote me nahi padha jata. */
    val SKETCHED = setOf("lower", "neon", "quote", "neonvlog", "lowerthird", "retro")

    val TITLES = listOf(
        TitleStyle("bold", listOf(line("gold", "zin", 150))),
        TitleStyle("clean", listOf(line("white", "fl", 80))),
        TitleStyle("lower", listOf(line("#FFFFFF", "fl", 64, "b=0;u=1;p=0.5:0.82"))),
        TitleStyle("neon", listOf(line("#35E6FF", "fade", 140, "d=0;w=#35E6FF:40"))),
        TitleStyle("yatra", listOf(line("gold", "zout", 130))),
        TitleStyle("quote", listOf(line("#FFFFFF", "type", 72, "f=mono;b=0"))),
        TitleStyle("news", listOf(line("red", "fr", 120))),
        TitleStyle("pair", listOf(line("white", "fl", 130), line("gold", "fr", 80))),
    )

    /** Chips ka kram. */
    val GROUPS = listOf("intro", "lower", "vlog", "outro", "social")
    val TEMPLATES = listOf(
        TitleStyle("neonvlog", listOf(line("#FFFFFF", "zout", 120, "d=0;w=#FF4DB8:46")), groups = setOf("intro", "vlog")),
        TitleStyle("lowerthird", listOf(line("#111111", "fl", 64, "d=0;x=#FFFFFF:1:6:22;p=0.5:0.82")), groups = setOf("lower")),
        TitleStyle("subscribe", sticker = "subscribe", groups = setOf("social", "outro")),
        TitleStyle("chapter", listOf(line("white", "zin", 110), line("gold", "zin", 150), line("white", "zin", 80)), setOf("vlog", "intro")),
        TitleStyle("retro", listOf(line("#6FD3FF", "bounce", 140, "g=#FF8A5C;s=#1B1030:6")), groups = setOf("intro")),
        TitleStyle("outro", listOf(line("white", "zout", 70), line("gold", "zin", 130)), setOf("outro")),
        TitleStyle("myvlog", listOf(line("gold", "fl", 150), line("white", "fr", 90)), setOf("vlog", "intro")),
        TitleStyle("offer", listOf(line("red", "zin", 150), line("white", "zin", 90)), setOf("social")),
    )
}
