package org.droidhubworld.timeline.model

import kotlin.math.*

/**
 * Tutorial me jo option lage (`TutorialSteps`) unse wahi roop user ki cheezon par. Sab aam cheezon se banta hai (overlay, mask, text, effect), isliye baad me sab badla ja sakta hai.
 * Kram maayne rakhta hai: sabse khaas pehchan pehle.
 */
/** `StartPanel.LOOK` ke baad: tutorial wala roop. */
const val RECIPE = "recipe:"

object Recipes {
    /** `people` = insaan wali cheezein, `more` = aur photo / video. */
    enum class Kind(val people: Int, val more: Int, val video: Boolean) {
        /** Insaan ke peechhe lagataar chalta text. */ ROLL(1, 0, true),
        /** Tasveeron ki 3D deewar, aage kata insaan. */ WALL(1, 3, false),
        /** Tasveer pattiyon me khulti hai. */ STRIPS(0, 1, false),
        /** Beat par tasveer ki pattiyan, insaan ki parchhai, phir poora rang. */ SLICES(1, 0, true),
        /** Camera wala b&w hissa, phir dhundhli tasveer par safed frame wali wahi tasveer, chhoti aur tirchhi hoti hui. */ FRAME(1, 0, true),
        /** Pehle saada, phir cinematic rang. */ GRADE(0, 1, true) }

    fun of(steps: List<TutorialSteps.Step>): Kind? {
        fun has(name: String) = steps.any { it.theirs == name }
        fun id(test: (String) -> Boolean) = steps.any { test(it.id) }
        val cut = has("Remove background")
        return when {
            id { it == "wall3d" } -> Kind.WALL
            id { TextRoll.has(it) } || cut && has("Text") && has("Arrange layers") -> Kind.ROLL
            has("Overlay") && steps.any { it.searched && " frame " in TutorialSteps.plain(it.theirs) } && (has("Position and rotate") || id { it == "blur" }) -> Kind.FRAME
            id { it in STRIP } || !cut && has("Text") && has("Overlay") && (has("Blend") || has("Text animation") && has("Arrange layers")) -> Kind.STRIPS
            has("Mask") && (has("Beats") || has("Animation")) -> Kind.SLICES
            has("Adjust") && (has("Filters") || has("HSL")) -> Kind.GRADE
            else -> null
        }
    }
    val STRIP = listOf("stepstrip", "wavestrip", "risestrip", "dropstrip", "midstrip", "typestrip", "randstrip")
    /** Graphs: sab kuchh kaala (parchhai). */
    private val BLACK = Grade().withCurve(0, listOf(Dot(0.0, 0.0), Dot(1.0, 0.0))).write()
    /** `words` khali ho to ye likho. */
    private const val WORDS = "YOUR TEXT"

    private fun r(v: Double) = round(v * 1000) / 1000
    private fun photo(p: Collage.Piece) = Cutout.isPhoto(p.clip.source)
    private fun cover(shape: Double, frame: Double) = if (shape > frame) CropRect((1 - frame / shape) / 2, 0.0, frame / shape, 1.0) else CropRect(0.0, (1 - shape / frame) / 2, 1.0, shape / frame)

    /** `seconds` = reference ka bana hua hissa kitna lamba tha. `pieces`: pehle insaan wali. */
    fun build(kind: Kind, pieces: List<Collage.Piece>, words: String = "", seconds: Double = 5.0, format: String = "9:16"): Timeline {
        val base = Timeline(format = format); if (pieces.isEmpty()) return base
        val frame = if (format == "16:9") 16.0 / 9 else 9.0 / 16; val me = pieces[0]
        fun long(p: Collage.Piece, want: Double) = TimelineModel.round1(if (photo(p)) want else min(want, p.clip.duration)).coerceAtLeast(TimelineModel.MIN)
        fun ready(p: Collage.Piece, want: Double) = p.clip.copy(motion = "none", texts = emptyList(), animIn = "", animOut = "", transition = "", duration = long(p, want))
        /** Main tasveer ke theek upar wahi tasveer. */
        fun over(p: Collage.Piece, start: Double, d: Double, lane: Int, skip: Double = 0.0) = Overlay(p.clip.source, r(start), r(d), crop = cover(p.shape.toDouble(), frame), width = 1.0,
            from = if (photo(p)) 0.0 else r(p.clip.start + skip * p.clip.speed), total = 0.0, speed = p.clip.speed, volume = 0.0, lane = lane)
        return when (kind) {
            Kind.ROLL -> {
                val d = long(me, seconds.coerceIn(4.0, 12.0)); val main = ready(me, d).let { if (photo(me)) it.copy(motion = "in") else it }
                val look = TextLook(font = "inter", bold = true, case = 1, x = .5, y = .4, under = true, free = true, out = "none", loop = "l_roll", stroke = TextStroke("#000000", 26.0), shade = TextShade("#000000", 70.0, 0.0, 90.0, 1.0))
                // photo dheere-dheere badi hoti hai to kata insaan bhi usi chaal se
                base.copy(clips = listOf(main), overlays = listOf(over(me, 0.0, d, 0).copy(chroma = Cutout.MODE, motion = if (photo(me)) "in" else "")),
                    words = listOf(TextBlock(TextItem(words.ifBlank { WORDS }.trim(), "white", "none", 390, look = look.write()), 0.0, d)))
            }
            Kind.WALL -> Looks.build("wall", pieces, "", format).let { t -> t.copy(overlays = t.overlays.map { it.copy(chroma = Cutout.stroked(it.chroma, CutStroke("solid", 0x3F8CFF, 14, 100))) }) }
            Kind.STRIPS -> base.copy(clips = pieces.mapIndexed { k, p -> ready(p, 3.2).copy(animIn = STRIP[k % STRIP.size], animSeconds = 1.4) })
            Kind.FRAME -> {
                val d = long(me, seconds.coerceIn(4.0, 8.0)); val a = TimelineModel.round1(d * .45); val b = TimelineModel.round1(d - a)
                // pehla hissa: b&w, beech me rang wali patti, upar camcorder ki screen
                val c = cover(me.shape.toDouble(), frame); val k = min(c.w * me.shape, c.h) / min(me.shape.toDouble(), 1.0); val high = max(1.0, 1 / frame)
                val band = over(me, 0.0, a, 0).copy(mask = Mask("rectangle", c.x + .5 * c.w, c.y + .45 * c.h, .88 * k, high * .3 * k).write(), animIn = "right", animSeconds = .4)
                // doosra: safed kinara aur tasveer ek hi chaal se
                val keys = Keys.write(listOf(Key(0.0, scale = 1.12, turn = 2.0, ease = "cubeout"), Key(min(b * .6, 1.4), scale = .8, turn = -7.0, ease = "sineinout"), Key(b, scale = .76, turn = -8.0)))
                fun card(wide: Double, tall: Double, lane: Int) = over(me, a, b, lane, a).copy(crop = cover(me.shape.toDouble(), wide / tall), width = wide, y = .47, keys = keys)
                val tall = .9 / .8; val edge = .05
                base.copy(clips = listOf(ready(me, a).copy(filter = "bw"), ready(me, b).copy(start = if (photo(me)) 0.0 else r(me.clip.start + a * me.clip.speed), motion = "blur")),
                    overlays = listOf(band, card(.9 + edge, tall + edge, 0).copy(filter = Filters.WHITE), card(.9, tall, 1)), fx = listOf(Fx("camcorder", 0.0, a), Fx("whiteflash", r(a - .05), Velocity.HIT, .8, all = true)))
            }
            Kind.GRADE -> base.copy(clips = pieces.flatMap { p ->
                val d = long(p, seconds.coerceIn(4.0, 8.0)); val half = TimelineModel.round1(d * .4).coerceAtLeast(1.0); val c = ready(p, d)
                listOf(c.copy(duration = half, adjust = mapOf("saturation" to -.35, "contrast" to -.2)),
                    c.copy(start = if (photo(p)) 0.0 else r(c.start + half * c.speed), duration = TimelineModel.round1(d - half), filter = "tealorange", adjust = mapOf("contrast" to .12, "shadows" to -.12, "sharpen" to .1, "vignette" to .35), transition = "fadewhite", transitionSeconds = .3)) })
            Kind.SLICES -> {
                val beat = .5; val d = long(me, 6.0); val dark = min(beat * 6, d * .55); val high = max(1.0, 1 / frame); val c = cover(me.shape.toDouble(), frame); val k = min(c.w * me.shape, c.h) / min(me.shape.toDouble(), 1.0)
                fun band(n: Int) = Mask("rectangle", c.x + .5 * c.w, c.y + (n + .5) / 3 * c.h, 1.0 * k, (high / 3 + .002) * k).write()
                val bands = listOf(0, 1, 2).map { n -> val at = beat * (n + 1); over(me, at, dark - at, n, at).copy(mask = band(n), animIn = "flashout", animSeconds = .25) }
                val shadow = over(me, beat, dark - beat, 3, beat).copy(chroma = Cutout.MODE, grade = BLACK)
                val first = ready(me, dark).copy(opacity = 0.0)
                val full = ready(me, d).copy(start = if (photo(me)) 0.0 else r(me.clip.start + dark * me.clip.speed), duration = TimelineModel.round1(d - dark), transition = "blurfocus", transitionSeconds = .5)
                base.copy(clips = listOf(first, full), overlays = bands + shadow, fx = listOf(1, 2, 3).map { Fx("zoombeat", r(beat * it), Velocity.HIT, .6, all = true) })
            }
        }
    }
}
