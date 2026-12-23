package com.jugnuclip.app.templates

import org.droidhubworld.timeline.model.*

/** Rang ka mizaaj: akshar ke rang, video ka rang, jod aur harkat. `back` sirf gallery ke card ka peeche wala rang. */
internal class Mood(
    val id: String, val title: Words, val main: String, val accent: String, val dark: String,
    val filter: String, val adjust: Map<String, Double>, val transition: String, val motion: String, val animIn: String, val back: Pair<Long, Long>,
)

internal val MOODS = listOf(
    Mood("gold", Words("Golden|सुनहरा|Sunehra"), "#FFD60A", "#FFF4C2", "#241A05", "", mapOf("warmth" to .3, "contrast" to .1, "saturation" to .1), "lightburst", "in", "zoom", 0xFF8A651B to 0xFF241A05),
    Mood("neon", Words("Neon blue|नीयन|Neon"), "#35E6FF", "#C7B6FF", "#07131F", "", mapOf("blueTone" to .3, "contrast" to .15), "whippan", "left", "right", 0xFF145A80 to 0xFF07131F),
    Mood("rang", Words("Colourful|रंगीन|Rangeen"), "#FF4DB8", "#FFE45C", "#2A0820", "", mapOf("saturation" to .4, "brightness" to .05), "circle", "out", "pop", 0xFF98246E to 0xFF2A0820),
    Mood("cinema", Words("Cinema|सिनेमा|Cinema"), "#FFFFFF", "#FF8A5C", "#0D0D0F", "", mapOf("contrast" to .25, "saturation" to .1, "warmth" to .1, "vignette" to .35), "cinematic", "right", "fade", 0xFF4A515C to 0xFF0D0D0F),
    Mood("retro", Words("Retro|पुराना अंदाज़|Retro"), "#FFE9C4", "#9FE1CB", "#2B1D12", "warm", mapOf("vignette" to .45, "saturation" to -.1), "filmburn", "in", "rise", 0xFF8A6A48 to 0xFF2B1D12),
)

/** Likhawat ka dhaancha: heading aur neeche ki line kahan aur kaisi. `wrap` = lambi heading do line me. */
internal class Layout(
    val id: String, val title: Words, val wrap: Boolean, val stickerY: Double,
    val head: (Mood) -> TextItem, val sub: (Mood) -> TextItem,
)

private fun text(color: String, size: Int, anim: String, look: TextLook) = TextItem(color = color, size = size, anim = anim, look = look.write())
private fun at(y: Double) = TextLook(x = .5, y = y)

internal val LAYOUTS = listOf(
    Layout("big", Words("Big centre|बड़ा बीच में|Bada beech mein"), true, .16,
        { m -> text(m.main, 150, "zin", TextLook(font = "rozha")) },
        { m -> text(m.accent, 72, "fl", TextLook(font = "hind")) }),
    Layout("lower", Words("Lower box|नीचे पट्टी|Neeche patti"), true, .16,
        { m -> text(m.main, 100, "fl", at(.73).copy(font = "hind", plate = TextPlate(m.dark, .72, 24.0, 28.0))) },
        { m -> text(m.accent, 58, "fr", at(.85).copy(font = "hind")) }),
    Layout("top", Words("Top heading|ऊपर शीर्षक|Upar heading"), true, .7,
        { m -> text(m.main, 130, "zout", at(.17).copy(font = "khand", stroke = TextStroke(m.dark, 10.0))) },
        { m -> text(m.accent, 62, "fl", at(.88).copy(font = "hind", plate = TextPlate(m.dark, .7, 40.0, 24.0))) }),
    Layout("glow", Words("Glow|चमक|Chamak"), true, .2,
        { m -> text("#FFFFFF", 150, "fade", at(.44).copy(font = "teko", stroke = TextStroke(m.dark, 3.0), glow = TextGlow(if (m.main == "#FFFFFF") m.accent else m.main, 34.0))) },
        { m -> text("#FFFFFF", 66, "fade", at(.60).copy(font = "hind")) }),
    Layout("duo", Words("Two colours|दो रंग|Do rang"), true, .2,
        { m -> text(m.main, 145, "zin", at(.48).copy(font = "yatra", second = m.accent, stroke = TextStroke(m.dark, 8.0))) },
        { m -> text("#FFFFFF", 62, "fr", at(.64).copy(font = "hind", stroke = TextStroke(m.dark, 5.0))) }),
    Layout("arc", Words("Curved|घुमावदार|Ghumavdar"), false, .55,
        { m -> text(m.main, 118, "zin", at(.27).copy(font = "rozha", arc = 70.0)) },
        { m -> text(m.accent, 66, "fl", at(.82).copy(font = "hind")) }),
    Layout("tilt", Words("Tilted label|टेढ़ी पट्टी|Tedhi patti"), true, .56,
        { m -> text(m.dark, 112, "zout", at(.30).copy(font = "khand", turn = -6.0, shade = null, plate = TextPlate(m.main, 1.0, 14.0, 30.0))) },
        { m -> text(m.accent, 62, "fr", at(.78).copy(font = "hind", turn = 3.0, plate = TextPlate(m.dark, .85, 14.0, 22.0))) }),
    Layout("type", Words("Typewriter|लिखते हुए|Likhte hue"), true, .2,
        { m -> text(m.main, 104, "type", at(.45).copy(font = "serif")) },
        { m -> text(m.accent, 58, "fade", at(.60).copy(font = "serif", italic = true)) }),
)

/** `most` akshar se lambi line ko beech wali khali jagah par do line me. */
internal fun twoLines(s: String, most: Int): String {
    if (s.length <= most) return s
    val cut = s.indices.filter { s[it] == ' ' }.minByOrNull { kotlin.math.abs(it - s.length / 2) } ?: return s
    return s.substring(0, cut) + "\n" + s.substring(cut + 1)
}

/** Heading clip ke shuru me itni der; lambi video me bhi parde par na atka rahe. */
private const val SHOW = 4.0
/** Template ka sticker library wale se chhota, taaki likhawat par na chadhe. */
private const val STICKER_SCALE = .6
private const val STICKER_MOST = .24
internal const val STICKER_X = .8

internal class Template(val occasion: Occasion, val layout: Layout, val mood: Mood) {
    val id = "${occasion.id}-${layout.id}-${mood.id}"
    val name get() = "${layout.title.get()} · ${mood.title.get()}"

    private fun head(s: String) = layout.head(mood).copy(text = if (layout.wrap) twoLines(s, 14) else s)
    private fun sub(s: String) = layout.sub(mood).copy(text = twoLines(s, 22))   // chhote akshar: ek line me zyada aate hain
    /** Pehli clip par jo likha jata hai (gallery ka card bhi yahi dikhata hai). */
    fun opening() = listOf(head(occasion.head.get()), sub(occasion.sub.get()))
    /** Card par sticker: (id, frame ke hisse me chaudai). */
    val sticker get() = Stickers.all.firstOrNull { it.id == occasion.sticker }?.let { it to it.width() }
    private fun Sticker.width() = minOf(kind.width * STICKER_SCALE, STICKER_MOST)

    fun apply(t: Timeline): Timeline {
        if (t.clips.isEmpty()) return t
        fun timed(items: List<TextItem>, length: Double) = if (length <= SHOW) items else items.map { item -> item.styled { it.copy(till = SHOW) } }
        val last = t.clips.lastIndex
        val clips = t.clips.mapIndexed { i, c ->
            val words = buildList {
                if (i == 0) addAll(opening())
                if (i == last && last > 0) add(head(occasion.end.get()))
            }
            c.copy(filter = mood.filter, adjust = mood.adjust, motion = mood.motion, animIn = mood.animIn,
                transition = if (i > 0) mood.transition else "", texts = if (words.isEmpty()) c.texts else timed(words, c.duration))
        }
        val overlays = sticker?.let { (art, width) -> t.overlays + Overlay(art.source, 0.0, minOf(SHOW, clips[0].duration), x = STICKER_X, y = layout.stickerY, width = width) } ?: t.overlays
        return t.copy(format = "9:16", clips = clips, overlays = overlays)
    }
}

/** Har mauka x har dhaancha x har mizaaj. Kram aisa ki har panne par mauke bhi alag dikhein aur roop bhi. */
internal val TEMPLATES: List<Template> by lazy {
    val designs = LAYOUTS.flatMap { l -> MOODS.map { l to it } }
    List(OCCASIONS.size * designs.size) { i ->
        val o = i % OCCASIONS.size
        val (layout, mood) = designs[(i / OCCASIONS.size + o) % designs.size]
        Template(OCCASIONS[o], layout, mood)
    }
}
