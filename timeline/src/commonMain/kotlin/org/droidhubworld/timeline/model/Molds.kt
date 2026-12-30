package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.min

/**
 * User ka apna template: project ki kuchh photo / video ki jagah doosri rakhna, baaki sab (samay, jagah, effect, animation, text) wahi.
 * Template file me badalne wali cheez ka naam `slot:<number>.<jpg|mp4>` hota hai; ek hi photo kai jagah ho to sab jagah ek saath badalti hai.
 */
object Molds {
    /** Badalne wali ek cheez: `seconds` = kitni lambi video chahiye, `shape` = chaudai / unchai (project wali ki). */
    data class Slot(val source: String, val seconds: Double, val shape: Double, val video: Boolean)
    /** User ki di hui cheez; `length` = video kitni lambi (0 = tasveer). */
    class Piece(val source: String, val length: Double, val shape: Double)

    fun name(index: Int, video: Boolean) = "slot:$index." + if (video) "mp4" else "jpg"

    /** Badli ja sakne wali photo / video, jis kram me video me aati hain. Sticker, drawing, khali ant aur rang wali clip nahi. */
    fun media(t: Timeline): List<String> {
        val starts = TimelineModel.starts(t)
        return (t.clips.mapIndexed { i, c -> starts[i] to c.source } + t.overlays.map { it.start to it.source }).sortedBy { it.first }.map { it.second }
            .filter { it.isNotEmpty() && !Stickers.isSticker(it) && !Drawing.isDrawing(it) && !Ending.isBlank(it) && !ColorClip.isColor(it) }.distinct()
    }

    /** File ke kaunse hisse lage hain: (sabse pehla second, us se kitna aage tak). Ek video kai tukdon me ho to unka aapas ka faasla bana rahe. */
    private fun span(t: Timeline, source: String): Pair<Double, Double> {
        val uses = t.clips.filter { it.source == source }.map { it.start to it.start + it.duration * it.speed } + t.overlays.filter { it.source == source }.map { it.from to it.from + it.duration * it.speed }
        if (uses.isEmpty()) return 0.0 to 0.0
        val from = uses.minOf { it.first }; return from to uses.maxOf { it.second } - from
    }
    fun seconds(t: Timeline, source: String) = span(t, source).second

    /** Template me kya nahi jata: cover, media ki soochi, aur `sound` na ho to gaana aur aawaz. */
    fun strip(t: Timeline, sound: Boolean): Timeline = t.copy(cover = null, extra = null, names = emptyMap(), cams = emptyMap(), shelf = if (sound) t.shelf.filterValues { it != "media" } else emptyMap(),
        music = t.music.takeIf { sound }, voices = if (sound) t.voices else emptyList())

    /** Cheezon ke naam badlo (`names`: purana -> naya). Badalne wali video se nikali aawaz us ke saath nahi jati. */
    fun rename(t: Timeline, names: Map<String, String>): Timeline = t.copy(clips = t.clips.map { it.copy(source = names[it.source] ?: it.source) }, overlays = t.overlays.map { it.copy(source = names[it.source] ?: it.source) }, voices = t.voices.filter { it.source !in names })

    /** `slots` ki jagah user ki cheezein (`with`: slot ka naam -> cheez). */
    fun fill(t: Timeline, slots: List<Slot>, with: Map<String, Piece>): Timeline {
        fun <T> on(source: String, plain: T, change: (Slot, Piece) -> T): T { val s = slots.firstOrNull { it.source == source } ?: return plain; return change(s, with[source] ?: return plain) }
        /** Video chhoti ho to utni dheemi ki poore samay chale: (file me shuru, speed). */
        fun pace(source: String, from: Double, speed: Double, p: Piece): Pair<Double, Double> {
            if (p.length <= 0) return 0.0 to 1.0
            val (first, need) = span(t, source); val k = if (need <= p.length || need <= 0) 1.0 else p.length / need
            return (from - first) * k to (speed * k).coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST)
        }
        return t.copy(
            clips = t.clips.map { c -> on(c.source, c) { s, p ->
                val (start, speed) = pace(c.source, c.start, c.speed, p); val crop = if (c.crop != null || c.mask.isNotEmpty()) window(c.crop, s.shape, p.shape) else null
                c.copy(source = p.source, start = start, speed = speed, curve = if (p.length > 0) c.curve else "", original = "", effects = "", remade = "", follow = "", chroma = cut(c.chroma), crop = crop, mask = mask(c.mask, c.crop, crop, s.shape, p.shape))
            } },
            overlays = t.overlays.map { o -> on(o.source, o) { s, p ->
                val (from, speed) = pace(o.source, o.from, o.speed, p); val was = seen(o.crop, s.shape)
                // background hatayi hui cheez: kaatne se insaan kat jata, isliye unchai wahi rakhkar poori
                val whole = Cutout.on(o.chroma) && o.crop == null && o.mask.isEmpty()
                val crop = if (whole) null else window(o.crop, s.shape, p.shape)
                o.copy(source = p.source, from = from, speed = speed, total = p.length, curve = if (p.length > 0) o.curve else "", original = "", effects = "", remade = "", chroma = cut(o.chroma), crop = crop,
                    width = if (whole) (o.width * p.shape / was).coerceIn(.08, 2.0) else o.width, mask = mask(o.mask, o.crop, crop, s.shape, p.shape))
            } },
        )
    }

    /** Haath se chuna mask purani photo ka tha: nayi par apne aap insaan dhoondha jata hai; kinare ki lakeer wahi. */
    private fun cut(chroma: String) = if (Cutout.isCustom(chroma)) Cutout.stroked(Cutout.MODE, Cutout.stroke(chroma)) else chroma
    private fun seen(crop: CropRect?, shape: Double) = shape * (crop?.w ?: 1.0) / (crop?.h ?: 1.0)

    /** Nayi tasveer ka beech ka hissa, jiska aakar pehle wale dikhte hisse jaisa; aakar milta ho to poori. */
    private fun window(old: CropRect?, was: Double, now: Double): CropRect? {
        val want = seen(old, was)
        return if (abs(now / want - 1) < .01) null else if (now > want) (want / now).let { CropRect((1 - it) / 2, 0.0, it, 1.0) } else (now / want).let { CropRect(0.0, (1 - it) / 2, 1.0, it) }
    }

    /** Mask poori tasveer ke hisaab se likha hota hai (crop se pehle): dikhte hisse me wahi jagah aur naap rakho. */
    private fun mask(text: String, old: CropRect?, new: CropRect?, was: Double, now: Double): String {
        val base = Mask.parse(text) ?: return text; val a = old ?: CropRect(); val b = new ?: CropRect()
        val k = (min(was, 1.0) / a.h) / (min(now, 1.0) / b.h)
        if (abs(k - 1) < 1e-6 && a == b) return text
        fun fit(m: Mask) = m.copy(x = b.x + (m.x - a.x) / a.w * b.w, y = b.y + (m.y - a.y) / a.h * b.h, w = m.w * k, h = m.h * k, feather = (m.feather * k).coerceAtMost(1.0))
        return MaskKeys.parse(text).fold(fit(base).write()) { all, at -> MaskKeys.add(all, at.t, fit(at.mask), at.ease) }
    }

    /** Khulte hi jin cheezon me insaan dhoondhna hai (background hatana, body effect), clip ke roop me; ek cheez ek hi baar. */
    fun people(t: Timeline): List<Clip> = (t.clips.filter { Cutout.on(it.chroma) && !Cutout.isCustom(it.chroma) || Effects.body(it.motion) > 0 } +
        t.overlays.filter { !Stickers.isSticker(it.source) && !Drawing.isDrawing(it.source) && (Cutout.on(it.chroma) && !Cutout.isCustom(it.chroma) || Effects.body(it.motion) > 0) }.map { Clip(it.source, start = it.from, speed = it.speed, duration = it.duration) })
        .distinctBy { if (Cutout.isPhoto(it.source)) it.source else "${it.source} ${it.start} ${it.duration}" }
}
