package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.Blueprint.FPS
import org.droidhubworld.timeline.model.Blueprint.H
import org.droidhubworld.timeline.model.Blueprint.W
import org.droidhubworld.timeline.ui.mobile.*
import kotlin.math.*
import kotlin.random.Random
import kotlin.test.*

/** "Video dekhkar banao" ka dimaag: banayi hui reel, jiske hisse pehle se pata hain. */
class BlueprintTest {
    /** Badi rang-birangi duniya; `view` = usme se kaunsa hissa dikhe. */
    private class World(seed: Int, val grey: Boolean = false) { val blobs = Random(seed).let { r -> List(60) { listOf(r.nextDouble(-1.0, 2.0), r.nextDouble(-1.0, 2.0), r.nextDouble(.05, .22), r.nextDouble(), r.nextDouble(), r.nextDouble()) } }; val base = Random(seed * 7).let { r -> List(3) { r.nextDouble(.1, .9) } }
        fun rgb(x: Double, y: Double): Triple<Double, Double, Double> { var c = Triple(base[0], base[1], base[2]); for (b in blobs) if (hypot(x - b[0], (y - b[1]) * 1.7) < b[2]) c = Triple(b[3], b[4], b[5]); if (grey) { val g = (c.first + c.second + c.third) / 3; c = Triple(g, g, g) }; return c } }
    private class View(val x: Double = 0.0, val y: Double = 0.0, val zoom: Double = 1.0)
    private fun paint(w: World, v: View, mix: Pair<World, Double>? = null, veil: Double = -1.0, power: Double = 0.0, noise: Random = Random(1)) = IntArray(W * H) { i ->
        fun at(w: World): Triple<Double, Double, Double> { var r = 0.0; var g = 0.0; var b = 0.0; for (k in 0..3) { val u = ((i % W + (k % 2) * .5 + .25) / W - .5) / v.zoom + .5 + v.x; val t = ((i / W + (k / 2) * .5 + .25) / H - .5) / v.zoom + .5 + v.y; val c = w.rgb(u, t); r += c.first; g += c.second; b += c.third }; return Triple(r / 4, g / 4, b / 4) }
        var c = at(w); if (mix != null) { val o = at(mix.first); val k = mix.second; c = Triple(c.first * (1 - k) + o.first * k, c.second * (1 - k) + o.second * k, c.third * (1 - k) + o.third * k) }
        if (veil >= 0) c = Triple(c.first + (veil - c.first) * power, c.second + (veil - c.second) * power, c.third + (veil - c.third) * power)
        fun b(d: Double) = (d * 255 + noise.nextDouble(-2.0, 2.0)).roundToInt().coerceIn(0, 255)
        (b(c.first) shl 16) or (b(c.second) shl 8) or b(c.third) }
    private fun film(seconds: Double, draw: (Double) -> IntArray) = (0 until (seconds * FPS).roundToInt()).map { Blueprint.Frame(it / FPS.toDouble(), draw(it / FPS.toDouble())) }

    /** Editing app ki screen: upar chhota preview, neeche sapaat gehri patti me chhote button. */
    private fun panel(w: World, t: Double) = paint(w, View(x = t * .02)).also { p -> for (y in 0 until H) for (x in 0 until W) if (y >= 44 || x < 8 || x >= 40) p[y * W + x] = if (y in 52..56 && x % 12 < 7) 0x9a7a60 else if (y == 78 && x % 8 < 2) 0xcccccc else 0x141414 }

    /** Asli tasveer jaisi bareeki (banayi duniya sapaat hoti hai); daane tasveer ke saath thahre. */
    private fun real(p: IntArray) = p.also { for (i in p.indices) { val g = (i * 7919 % 23) - 11; val (r, a, b) = listOf(16, 8, 0).map { ((p[i] shr it and 255) + g).coerceIn(0, 255) }; p[i] = (r shl 16) or (a shl 8) or b } }

    @Test fun skipsEditingAppScreens() {
        val a = World(5); val b = World(9)
        val f = film(20.0) { t -> if (t < 4 || t >= 17) real(paint(a, View(x = (t % 17) * .05))) else panel(if (t < 9) a else b, t) }
        val l = Blueprint.lesson(f); assertTrue(l.yes); assertEquals(0, l.made!!.first); assertTrue(l.made!!.last in 44..49, "${l.made}"); assertEquals(1, Blueprint.read(f.subList(0, l.made!!.last + 1)).size)
        // nateeja sirf aakhir me; kahin nahi; aur seedhi reel
        val late = Blueprint.lesson(film(16.0) { t -> if (t < 12) panel(a, t) else real(paint(b, View(x = (t - 12) * .05))) }); assertTrue(late.made!!.first in 142..147, "${late.made}")
        Blueprint.lesson(film(10.0) { panel(a, it) }).let { assertTrue(it.yes); assertNull(it.made) }
        assertFalse(Blueprint.lesson(film(12.0) { t -> real(paint(if (t < 6) a else b, View(x = t * .02))) }).yes)
        // raat ka ek hissa reel ko tutorial na bana de
        assertFalse(Blueprint.lesson(film(12.0) { t -> if (t < 3) paint(a, View(), veil = .05, power = 1.0) else real(paint(b, View(x = t * .02))) }).yes)
    }

    @Test fun readsTheStepsOfATutorial() {
        val en = org.droidhubworld.timeline.host.EditorLabels()
        fun screen(t: Double, vararg l: Triple<String, Double, Double>) = TutorialSteps.Screen(t, l.map { (s, x, y) -> TutorialSteps.Line(s, x, y, .2, .02) })
        val bar = arrayOf(Triple("Remove BG", .4, .96), Triple("Overlay", .6, .96), Triple("Mask", .8, .96))
        val s = TutorialSteps.read(listOf(screen(1.0, *bar), screen(2.0, Triple("Applying", .1, .45), Triple("Remove background", .4, .45), *bar), screen(3.0, Triple("Templates Fonts Styles", .1, .7)),
            screen(5.0, Triple("People are searching fade in", .15, .03), Triple("Cancel", .85, .03)), screen(6.0, Triple("3d", .15, .6), Triple("Cancel", .85, .6)), screen(7.0, Triple("3d sco", .15, .6), Triple("Cancel", .85, .6)),
            screen(8.0, Triple("3d scolling", .15, .6), Triple("Cancel", .85, .6), Triple("3D Scroller", .1, .8), Triple("Moving Road", .4, .8)), screen(12.0, Triple("player3", .15, .6), Triple("Cancel", .85, .6), Triple("Player 3", .1, .78)),
            screen(20.0, Triple("Arrange layers", .4, .7)), screen(21.0, Triple("player3", .15, .6), Triple("Cancel", .85, .6)))) { en.sameOption(it) }
        println("STEPS " + s.joinToString("\n")); assertEquals(listOf("Remove background", "Text", "3D Scroller", "Player 3", "Arrange layers"), s.map { it.theirs })
        assertEquals("l_roll", s[2].id); assertEquals(Recipes.Kind.WALL, Recipes.of(s)); assertEquals(Recipes.Kind.ROLL, Recipes.of(s.filter { it.theirs != "Player 3" })); assertTrue(s[3].have == TutorialSteps.Have.YES && "3D wall" in s[3].ours, s[3].ours)
    }

    /** Preview: insaan ke peechhe text me kata insaan main video ka hi frame le; alag pal, aawaz, ya doosri file ho to nahi. */
    @Test fun cutPersonSharesTheMainFrame() {
        val t = Recipes.build(Recipes.Kind.ROLL, listOf(Collage.Piece(Clip("me.mp4", start = 2.0, duration = 9.0), 9f / 16)), "HELLO", 5.0); val o = t.overlays[0]
        for (at in listOf(0.0, 1.3, t.totalSeconds - .05)) assertEquals(2.0, org.droidhubworld.timeline.ui.twinStart(t, o, at), "$at")
        for (x in listOf(o.copy(from = o.from + .2), o.copy(volume = 1.0), o.copy(source = "b.mp4"), o.copy(chroma = "00b140:50"), o.copy(mask = "rectangle:0.5,0.5,0.5,0.5"), o.copy(speed = 2.0), o.copy(blend = "screen"))) assertNull(org.droidhubworld.timeline.ui.twinStart(t, x, 1.3), "$x")
    }

    /** Safed kinara aur frame wali tasveer bhi main video ke frame se: alag player khulne tak khaali na dikhe. */
    @Test fun framedCardSharesTheMainFrame() { val t = Recipes.build(Recipes.Kind.FRAME, listOf(Collage.Piece(Clip("me.mp4", start = 2.0, duration = 9.0), 9f / 16)), "", 5.0); val (band, white, card) = t.overlays
        for (o in listOf(white, card)) assertEquals(t.clips[1].start, org.droidhubworld.timeline.ui.twinStart(t, o, o.start + .4)); assertNull(org.droidhubworld.timeline.ui.twinStart(t, band, .4)) }

    /** Do mask ke beech: insaan jitna khiska / bada hua utna hi beech me; bilkul alag ho to bharosa nahi. */
    @Test fun maskEdgeMovesBetweenTwoCuts() {
        fun man(cx: Double, cy: Double, k: Double) = MatteFlow.small { x, y -> val u = (x + .5) / W - cx; val v = (y + .5) / H - cy; if (hypot(u / (.18 * k), v / (.3 * k)) < 1 || hypot(u / (.09 * k), (v + .34 * k) / (.07 * k)) < 1) 255 else 0 }
        val m = assertNotNull(MatteFlow.move(man(.45, .55, 1.0), man(.53, .58, 1.0))); assertEquals(.08, m.x, .015); assertEquals(.03, m.y, .015); assertEquals(1.0, m.zoom, .04)
        for (f in listOf(0.0, .25, .5, 1.0)) { val (a, b) = MatteFlow.lay(m, f); fun put(l: MatteFlow.Lay, x: Double) = .5 + (x - .5) * l.size + l.x   // dono mask usi jagah milte hain
            assertEquals(.45 + .08 * f, put(a, .45), .02); assertEquals(put(a, .45), put(b, .53), .02) }
        assertNull(MatteFlow.move(man(.2, .5, 1.0), man(.8, .5, 1.0))); assertEquals(Triple(6, 7, 0.0), MatteFlow.at(.75)); assertEquals(.5, MatteFlow.at(.8125).third, 1e-6)
    }

    /** Tutorial poora app ki screen: player ka hissa alag, neeche ke kadam alag, aur shuru me chala bana hua video. */
    @Test fun playerAndStepsAreas() {
        val w = Blueprint.W; val h = Blueprint.H
        // player: y 14..37, x 2..45; neeche timeline ki patti jo 4 s par ek jhatke me badalti hai
        val f = List(12 * 12) { k -> Blueprint.Frame(k / 12.0, IntArray(w * h) { i -> val x = i % w; val y = i / w
            if (y in 14..37 && x in 2..45) { val v = (90 + 80 * kotlin.math.sin((x + k) * .5) * kotlin.math.cos(y * .4)).toInt().coerceIn(0, 255); (v shl 16) or (v shl 8) or v } else if (y in 50..62 && k >= 48) 0x808080 else 0x141414 }) }
        fun line(t: String, x: Double, y: Double) = TutorialSteps.Line(t, x, y, .1, .016)
        val screens = List(12) { TutorialSteps.Screen(it.toDouble(), listOf(line("Export", .8, .06), line("00:0${it % 10} / 00:09", .1, .5), line("Add overlay", .4, .25))) }
        val stage = TutorialSteps.stage(screens)!!; assertTrue(stage.start in .06..0.12 && stage.endInclusive in .42..0.5, "$stage")
        val box = Blueprint.player(f, stage.start, stage.endInclusive)!!; assertEquals(14.0 / h, box.y, .03); assertEquals(24.0 / h, box.h, .04); assertEquals(44.0 / w, box.w, .06)
        assertEquals(0 until 48, Blueprint.opening(f, box)); assertTrue(TutorialSteps.read(screens) { null }.isEmpty(), "player ke andar ka shabd kadam nahi")
        assertNull(TutorialSteps.stage(screens.map { s -> TutorialSteps.Screen(s.t, s.lines.take(1)) }))
    }

    /** "Diary frame" wala tutorial: roop pehchana jaye, safed kinara tasveer ke theek peechhe aur usi chaal se. */
    @Test fun framedPhotoTutorial() {
        fun step(n: String, searched: Boolean = false, id: String = "") = TutorialSteps.Step(n, "", TutorialSteps.Have.YES, 1.0, searched, id)
        assertEquals(Recipes.Kind.FRAME, Recipes.of(listOf(step("Overlay"), step("Position and rotate"), step("Diary Frame", true), step("Blur", true, "blur"))))
        assertNull(Recipes.of(listOf(step("Overlay"), step("Diary Frame", true))))
        for (src in listOf("me.mp4", "me.jpg")) { val t = Recipes.build(Recipes.Kind.FRAME, listOf(Collage.Piece(Clip(src, start = if (src == "me.jpg") 0.0 else 2.0, duration = 9.0), 9f / 16)), "", 5.0); val (band, white, card) = t.overlays
            assertEquals(5.0, t.totalSeconds, .11); assertEquals(t.clips[0].duration, card.start, 1e-6); assertEquals(white.keys, card.keys); assertTrue(white.width > card.width && white.lane < card.lane && band.start == 0.0)
            assertEquals(if (src == "me.jpg") 0.0 else 2.0 + card.start, card.from, 1e-6); assertEquals("blur", t.clips[1].motion) }
        val en = org.droidhubworld.timeline.host.EditorLabels(); assertEquals("sound", en.sameOption("Camera clic")?.id); assertEquals("blur", en.sameOption("Blur")?.id); assertEquals("p_retro_photo_frame", en.sameOption("Diary Frame")?.id)
    }

    /** Dhundhla mask tasveer ki asli rekha par aa jaye, aur bahar ki halki lakeer na rahe. */
    @Test fun maskEdgeFollowsThePicture() {
        val w = 64; val h = 96; fun pic(n: Int) = IntArray(w * n * h * n) { i -> if (i % (w * n) < 30.5 * n) 0x204020 else 0xE8E8F0 }
        val soft = FloatArray(w * h) { i -> ((36f - i % w) / 10).coerceIn(0f, 1f) }   // 26..36 tak dheere-dheere; asli kinara 30.5
        val out = MatteEdge.refine(pic(1), soft, w, h, pic(2), 2 * w, 2 * h); val row = List(2 * w) { out[h * 2 * w + it] }
        assertTrue(row.take(52).all { it > 245 }, "${row.take(66)}"); assertTrue(row.drop(66).all { it < 40 }, "${row.drop(56).take(20)}"); assertTrue(row.indexOfFirst { it < 128 } in 58..63, "${row.indexOfFirst { it < 128 }}")
        val flat = MatteEdge.refine(pic(1), FloatArray(w * h) { 1f }, w, h, pic(2), 2 * w, 2 * h); assertTrue(flat.all { it > 250 })
    }

    /** Asli videos ke padhe hue shabd (Mac ka reader): OCR=folder. */
    @Test fun realTutorials() { val dir = java.io.File(System.getenv("OCR")?.takeIf { it.isNotBlank() } ?: return); val en = org.droidhubworld.timeline.host.EditorLabels()
        for (f in dir.listFiles()!!.filter { it.extension == "tsv" }.sorted()) { val all = f.readLines().map { it.split('\t', limit = 3) }.groupBy { it[0].take(3).toInt() - 1.0 }.map { (t, l) -> TutorialSteps.Screen(t, l.map { (_, b, x) -> val (a, c, w, h) = b.split(' ').map(String::toDouble); TutorialSteps.Line(x, a, c, w, h) }) }
            val got = TutorialSteps.read(all) { en.sameOption(it) }; println("MADE ${f.name}: ${Recipes.of(got)} words '${TutorialSteps.typed(all)}'")
            println("TUT ${f.name}: " + got.joinToString(" | ") { "${it.at.toInt()}s ${it.theirs} -> ${it.ours.ifEmpty { "NAHI" }}" }) } }

    @Test fun findsCutsAndMoves() {
        val w = List(5) { World(it + 3) }
        val f = film(9.0) { t -> when { t < 2 -> paint(w[0], View()); t < 3.5 -> paint(w[1], View(x = (t - 2) * .15)); t < 5 -> paint(w[2], View(zoom = 1 + (t - 3.5) * .12)); t < 7 -> paint(w[3], View(x = -(t - 5) * .12)); else -> paint(w[4], View(y = .05 * sin(t * 25), x = .06 * sin(t * 31))) } }
        val s = Blueprint.read(f); println("SHOTS " + s.joinToString("\n"))
        assertEquals(listOf(0.0, 2.0, 3.5, 5.0, 7.0), s.map { (it.start * 10).roundToInt() / 10.0 }); assertEquals(listOf(Blueprint.Move.STILL, Blueprint.Move.RIGHT, Blueprint.Move.IN, Blueprint.Move.LEFT, Blueprint.Move.SHAKY), s.map { it.move }); assertTrue(s.take(4).all { it.photo }); assertTrue(s.all { it.join == Blueprint.Join.CUT })
        assertEquals(listOf(Ideas.Idea(Ideas.Kind.MOTION, "in")), Ideas.of(s[2]))
    }
    @Test fun findsSoftJoinsAndFlashes() {
        val w = List(4) { World(it + 20) }; val bw = World(40, grey = true)
        val f = film(10.0) { t -> when { t < 1.8 -> paint(w[0], View()); t < 2.4 -> paint(w[0], View(), w[1] to (t - 1.8) / .6); t < 4 -> paint(w[1], View()); t < 4.4 -> paint(w[1], View(), veil = 0.0, power = (t - 4) / .35); t < 4.6 -> paint(w[2], View(), veil = 0.0, power = 1.0); t < 5 -> paint(w[2], View(), veil = 0.0, power = 1 - (t - 4.6) / .35)
            t >= 6.0 && t < 6.1 -> paint(w[2], View(), veil = 1.0, power = 1.0); t < 7.5 -> paint(w[2], View()); else -> paint(bw, View()) } }
        val s = Blueprint.read(f); println("SOFT " + s.joinToString("\n"))
        assertEquals(4, s.size); assertEquals(listOf(Blueprint.Join.CUT, Blueprint.Join.DISSOLVE, Blueprint.Join.BLACK, Blueprint.Join.CUT), s.map { it.join }); assertEquals(1, s[2].flashes)
        assertTrue(Ideas.Idea(Ideas.Kind.JOIN, "dissolve") in Ideas.of(s[1]) && Ideas.Idea(Ideas.Kind.EFFECT, "whiteflash") in Ideas.of(s[2]) && Ideas.Idea(Ideas.Kind.FILTER, "bw") in Ideas.of(s[3])); for (i in s.flatMap(Ideas::of)) when (i.kind) { Ideas.Kind.JOIN -> assertTrue(i.id in Transitions.ALL); Ideas.Kind.MOTION, Ideas.Kind.EFFECT -> assertTrue((i.id in Effects.IDS + Effects.BEAT), i.id); Ideas.Kind.FILTER -> assertTrue(i.id in Filters.IDS); Ideas.Kind.ANIM -> Unit }
    }
    /** Chalte camere aur bareek duniya me kataav: seedha farak har frame me bada hota hai. */
    @Test fun cutsInsideMovingShots() {
        class Dots(seed: Int) { val g = Random(seed).let { r -> List(120 * 200) { r.nextDouble() } }; val tint = Random(seed).nextDouble(.3, 1.0) }
        fun draw(d: Dots, x: Double) = IntArray(W * H) { i -> val u = (i % W) + x * W; val a = u.toInt(); val k = u - a; val q = (d.g[(i / W) * 120 + a] * (1 - k) + d.g[(i / W) * 120 + a + 1] * k) * 200; ((q * d.tint).toInt() shl 16) or (q.toInt() shl 8) or (q * (1.2 - d.tint)).toInt().coerceIn(0, 255) }
        val w = List(3) { Dots(it + 4) }; val f = film(3.0) { t -> draw(w[t.toInt()], (t % 1) * .45) }; val s = Blueprint.read(f); assertEquals(listOf(0.0, 1.0, 2.0), s.map { (it.start * 10).roundToInt() / 10.0 }, "$s"); assertTrue(s.all { it.move == Blueprint.Move.RIGHT && it.join == Blueprint.Join.CUT }, "$s")
    }
    /** Kinare se khulna = hamara wahi transition; anjaan badlav aur beech me badla rang bhi dikhe. */
    @Test fun wipesAndUnknowns() {
        val w = List(4) { World(it + 60) }; fun join(p: Double, on: (Double, Double, Double) -> Boolean): IntArray { val a = paint(w[0], View()); val b = paint(w[1], View()); return IntArray(W * H) { if (on((it % W + .5) / W, (it / W + .5) / H, p)) b[it] else a[it] } }
        fun reel(on: (Double, Double, Double) -> Boolean) = Blueprint.read(film(4.0) { t -> if (t < 1.7) paint(w[0], View()) else if (t < 2.4) join((t - 1.7) / .7, on) else paint(w[1], View()) })
        for ((id, on) in listOf<Pair<String, (Double, Double, Double) -> Boolean>>("wiperight" to { x, _, p -> x < p }, "wipe" to { x, _, p -> x > 1 - p }, "wipedown" to { _, y, p -> y < p }, "wipeup" to { _, y, p -> y > 1 - p }, "circle" to { x, y, p -> hypot(x - .5, y - .5) < p * .75 })) { val s = reel(on); assertEquals(2, s.size, "$id $s"); assertEquals(Blueprint.Join.WIPE to id, s[1].join to s[1].way); assertEquals(listOf(Ideas.Idea(Ideas.Kind.JOIN, id)), Ideas.of(s[1])) }
        // tukde-tukde me badalna: transition hai, naam nahi pata
        val s = reel { x, y, p -> ((x * 6).toInt() * 7 + (y * 9).toInt() * 13) % 10 < p * 10 }; assertEquals(listOf(Blueprint.Join.CUT, Blueprint.Join.OTHER), s.map { it.join }, "$s"); assertTrue(Ideas.of(s[1]).none { it.kind == Ideas.Kind.JOIN })
        val c = Blueprint.read(film(3.0) { t -> val px = paint(w[2], View()); if (t < 1.5) px else IntArray(px.size) { val v = px[it]; val g = ((v shr 16 and 255) + (v shr 8 and 255) + (v and 255)) / 3; ((g * 1.0).toInt().coerceIn(0, 255) shl 16) or ((g * .8).toInt() shl 8) or (g * .55).toInt() } }); println("RECOLOUR $c"); assertTrue(c.any { it.recolour } || c.size == 2)
    }
    @Test fun findsByAnotherAppsName() {
        val l = org.droidhubworld.timeline.host.EditorLabels(); val t0 = System.nanoTime(); fun first(q: String) = l.findIdeas(q).firstOrNull()?.let { l.ideaName(it).second }
        for ((q, ours) in listOf("Wave Reflection" to "Water reflection", "Player 3" to "3D wall", "cross dissolve" to "Dissolve", "glitch" to null, "whip" to null)) { val got = first(q); println("SAME $q -> $got"); assertNotNull(got); if (ours != null) assertEquals(ours.lowercase(), got.lowercase()) }
        assertTrue(l.findIdeas("zxqv naya effect").isEmpty()); println("SAME ms ${(System.nanoTime() - t0) / 1_000_000}")
        for (i in Ideas.SAME.values) { assertTrue(l.ideaName(i).second.isNotEmpty() && l.ideaName(i).second != i.id, "$i"); val c = Ideas.put(Clip("a.jpg"), listOf(i)); assertTrue(c != Clip("a.jpg")) }
    }
    /** Phone par frame ka samay asamaan aata hai: ghulne ke beech ek frame dobara, agla bada kadam. */
    @Test fun unevenFramesStillDissolve() {
        val w = List(2) { World(it + 20) }; val f = film(4.0) { t -> val u = if ((t * FPS).roundToInt() % 3 == 1) t - 1.0 / FPS else t; if (u < 1.8) paint(w[0], View()) else if (u < 2.3) paint(w[0], View(), w[1] to (u - 1.8) / .5) else paint(w[1], View()) }
        val s = Blueprint.read(f); assertEquals(listOf(Blueprint.Join.CUT, Blueprint.Join.DISSOLVE), s.map { it.join }, "$s")
    }
    private fun need(seconds: Double, photo: Boolean, person: Blueprint.Person = Blueprint.Person.NONE, move: Blueprint.Move = Blueprint.Move.STILL) = Casting.Need(Blueprint.Shot(0.0, seconds, photo, move, Blueprint.Join.CUT, 125.0, .4, person = person))
    private fun still(seed: Int, face: Double = 0.0) = Casting.Media("p$seed.jpg", 0.0, listOf(Blueprint.Frame(0.0, paint(World(seed), View()))), listOf(0.0 to face))
    private fun video(name: String, length: Double, faces: List<Pair<Double, Double>> = emptyList(), draw: (Double) -> IntArray) = Casting.Media(name, length, (0..(length / Casting.STEP).toInt()).map { Blueprint.Frame(it * Casting.STEP, draw(it * Casting.STEP)) }, faces)

    @Test fun picksTheBestMoments() {
        val w = World(5); val blank = World(6)
        // 4..7 second hi saaf hai; baaki andhera
        val v = video("a.mp4", 10.0) { t -> paint(w, View(), veil = 0.0, power = if (t in 4.0..7.0) 0.0 else .93) }
        val near = still(9, .4); val far = still(10); val extra = Casting.Media("dark.jpg", 0.0, listOf(Blueprint.Frame(0.0, paint(blank, View(), veil = 0.0, power = .97))))
        val picks = Casting.choose(listOf(need(2.0, false), need(1.0, true, Blueprint.Person.CLOSE), need(1.0, true)), listOf(extra, far, v, near)); println("PICKS $picks")
        assertEquals(listOf("a.mp4", "p9.jpg", "p10.jpg"), picks.map { it.source }); assertTrue(picks[0].from in 4.0..5.0, "${picks[0]}")
        val twice = Casting.choose(List(3) { need(2.0, false) }, listOf(video("b.mp4", 12.0) { paint(w, View()) })).map { it.from }.sorted(); assertTrue(twice.zipWithNext().all { (a, b) -> b - a >= 1.6 }, "$twice")
        // hissa 1 aur 3 ek hi drishya: wahi video, aur photo video ki jagah nahi
        val again = Casting.choose(List(3) { need(1.5, false) }, listOf(video("d.mp4", 9.0) { paint(w, View()) }, video("e.mp4", 9.0) { paint(World(8), View()) }, still(12)), listOf(0, 1, 0)); assertEquals(again[0].source, again[2].source); assertNotEquals(again[0].source, again[1].source); assertTrue(again.none { it.photo })
        assertEquals(.5, Casting.choose(listOf(need(4.0, false)), listOf(video("c.mp4", 2.0) { paint(w, View()) }))[0].speed)
    }
    @Test fun cutsLandOnBeats() {
        val beats = (0..60).map { .31 + it * .5 }; val t = Casting.onBeats(listOf(1.6, .9, 2.1, 1.4, 1.0), beats, 30.0); println("BEAT ${t.seconds} from ${t.from} on ${t.onBeat}/${t.cuts}")
        assertEquals(4, t.onBeat); var at = 0.0; for (s in t.seconds.dropLast(1)) { at += s; assertTrue(beats.any { abs(it - t.from - at) < .02 }, "$at") }; assertTrue(t.seconds.zip(listOf(1.6, .9, 2.1, 1.4, 1.0)).all { (a, b) -> abs(a - b) <= .5 })
        val messy = Random(3).let { r -> var x = 0.0; List(40) { x += r.nextDouble(.3, 1.4); x } }; assertEquals(0, Casting.onBeats(listOf(1.6, .9, 2.1), messy, 40.0).onBeat); assertEquals(listOf(1.6, .9), Casting.onBeats(listOf(1.6, .9), emptyList(), 0.0).seconds)
    }
    @Test fun buildsTheTimeline() {
        val needs = listOf(need(1.5, false), need(1.0, true).copy(ideas = listOf(Ideas.Idea(Ideas.Kind.MOTION, "in"), Ideas.Idea(Ideas.Kind.JOIN, "dissolve")))); val picks = listOf(Casting.Pick("a.mp4", 3.0, 1.0, false), Casting.Pick("b.jpg", 0.0, 1.0, true))
        val t = Casting.build(needs, picks, Casting.Timing(listOf(1.5, 1.0), .4, 1), "9:16", "s.mp3" to 1.6)
        assertEquals(listOf(1.5, 1.0), t.clips.map { it.duration }); assertEquals("in" to "dissolve", t.clips[1].motion to t.clips[1].transition); assertEquals(2, t.voices.size); assertEquals(2.5, t.voices.sumOf { it.duration }, .01); assertEquals("music", t.shelf["s.mp3"]); assertTrue(t.clips.all { it.volume == 0.0 })
        assertEquals(1.0, Casting.build(needs, picks, Casting.Timing(listOf(1.5, 1.0), 0.0, 0), "9:16").clips[0].volume); assertEquals("16:9", Casting.format(1.7)); assertEquals("9:16", Casting.format(.56))
    }

    /** Upar wale numoone me: 4, 5 = tasveer (zoom, pan), baaki video. Asli reel par andaaza: BLUEPRINT = `ffmpeg -vf fps=12,scale=48:84 -f rawvideo -pix_fmt rgb24` ki file. */
    @Test fun realReel() { for (path in System.getenv("BLUEPRINT")?.split(',') ?: return) { val b = java.io.File(path).readBytes(); val n = W * H * 3
        val t0 = System.nanoTime(); val f = (0 until b.size / n).map { k -> Blueprint.Frame(k / FPS.toDouble(), IntArray(W * H) { i -> fun c(o: Int): Int { return b[k * n + i * 3 + o].toInt() and 255 }; (c(0) shl 16) or (c(1) shl 8) or c(2) }) }
        val l = Blueprint.lesson(f); println("LESSON ${path.substringAfterLast('/')} ${l.yes} ${l.made?.let { "%.1f-%.1f".format(it.first / 12.0, it.last / 12.0) }} of ${f.size / 12}s, app screen ${f.count(Blueprint::screen) * 100 / f.size}%"); if (System.getenv("BP_LESSON") != null) continue
        val s = Blueprint.read(f); val m = s.map { x -> f.minByOrNull { kotlin.math.abs(it.t - x.middle) }!! }; for (i in m.indices) println("NEAR ${i + 1}: " + m.indices.joinToString(" ") { "%2.0f/%.2f".format(Blueprint.apart(m[i], m[it]), SceneCuts.difference(m[i].hist, m[it].hist)) }); println("REEL scenes ${Casting.scenes(m)}"); if (System.getenv("BP_STEPS") != null) for (i in 1 until minOf(f.size, 70)) { val g = Blueprint.shift(f[i - 1], f[i]); println("STEP $i %.2f raw %.1f rest %.1f hist %.2f".format(f[i].t, Blueprint.apart(f[i - 1], f[i]), g.rest, SceneCuts.difference(f[i - 1].hist, f[i].hist))) }; s.forEachIndexed { i, x -> val part = f.filter { it.t >= x.start + .3 && it.t < x.end - .3 }; if (part.size > 7) { val g = (0 until part.size - 6 step 6).map { Blueprint.shift(part[it], part[it + 6]) }; println("REST ${i + 1} rest %.2f sharp %.1f ratio %.3f still %.2f".format(g.map { it.rest }.average(), part.map { it.sharp }.average(), g.map { it.rest }.average() / part.map { it.sharp }.average(), Blueprint.apart(part[0], part[6]))) } }; println("REEL ${path.substringAfterLast('/')} ${f.size} frame, ${(System.nanoTime() - t0) / 1_000_000} ms"); s.forEachIndexed { i, x -> println("REEL %2d %5.2f +%.2f %s %s %s col %.2f flash %d %s".format(i + 1, x.start, x.seconds, if (x.photo) "photo" else "video", x.move, x.join, x.colour, x.flashes, Ideas.of(x).joinToString { it.id })) } } }
}
