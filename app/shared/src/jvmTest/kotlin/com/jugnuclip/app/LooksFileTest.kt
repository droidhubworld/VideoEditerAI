package com.jugnuclip.app

import com.jugnuclip.app.model.*
import com.jugnuclip.app.timeline.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** `Looks` ka namuna ek project me: `build/looks/all.json` (kataav wale) aur `people.json` (insaan wale). Phone aur desktop ka export isi se milate hain (`@0.jpg` ki jagah asli file; 1 chaudi hai). */
class LooksFileTest {
    private val shapes = mapOf("@0.jpg" to 720f / 1291, "@1.jpg" to 1280f / 712, "@3.jpg" to 720f / 1273, "@2.mp4" to 540f / 956)
    private fun piece(n: String) = Collage.Piece(Clip(n, duration = 5.0, motion = "none"), shapes.getValue(n))

    /** `t` ka `from`..`to` hissa (clip ke kataav par ya aakhir me) `all` ke ant me jodo. */
    private fun join(all: Timeline, t: Timeline, from: Double, to: Double): Timeline {
        val at = all.totalSeconds; val starts = TimelineModel.starts(t)
        val clips = t.clips.mapIndexedNotNull { i, c -> val a = maxOf(from, starts[i]); val b = minOf(to, starts[i] + c.duration)
            if (b - a < .05) null else if (a > starts[i]) c.copy(duration = b - a, transition = "") else c.copy(duration = b - a, transition = if (i == 0 || all.clips.isEmpty() && a == from) "" else c.transition) }
        return all.copy(clips = all.clips + clips,
            overlays = all.overlays + t.overlays.filter { it.start < to - .05 && it.start >= from - .01 }.map { it.copy(start = it.start - from + at, duration = minOf(it.duration, to - it.start), lane = it.lane) },
            fx = all.fx + t.fx.filter { it.start >= from - .01 && it.start < to - .02 }.map { it.copy(start = it.start - from + at, duration = minOf(it.duration, to - it.start)) },
            words = all.words + t.words.filter { it.start < to - .1 && it.start >= from - .01 || it.start <= from && it.end > from }.map { val a = maxOf(from, it.start); it.copy(start = a - from + at, duration = minOf(it.end, to) - a) })
    }

    @Test fun write() {
        val out = java.io.File("build/looks").also { it.mkdirs() }
        fun save(name: String, jobs: List<Triple<String, List<String>, ClosedFloatingPointRange<Double>?>>) {
            var all = Timeline(format = "9:16"); val marks = ArrayList<String>()
            for ((id, files, part) in jobs) {
                val t = Looks.build(id, files.map(::piece), when (id) { "bars" -> "CINEMATIC"; "hero", "behind", "lyrics", "wordbehind" -> "Love/Life/Smile"; else -> "" }); val cut = t.clips[0].duration
                val from = part?.start ?: (cut - 1.3); val want = minOf(t.totalSeconds, part?.endInclusive ?: (cut + .6))
                // aadhe second se chhoti clip editor banne nahi deta aur phone export use aadha second kar deta hai
                val to = TimelineModel.starts(t).lastOrNull { it < want }?.takeIf { it > from && want - it < TimelineModel.MIN } ?: want; marks += "$id ${all.totalSeconds} ${to - from}"
                all = join(all, t, from, to)
            }
            out.resolve("$name.json").writeText(all.toReel().toJson()); out.resolve("$name.txt").writeText(marks.joinToString("\n")); assertTrue(all.overlays.size > 5)
        }
        // collage: har khaane par shader wali animation, usi khaane ke andar (main clip aur overlay dono)
        var boxes = Timeline(format = "9:16"); val notes = ArrayList<String>()
        for (id in listOf("flashshake", "lensfocus", "fold", "heartpetals")) {
            val made = Collage.put(Timeline(format = "9:16"), listOf("@0.jpg", "@1.jpg", "@3.jpg").map { piece(it).let { x -> Collage.Piece(x.clip.copy(duration = 1.6), x.shape) } }, Collage.GRIDS[4], "", .01, 0.0)!!.first; val at = boxes.totalSeconds
            notes += "$id $at 1.0"
            boxes = boxes.copy(clips = boxes.clips + made.clips.map { it.copy(animIn = id, animSeconds = .9) }, overlays = boxes.overlays + made.overlays.map { it.copy(start = it.start + at, animIn = id, animSeconds = .9) })
        }
        out.resolve("boxes.json").writeText(boxes.toReel().toJson()); out.resolve("boxes.txt").writeText(notes.joinToString("\n"))
        // pixel effect overlay aur collage ke khaane par: har 1.2s naye effect
        val sets = listOf(listOf("p_corner_zoom", "p_heat_map", "vhs", "p_neon_hearts"), listOf("p_circle_open", "p_photo_card_sway", "kirakira", "p_shatter_out"), listOf("p_side_doors_close", "p_no_signal", "strobe", "p_card_spin"), listOf("fisheye", "p_fire_explosion", "slashreveal", "p_circle_close"))
        out.resolve("fxo.json").writeText(Timeline(format = "9:16", clips = sets.map { Clip("@3.jpg", duration = 1.2, motion = it[0], crop = CropRect(.1, .1, .8, .4), place = "0,-.28,0") },
            overlays = sets.flatMapIndexed { k, (_, a, b, c) -> listOf(Overlay("@0.jpg", k * 1.2, 1.2, .26, .72, .44, motion = a, lane = 0), Overlay("@1.jpg", k * 1.2, 1.2, .74, .62, .44, chroma = Cutout.MODE, motion = b, lane = 1),
                Overlay("@2.mp4", k * 1.2, 1.2, .74, .84, .3, from = 1.0, total = 5.0, volume = 0.0, motion = c, lane = 2)) }).toReel().toJson())
        out.resolve("fxo.txt").writeText(sets.indices.joinToString("\n") { "set$it ${it * 1.2} 1.2" })
        // Pen mask: saada, gol kone + naram kinara + ulta, aur keyframe wala; clip aur overlay
        val shape = Mask.start(Mask.PEN).let { m -> listOf(150.0 to 120.0, 420.0 to 200.0, 460.0 to 700.0, 250.0 to 480.0, 90.0 to 760.0).fold(m) { a, p -> a.with(a.nodes + a.nodeOf(p.first, p.second, 540.0, 960.0), 540.0, 960.0) } }
        val walk = MaskKeys.add(MaskKeys.add(shape.write(), 0.0, shape), 1.4, shape.copy(x = .65, y = .4, w = shape.w * .5, turn = 60.0))
        val pens = listOf(shape.write(), shape.copy(round = .8, feather = .4).write(), shape.copy(reverse = true, turn = 25.0).write(), walk)
        out.resolve("pen.json").writeText(Timeline(format = "9:16", clips = pens.map { Clip("@0.jpg", duration = 1.5, motion = "none", mask = it) },
            overlays = pens.mapIndexed { k, m -> Overlay("@1.jpg", k * 1.5, 1.5, .75, .75, .45, mask = m) }).toReel().toJson())
        out.resolve("pen.txt").writeText(listOf("saada", "gol", "ulta", "key").mapIndexed { k, n -> "$n ${k * 1.5} 1.5" }.joinToString("\n"))
        // premium effects: har ek .6s ki apni clip par, saath-saath; pehli clip saadi (milaan isi se)
        org.droidhubworld.timeline.model.Pro.IDS.chunked(61).forEachIndexed { n, ids ->
            out.resolve("pro$n.json").writeText(Timeline(format = "9:16", clips = (listOf("none") + ids).map { Clip("@0.jpg", duration = .6, motion = it) }).toReel().toJson())
            out.resolve("pro$n.txt").writeText((listOf("none") + ids).mapIndexed { k, id -> "$id ${k * .6} .6" }.joinToString("\n")) }
        // body effect overlay par: saadi photo (kati hui), background hata hua, aur video
        val body = ArrayList<Overlay>(); val said = ArrayList<String>()
        Effects.BODY.forEachIndexed { k, id -> val at = k * 1.2; said += "$id $at 1.2"
            body += Overlay("@0.jpg", at, 1.2, .3, .27, .52, crop = CropRect(.05, .1, .9, .8), motion = id, lane = 0); body += Overlay("@1.jpg", at, 1.2, .5, .78, .9, chroma = Cutout.MODE, motion = id, lane = 1, animIn = if (k == 2) "fold" else "")
            body += Overlay("@2.mp4", at, 1.2, .78, .27, .4, from = 1.0, total = 5.0, volume = 0.0, motion = id, lane = 2) }
        val whole = Timeline(format = "9:16", clips = listOf(Clip("@3.jpg", duration = 7.2, motion = "none", filter = "bw", adjust = mapOf("brightness" to -.6))), overlays = body)
        out.resolve("body.json").writeText(whole.toReel().toJson()); out.resolve("body.txt").writeText(said.joinToString("\n"))
        // text ke roop: 25 taiyar, phir doori / case / paardarshi rekha / dabbe ki unchai, seedhe aur mude, Hindi aur English
        fun word(text: String, x: Double, y: Double, size: Int, look: TextLook) = TextItem(text, "#FFFFFF", "none", size, look = look.copy(x = x, y = y, font = "hind").write())
        val pages = listOf(
            (1 until TextReady.count).map { i -> TextReady.dress(i, word("Aa क", .2 + (i - 1) % 3 * .3, .06 + (i - 1) / 3 * .108, 92, TextLook())) },
            listOf(word("letter gap", .5, .08, 100, TextLook(gap = .25)), word("अक्षरों की दूरी", .5, .2, 100, TextLook(gap = .3, underline = true)), word("tight gap", .5, .31, 110, TextLook(gap = -.08, stroke = TextStroke("#E5392E", 10.0))),
                word("aaj ki\ntaza khabar", .5, .47, 80, TextLook(gap = .1, row = .6, case = 1, plate = TextPlate("#5591E0", .9, 30.0, 60.0, "", 10.0))), word("PAAS PAAS\nPANKTI", .5, .65, 90, TextLook(row = -.3, case = 3, align = -1)),
                word("justify aur doori\nek do teen char", .5, .8, 70, TextLook(gap = .12, align = 2)), word("chhota", .5, .93, 90, TextLook(case = 2, gap = .5, second = "#FF2D87"))),
            listOf(word("HALKI REKHA", .5, .1, 110, TextLook(stroke = TextStroke("#FF2D87", 18.0, .4), shade = null)), word("रेखा छाया", .5, .25, 130, TextLook(stroke = TextStroke("#000000", 16.0, .5))),
                word("mudi hui doori", .5, .43, 90, TextLook(arc = 120.0, gap = .15)), word("ulta mod", .5, .6, 110, TextLook(arc = -100.0, gap = .3, stroke = TextStroke("#5591E0", 12.0, .6))),
                word("BANNER", .5, .76, 100, TextLook(gap = .2, plate = TextPlate("#E5392E", 1.0, 0.0, 70.0, "banner", 12.0))), word("bolo", .5, .9, 90, TextLook(plate = TextPlate("#FFFFFF", 1.0, 40.0, 20.0, "speech", 40.0))).copy(color = "#111111")),
            listOf(word("typing doori", .5, .3, 110, TextLook(gap = .2, inSeconds = 1.4)).copy(anim = "type"), word("सोना चमक", .5, .5, 130, TextLook(gap = .1)).copy(color = "gold"), word("ghoom", .5, .7, 120, TextLook(gap = .3, turn = 25.0, glow = TextGlow())))
        )
        out.resolve("words.json").writeText(Timeline(format = "9:16", clips = pages.map { Clip("@0.jpg", duration = 1.5, motion = "none", adjust = mapOf("brightness" to -.3)) },
            words = pages.flatMapIndexed { k, list -> list.map { TextBlock(it, k * 1.5, 1.5) } }).toReel().toJson())
        out.resolve("words.txt").writeText(listOf("roop", "doori", "rekha", "chaal").mapIndexed { k, n -> "$n ${k * 1.5} 1.5" }.joinToString("\n"))
        // Art: har kism ki parat wale 92 roop, aur mude / doori / typing / Hindi wale chaar
        val kinds = TextArts.ALL.groupBy { one -> TextArt.parse(one.art).joinToString("") { l -> "${l.kind}${if (l.kind in "tbp") l.v(if (l.kind == 't') 9 else 0).toInt() + (if (l.kind == 't') l.size.toInt() else 0) else 0}${if (l.v(2) > 0) "~" else ""}${l.ink.kind}" } }.values.map { it.first() }
        val picked = (kinds + TextArts.ALL.filterIndexed { i, _ -> i % 7 == 3 }).distinct().take(92)
        fun art(text: String, x: Double, y: Double, size: Int, one: TextArts.One, more: (TextLook) -> TextLook = { it }) = TextArts.wear(word(text, x, y, size, TextLook()), one).styled(more)
        val sheets = picked.chunked(24).mapIndexed { k, l -> l.mapIndexed { i, one -> art(if (i % 5 == 4) "कला" else "ArtX", .15 + i % 4 * .235, .07 + i / 4 * .155, 100, one) } +
            if (k == 3) listOf(art("mudi hui kala", .5, .86, 90, TextArts.ALL.first { it.id == 33 }) { it.copy(arc = 90.0) }) else emptyList() }
        out.resolve("arts.json").writeText(Timeline(format = "9:16", clips = sheets.map { Clip("@0.jpg", duration = 1.0, motion = "none", adjust = mapOf("brightness" to -.4)) }, words = sheets.flatMapIndexed { k, l -> l.map { TextBlock(it, k * 1.0, 1.0) } }).toReel().toJson())
        out.resolve("arts.txt").writeText(sheets.indices.joinToString("\n") { "p$it ${it * 1.0} 1.0" })
        // naye transitions: har aakar, kinara, chaal, roop aur parat kam se kam ek baar; har clip par ek naya filter
        val seen = HashSet<String>(); val some = JoinPro.LIST.filter { r -> listOf("f" + r.field, "e" + r.edge[7], "m" + r.move, "l" + r.look, "o" + r.over).filter(seen::add).isNotEmpty() }
        out.resolve("jpro.json").writeText(Timeline(format = "9:16", clips = (0..some.size).map { i -> Clip(if (i % 2 == 0) "@0.jpg" else "@1.jpg", duration = 1.0, motion = "none", filter = FilterPro.LIST[(i * 7) % FilterPro.LIST.size].id, transition = if (i == 0) "" else some[i - 1].id, transitionSeconds = .8) }).toReel().toJson())
        out.resolve("jpro.txt").writeText(some.mapIndexed { i, r -> "${r.id.drop(2)} ${i + .6} .8" }.joinToString("\n")); println("JPRO ${some.size}")
        // filter / Adjust ki pattiyan: main par, sab par, ek ke upar ek, clip ke jod ke aar-paar
        val strip = listOf(Fx("look:bw", .5, 1.0), Fx("look:f_teal_and_orange", 1.5, 2.0, .7, true), Fx("look:", 3.0, 1.5, adjust = mapOf("contrast" to .4, "saturation" to -.5)), Fx("look:golden", 4.5, 2.0, 1.0, true, mapOf("brightness" to .2)), Fx("look:f_neon_night", 5.0, 2.5), Fx("vhs", 6.0, 1.0))
        out.resolve("strip.json").writeText(Timeline(format = "9:16", clips = (0 until 4).map { Clip(if (it % 2 == 0) "@0.jpg" else "@1.jpg", duration = 2.0, motion = "none", filter = if (it == 3) "cool" else "") }, overlays = listOf(Overlay("@3.jpg", 0.0, 8.0, x = .75, y = .2, width = .35)), fx = strip).toReel().toJson())
        out.resolve("strip.txt").writeText((0 until 8).joinToString("\n") { "s$it ${it * 1.0} 1.0" })
        // text par keyframe aur mask: chaal, gol mask, ulta mask, chalta mask, samooh ka ghoomna, dono saath
        fun k(vararg v: Key) = Keys.write(v.toList())
        val round = Mask("circle", x = .5, y = .5, w = .5, h = .3, feather = .3); val slab = Mask("rectangle", x = .5, y = .5, w = .4, h = 1.2)
        val held = listOf(
            listOf(TextBlock(word("KEYFRAME", .4, .4, 130, TextLook()), 0.0, 1.5, keys = k(Key(0.0, x = -.2, scale = .4, turn = -40.0, alpha = .3, ease = "cubeinout"), Key(1.2, x = .15, y = .2, scale = 1.3, turn = 15.0)))),
            listOf(TextBlock(word("GOL MASK\nदूसरी पंक्ति", .5, .35, 150, TextLook()), 1.5, 1.5, mask = round.write())),
            listOf(TextBlock(word("ULTA MASK", .55, .6, 150, TextLook(plate = TextPlate("#E5392E", 1.0, 20.0, 30.0, "", 10.0))), 3.0, 1.5, mask = slab.copy(reverse = true, turn = 20.0).write())),
            listOf(TextBlock(word("CHALTA MASK", .5, .5, 140, TextLook()), 4.5, 1.5, mask = MaskKeys.add(MaskKeys.add(slab.copy(w = .02).write(), 0.0, slab.copy(w = .02)), 1.2, slab.copy(w = 2.2)))),
            listOf(.4, .55).map { y -> TextBlock(word(if (y < .5) "DO PANKTI" else "ek samooh", .5, y, 120, TextLook()), 6.0, 1.5, group = "g", keys = k(Key(0.0, turn = -30.0), Key(1.3, turn = 30.0, scale = .7))) },
            listOf(TextBlock(word("DONO SAATH", .5, .3, 130, TextLook(stroke = TextStroke("#FF2D87", 14.0))), 7.5, 1.5, mask = round.copy(h = .12, w = .6).write(), keys = k(Key(0.0), Key(1.3, y = .4, turn = 90.0)))))
        out.resolve("wkeys.json").writeText(Timeline(format = "9:16", clips = held.map { Clip("@0.jpg", duration = 1.5, motion = "none", adjust = mapOf("brightness" to -.3)) }, words = held.flatten()).toReel().toJson())
        out.resolve("wkeys.txt").writeText(held.indices.joinToString("\n") { "w$it ${it * 1.5} 1.5" })
        // text ka blend: paanchon, shaded pankti ke saath; aakhri par keyframe aur mask bhi, ek saath do text alag blend ke
        val mixed = org.droidhubworld.timeline.model.Blend.IDS.drop(1).mapIndexed { i, id -> TextBlock(word("BLEND", .5, .45, 260, TextLook()).copy(color = if (i % 2 == 0) "#FFD60A" else "#5591E0"), i * 1.0, 1.0, blend = id) } +
            TextBlock(word("CHAAL", .5, .35, 220, TextLook()), 5.0, 1.0, keys = k(Key(0.0, turn = -20.0), Key(.9, turn = 20.0, y = .2)), mask = slab.copy(w = .9).write(), blend = "overlay") + TextBlock(word("seedha", .5, .8, 150, TextLook()), 5.0, 1.0, lane = 1) + TextBlock(word("NEECHE", .5, .8, 200, TextLook(under = true)), 0.0, 1.0, lane = 1, blend = "multiply")
        out.resolve("wblend.json").writeText(Timeline(format = "9:16", clips = (0 until 6).map { Clip(if (it % 2 == 0) "@0.jpg" else "@1.jpg", duration = 1.0, motion = "none") }, words = mixed).toReel().toJson())
        out.resolve("wblend.txt").writeText((0 until 6).joinToString("\n") { "b$it ${it * 1.0} 1.0" })
        // Adjust ke naye hisse: Hue, Fade, Graphs, pahiye main clip par; phir wahi overlay photo aur video par, aur overlay video ka Motion blur
        val curve = org.droidhubworld.timeline.model.Grade().withCurve(0, listOf(org.droidhubworld.timeline.model.Dot(0.0, .1), org.droidhubworld.timeline.model.Dot(.4, .25), org.droidhubworld.timeline.model.Dot(1.0, .9))).withCurve(1, listOf(org.droidhubworld.timeline.model.Dot(0.0, 0.0), org.droidhubworld.timeline.model.Dot(.5, .7), org.droidhubworld.timeline.model.Dot(1.0, 1.0))).write()
        val wheel = org.droidhubworld.timeline.model.Grade().withWheel(0, org.droidhubworld.timeline.model.Wheel(-.4, .3, .1)).withWheel(2, org.droidhubworld.timeline.model.Wheel(.5, -.2, -.1)).write()
        val tuned = listOf(mapOf("hue" to .8) to "", mapOf("hue" to -.6, "saturation" to .4) to "", mapOf("fade" to 1.0) to "", mapOf("fade" to .5, "contrast" to .4, "blackPoint" to -.4) to "", mapOf("brightness" to .1) to curve, emptyMap<String, Double>() to wheel)
        val still = tuned.mapIndexed { i, (a, g) -> Overlay("@3.jpg", 6.0 + i, 1.0, x = .5, y = .5, width = .7, adjust = a, grade = g, mask = if (i == 4) round.copy(w = .8, h = .8).write() else "") }
        val film = listOf(mapOf("motionBlur" to .9) to "", mapOf("hue" to .7, "fade" to .5) to "", emptyMap<String, Double>() to curve, mapOf("motionBlur" to .6, "contrast" to .3) to wheel)
            .mapIndexed { i, (a, g) -> Overlay("@2.mp4", 12.0 + i * 1.5, 1.5, x = .5, y = .5, width = .8, adjust = a, grade = g) }
        out.resolve("tune.json").writeText(Timeline(format = "9:16", clips = tuned.mapIndexed { i, (a, g) -> Clip(if (i % 2 == 0) "@0.jpg" else "@1.jpg", duration = 1.0, motion = "none", adjust = a, grade = g) } +
            Clip("@0.jpg", duration = 6.0, motion = "none") + Clip("@1.jpg", duration = 6.0, motion = "none"), overlays = still + film).toReel().toJson())
        out.resolve("tune.txt").writeText(((0 until 12).map { "${if (it < 6) "m" else "o"}${it % 6} ${it * 1.0} 1.0" } + (0 until 4).map { "v$it ${12.0 + it * 1.5} 1.5" }).joinToString("\n"))
        // user ka project (29 disambar): photo ki pattiyan, 0.1 / 0.2 second wali bhi, sab jod (3.0) par khatm; aakhri layer kaali aur sabse aage
        val bands = listOf(0.0, .6, 1.2, 1.8, 2.4, 2.8, 2.9).mapIndexed { i, at -> Overlay("@3.jpg", at, 3.0 - at, x = .5, y = .5, width = 1.0, lane = i, animIn = if (i < 5) "a_zoompulse" else "", place = "0.0,0.0,180.0,0,0", mask = slab.copy(y = .9 - i * .13, h = .14).write()) }
        val dark = Overlay("@1.jpg", 3.0, 1.5, x = .5, y = .5, width = .5, lane = 8, adjust = mapOf("blackPoint" to 1.0), grade = org.droidhubworld.timeline.model.Grade().withCurve(0, listOf(org.droidhubworld.timeline.model.Dot(0.0, 0.0), org.droidhubworld.timeline.model.Dot(1.0, 0.0))).write())
        out.resolve("bands.json").writeText(Timeline(format = "9:16", clips = listOf(Clip("@0.jpg", duration = 3.0, motion = "none", adjust = mapOf("brightness" to -.5)), Clip("@1.jpg", duration = 2.0, motion = "none", rotate = 180)), overlays = bands + dark).toReel().toJson())
        out.resolve("bands.txt").writeText("s0 0.0 1.2\ns1 1.2 1.2\nshort 2.4 0.6\njoint 2.88 0.24\ndark 3.2 1.2\nend 4.5 0.4")
        // cover: export ke pehle 0.1 second me, phir asli video
        out.resolve("cover.json").writeText(Timeline(format = "9:16", clips = listOf(Clip("@0.jpg", duration = 2.0, motion = "none")), cover = org.droidhubworld.timeline.model.Cover("@1.jpg", 1.0)).toReel().toJson())
        out.resolve("cover.txt").writeText("cover 0.0 0.1\nbaad 0.12 1.0")
        // Vibrance, overlay par HSL, Background Fit
        val shades = listOf(mapOf("vibrance" to 1.0), mapOf("vibrance" to -1.0), mapOf("hsl0h" to .8, "hsl1s" to .7, "hsl5l" to -.6, "vibrance" to .5))
        out.resolve("four.json").writeText(Timeline(format = "9:16", clips = shades.map { Clip("@1.jpg", duration = 1.0, motion = "none", adjust = it) } + Clip("@0.jpg", duration = 3.0, motion = "none") + Clip("@1.jpg", duration = 1.0, motion = "p_background_fit") + Clip("@0.jpg", duration = 3.0, motion = "none"),
            overlays = shades.mapIndexed { i, a -> Overlay("@3.jpg", 3.0 + i, 1.0, x = .5, y = .5, width = .7, adjust = a, mask = if (i == 1) round.copy(w = .8, h = .8).write() else "") } + Overlay("@3.jpg", 7.0, 1.0, x = .5, y = .5, width = .7, motion = "p_background_fit") + Overlay("@2.mp4", 8.0, 2.0, x = .5, y = .5, width = .8, adjust = shades[2])).toReel().toJson())
        out.resolve("four.txt").writeText((0 until 8).joinToString("\n") { "f$it $it.0 1.0" } + "\nvid 8.0 2.0")
        // Arrange layers: effect overlay ke beech (`Fx.level`); scene ka jod 3.0 par, effect uske paar; video overlay, blend, neeche / upar text
        val wall = listOf(Overlay("@3.jpg", 0.0, 4.0, width = .9, lane = 0), Overlay("@1.jpg", 0.0, 4.0, x = .3, y = .72, width = .5, lane = 1), Overlay("@0.jpg", 1.0, 3.0, x = .72, y = .3, width = .4, lane = 2, blend = "screen"),
            Overlay("@2.mp4", 4.0, 4.0, width = .9, lane = 0), Overlay("@1.jpg", 4.0, 4.0, x = .3, y = .72, width = .5, lane = 1))
        val between = listOf(Fx("wall3d", 0.0, 1.5, level = 1), Fx("vhs", 1.5, 2.5, level = 2), Fx("p_golden_glitter", 2.0, 2.0, level = 1), Fx("waterfloor", 4.0, 2.0, level = 1), Fx("look:bw", 5.0, 3.0, level = 1), Fx("bwclassic", 6.5, 1.5), Fx("vivid", 7.0, 1.0, level = 2))
        fun name(text: String, y: Double, under: Boolean) = TextBlock(TextItem(text, "yellow", "none", 150).styled { it.copy(x = .5, y = y, under = under) }, 0.0, 8.0)
        out.resolve("stack.json").writeText(Timeline(format = "9:16", clips = listOf(Clip("@0.jpg", duration = 3.0, motion = "none"), Clip("@1.jpg", duration = 5.0, motion = "none")), overlays = wall, fx = between, words = listOf(name("NEECHE", .4, true), name("UPAR", .9, false))).toReel().toJson())
        out.resolve("stack.txt").writeText("wall 0.0 1.0\nblend 1.0 0.5\nvhs 1.5 0.5\nglit 2.0 0.95\njod 3.05 0.9\nwater 4.0 1.0\nbw 5.0 1.0\nmain 6.0 1.0\nupar 7.0 1.0")
        // sticker par mask (thehra, ulta, chalta) aur blend
        val stuck = listOf(Overlay("sticker:fire", 0.0, 1.5, width = .7, mask = round.copy(w = .8, h = .8).write()), Overlay("sticker:crown", 1.5, 1.5, width = .7, mask = slab.copy(reverse = true, turn = 30.0).write()),
            Overlay("sticker:fire", 3.0, 1.5, width = .7, mask = MaskKeys.add(MaskKeys.add(slab.write(), 0.0, slab.copy(w = .1)), 1.2, slab.copy(w = 1.5))), Overlay("sticker:crown", 4.5, 1.5, width = .7, blend = "multiply"), Overlay("sticker:bell", 6.0, 1.5, width = .7, blend = "screen"))
        out.resolve("stk.json").writeText(Timeline(format = "9:16", clips = stuck.map { Clip("@1.jpg", duration = 1.5, motion = "none") }, overlays = stuck).toReel().toJson())
        out.resolve("stk.txt").writeText(stuck.indices.joinToString("\n") { "k$it ${it * 1.5} 1.5" })
        // nayi animations: main clip par aate aur jaate, phir kuchh overlay par
        val open = org.droidhubworld.timeline.model.AnimPro.IDS; val duo = open.chunked(2); val small = open.filterIndexed { i, _ -> i % 5 == 2 }
        out.resolve("anims.json").writeText(Timeline(format = "9:16", clips = duo.mapIndexed { i, d -> Clip(if (i % 2 == 0) "@0.jpg" else "@1.jpg", duration = 2.0, motion = "none", animIn = d[0], animOut = d.getOrElse(1) { "" }, animSeconds = 1.0) } + small.map { Clip("@0.jpg", duration = 1.0, motion = "none", adjust = mapOf("brightness" to -.4)) },
            overlays = small.mapIndexed { i, id -> Overlay("@3.jpg", duo.size * 2.0 + i, 1.0, x = .5, y = .5, width = .6, animIn = id, animSeconds = 1.0) }).toReel().toJson())
        out.resolve("anims.txt").writeText((open.mapIndexed { i, id -> "${id.drop(2)} ${i * 1.0} 1.0" } + small.mapIndexed { i, id -> "o_${id.drop(2)} ${duo.size * 2.0 + i} 1.0" }).joinToString("\n"))
        // templates: ek panne par 12, chhote; har panna 3 second
        val pagesT = TextTemplates.ALL.chunked(12)
        out.resolve("tpls.json").writeText(Timeline(format = "9:16", clips = pagesT.map { Clip("@0.jpg", duration = 3.0, motion = "none", adjust = mapOf("brightness" to -.4)) },
            words = pagesT.flatMapIndexed { k, l -> l.flatMapIndexed { i, t -> t.items("9:16").map { w -> TextBlock(w.copy(size = (w.size * .32).toInt()).styled { z -> z.copy(x = (i % 3 + .5) / 3 + (z.x!! - .5) * .32, y = (i / 3 + .5) / 4 + (z.y!! - t.y) * .32) }, k * 3.0, 3.0) } } }).toReel().toJson())
        out.resolve("tpls.txt").writeText(pagesT.indices.joinToString("\n") { "p$it ${it * 3.0} 3.0" })
        val pair = listOf("@0.jpg", "@1.jpg"); val three = listOf("@0.jpg", "@1.jpg", "@3.jpg")
        save("all", Looks.ALL.filter { (!it.person || it.id == "cutin") && it.id != "write" }.map { Triple(it.id, pair, if (it.id in setOf("double", "blackbars", "velocity")) 0.0..3.2 else null) } + Triple("shards", listOf("@0.jpg", "@2.mp4"), null))
        save("people", Looks.ALL.filter { it.person && it.id != "cutin" }.map { Triple(it.id, three, 0.0..3.2) } + Triple("wordbehind", listOf("@2.mp4"), 0.0..2.2))
    }
}
