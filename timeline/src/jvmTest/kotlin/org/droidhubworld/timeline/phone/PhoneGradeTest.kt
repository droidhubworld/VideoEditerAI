package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.*

/** Adjust ke naye hisse (user ka video 21.19.52): Smart, Graphs, Color wheel, Hue, Fade; main clip aur overlay dono par. */
class PhoneGradeTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val over = one.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = .6)))
    /** Preview ke is hisse ka ausat rang. */
    private fun Desk.shade(x: Int, y: Int): Triple<Int, Int, Int> { val b = Bitmap.makeFromImage(scene.render(ns)); var r = 0; var g = 0; var bl = 0; var n = 0
        for (dy in -12..12 step 3) for (dx in -12..12 step 3) { val c = b.getColor(x + dx, y + dy); r += c shr 16 and 255; g += c shr 8 and 255; bl += c and 255; n++ }
        return Triple(r / n, g / n, bl / n) }
    private fun Triple<Int, Int, Int>.sum() = first + second + third

    private fun Desk.graphs(grade: () -> String, x: Int, y: Int, name: String) {
        tool("Adjust"); wait(500); save("$name-adjust"); check("naam", shows("Whites") && shows("Smart") && shows("Graphs") && shows("Wheels")); val before = shade(x, y)
        tap("Graphs"); wait(500); save("$name-graphs"); val top = popupTop()!!; check("popup bada", top < 560f, top)
        // seedhi rekha ka daayan sira neeche: poori tasveer gehri
        val right = 390f - 14f - 12f; drag(right, top + 105f, right, top + 265f); wait(300); save("$name-graphs-dark"); check("curve bani", Grade.parse(grade()).curves[0].last().y < .75, grade()); check("gehra", shade(x, y).sum() < before.sum() - 40, "$before ${shade(x, y)}")
        tap("↺"); wait(300); check("reset", grade() == "", grade()); check("wapas", abs(shade(x, y).sum() - before.sum()) < 12)
        tap("Wheels"); wait(500); save("$name-wheel"); val y0 = near("Midtones"); click(195f, y0 + 34f); wait(300); save("$name-wheel-red"); check("pahiya", Grade.parse(grade()).wheels[1] != Wheel(), grade()); check("rang badla", shade(x, y) != before)
        tap("Done"); wait(400); check("ek undo", history.past.size == 1, history.past.size)
    }
    @Test fun mainClip() = desk(one, w = 390, h = 844) { click(320f, mainY); wait(300); graphs({ now.clips[0].grade }, 200, 200, "g1"); check("baaki clip wahi", now.clips[0].adjust.isEmpty()) }
    @Test fun overlay() = desk(over, w = 390, h = 844) { click(195f, 250f); wait(400); graphs({ now.overlays[0].grade }, 195, 250, "g2"); check("main achhuta", now.clips == over.clips) }

    /** Graphs ka bindu: thoda chook kar chhuo to bhi wahi chune (naya na bane, jagah na badle), Remove se hate; sire nahi hatte. */
    @Test fun graphDots() = desk(one, w = 390, h = 844) {
        fun dots(): List<Dot> { return Grade.parse(now.clips[0].grade).curves[0] }; fun bin() = click(390f - 14f - 19f, near("Apply to all"))   // rangon wali qataar me 🗑
        click(320f, mainY); wait(300); tool("Adjust"); wait(400); tap("Graphs"); wait(500); val y = popupTop()!! + 170f
        click(130f, y); wait(500)
        // jahan chhua theek wahin bana dikhe: beech me kaala, aas-paas safed
        Bitmap.makeFromImage(scene.render(ns)).let { b -> fun lit(dx: Int): Int { val c = b.getColor(130 + dx, y.toInt()); return (c and 255) + (c shr 8 and 255) + (c shr 16 and 255) }; check("ungli ke neeche", lit(0) < 200 && lit(4) > 600 && lit(-4) > 600, "${lit(-4)} ${lit(0)} ${lit(4)}") }
        click(260f, y); wait(500); val two = dots(); check("do bindu", two.size == 4, two)
        bin(); wait(300); check("chuna hua hata", dots() == two.filterIndexed { i, _ -> i != 2 }, dots())
        click(130f + 15f, y + 15f); wait(500); check("chook kar bhi wahi, hila nahi", dots().size == 3 && dots()[1] == two[1], dots()); save("g5-graph-picked")
        drag(130f + 15f, y + 15f, 130f + 35f, y + 15f); wait(500); check("khincha, kooda nahi", dots()[1].x in two[1].x + .04..two[1].x + .08 && abs(dots()[1].y - two[1].y) < .02, dots())
        click(364f, popupTop()!! + 105f); wait(500); val before = dots(); bin(); wait(300); check("sira nahi hata", dots() == before)
        click(130f + 20f, y); wait(500); bin(); wait(300); check("sab hate = khali", now.clips[0].grade == "", now.clips[0].grade)
    }

    @Test fun smart() = desk(one, w = 390, h = 844) {
        click(320f, mainY); wait(300); tool("Adjust"); wait(400); tap("Smart"); wait(300); save("g3-smart")
        tap("Color correction"); wait(600); check("sirf rang", now.clips[0].adjust.keys.all { it == "warmth" || it == "tint" }, now.clips[0].adjust); tap("Auto adjust"); wait(600); check("auto", now.clips[0].adjust.isNotEmpty(), now.clips[0].adjust); tap("Done"); wait(300); check("ek undo", history.past.size == 1, history.past.size)
    }

    /** "Apply to all": Adjust aur Graphs dono sab par, band karte hi baaki jaise the; Smart ka Reset dono hataye. */
    @Test fun everyClip() = desk(one.copy(clips = one.clips + Clip("b.mp4", duration = 4.0, motion = "none", adjust = mapOf("hue" to .2))), w = 390, h = 844) {
        val was = now.clips[1]; click(320f, mainY); wait(300); tool("Adjust"); wait(400); slide("Brightness", 20); val mine = now.clips[0].adjust; check("bright", mine["brightness"] == .2, mine)
        tap("Wheels"); wait(400); click(195f, near("Midtones") + 34f); wait(300); val grade = now.clips[0].grade; check("pahiya", grade.isNotEmpty() && now.clips[1] == was, now.clips[1])
        tap("Apply to all"); wait(200); save("g5-all"); check("dono sab par", now.clips[1].adjust == mine && now.clips[1].grade == grade, now.clips[1]); tap("Apply to all"); wait(200); check("baaki wapas", now.clips[1] == was && now.clips[0].adjust == mine && now.clips[0].grade == grade, now.clips)
        tap("Smart"); wait(300); tap("↺"); wait(200); check("smart reset", now.clips[0].adjust.isEmpty(), now.clips[0].adjust)
    }

    @Test fun order() = desk(over, w = 390, h = 844) {
        click(195f, 250f); wait(400); tool("Motion blur"); wait(500); save("g4-blur"); ruler(20); check("overlay ka blur", (now.overlays[0].adjust["motionBlur"] ?: 0.0) > 0, now.overlays[0].adjust); tap("Done"); wait(300)
        assertEquals(listOf("brightness", "contrast", "saturation", "brilliance", "sharpen", "clarity", "highlights", "shadows", "whitePoint", "blackPoint", "warmth", "hue", "fade"), Adjust.PHONE.take(13)); assertEquals((Adjust.IDS + Adjust.MORE).toSet() - "motionBlur", Adjust.PHONE.toSet())
    }

    @Test fun maths() {
        fun lit(adjust: Map<String, Double>, r: Float, g: Float, b: Float) = Filters.look("", adjust)!!.let { m -> FloatArray(3) { k -> m[k * 3] * r + m[k * 3 + 1] * g + m[k * 3 + 2] * b + m[9 + k] } }
        val black = lit(mapOf("fade" to 1.0), 0f, 0f, 0f); val white = lit(mapOf("fade" to 1.0), 1f, 1f, 1f); assertEquals(.18f, black[0], .01f); assertEquals(.86f, white[0], .01f)
        val both = lit(mapOf("fade" to .5, "contrast" to .4, "blackPoint" to .3), .5f, .5f, .5f); val alone = lit(mapOf("contrast" to .4, "blackPoint" to .3), .5f, .5f, .5f); assertEquals(alone[0] * .84f + .09f, both[0], .01f)
        val gray = lit(mapOf("hue" to 1.0), .5f, .5f, .5f); assertTrue(gray.all { abs(it - .5f) < .01f }, "surmai wahi"); val red = lit(mapOf("hue" to 1.0), 1f, 0f, 0f); assertTrue(red[1] > .1f || red[2] > .1f, red.joinToString())
        // Color match: gehri neeli tasveer garam ujli jaisi
        val mine = FloatArray(900) { val v = (it / 3) / 300f; when (it % 3) { 0 -> v * .5f; 1 -> v * .6f; else -> v * .8f } }; val like = FloatArray(900) { val v = (it / 3) / 300f; when (it % 3) { 0 -> .2f + v * .7f; 1 -> .15f + v * .6f; else -> .1f + v * .4f } }
        val g = Grade().withCurve(0, listOf(Dot(0.0, .1), Dot(1.0, 1.0))).matched(mine, like); assertEquals(listOf(Dot(0.0, .1), Dot(1.0, 1.0)), g.curves[0]); val t = g.copy(curves = listOf(emptyList<Dot>()) + g.curves.drop(1)).table(256)
        for (k in 0..2) { val a = (0 until 300).map { t[k][(mine[it * 3 + k] * 255).toInt()] }.average(); val b = (0 until 300).map { like[it * 3 + k] }.average(); assertTrue(abs(a - b) < .08, "$k $a $b") }
        assertEquals(g.write(), Grade.parse(g.write()).write()); for (c in g.curves.drop(1)) assertTrue(c.zipWithNext().all { (a, b) -> b.x > a.x && b.y >= a.y }, c.toString())
        // overlay <-> main: Graphs saath jate hain
        val o = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0), Clip("b.mp4", duration = 3.0, grade = g.write()))); assertEquals(g.write(), Layers.toOverlay(o, 1, 9f / 16)!!.first.overlays[0].grade); assertFalse(Layers.loses(o.clips[1]))
    }
}
