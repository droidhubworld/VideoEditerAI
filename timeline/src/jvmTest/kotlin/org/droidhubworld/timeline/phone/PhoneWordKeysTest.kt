package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Apni patti wale text par keyframe aur mask: jaise clip aur overlay par (user, 29 disambar: "mask aur keyframe har clip par"). */
class PhoneWordKeysTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val block = TextBlock(TextItem("HELLO", "#FFFFFF", "none", 160, look = TextLook(x = .5, y = .5).write()), 0.0, 4.0)
    private val texted = one.copy(words = listOf(block))
    /** Preview me safed akshar ke pixel: (kitne, beech). */
    private fun Desk.white(): Pair<Int, Offset> { val b = Bitmap.makeFromImage(scene.render(ns)); var n = 0; var sx = 0L; var sy = 0L
        for (y in 60..440 step 2) for (x in 66..324 step 2) { val c = b.getColor(x, y); if ((c shr 16 and 255) > 245 && (c shr 8 and 255) > 245 && (c and 255) > 245) { n++; sx += x; sy += y } }
        return n to if (n == 0) Offset.Zero else Offset(sx.toFloat() / n, sy.toFloat() / n) }
    private fun Desk.pickText() { val at = place("HELLO", last = true)!!.center; click(at.x, at.y); wait(400) }

    @Test fun keys() = desk(texted, w = 390, h = 844) {
        pickText(); val before = white(); tool("Keyframe"); wait(500); save("w1-keys"); check("popup khula, Volume nahi", shows("Graphs") && !shows("Volume"))
        ruler(-20); check("keyframe bana", Keys.parse(now.words[0].keys).size == 1 && Keys.parse(now.words[0].keys)[0].x != 0.0 && now.clips == texted.clips, now.words[0])
        drag(before.second.x, before.second.y, before.second.x, before.second.y + 90f, "w1-drag"); val k = Keys.parse(now.words[0].keys)[0]
        check("ungli se bhi keyframe hi hila", k.y > .05 && now.words[0].item == block.item, now.words[0]); save("w1-moved"); check("parde par bhi", white().second.y > before.second.y + 40f, white())
        tap("Done"); wait(400); check("ek undo", history.past.size == 1, history.past.size); check("text ab bhi chuna", shows("Keyframe")); save("w1-track")
    }

    @Test fun mask() = desk(texted, w = 390, h = 844) {
        pickText(); val before = white(); tool("Mask"); wait(500); tap("Circle"); wait(400); save("w2-mask"); check("mask laga", now.words[0].mask.startsWith("circle"), now.words[0].mask)
        for (k in 0..3) drag(195f, 250f, 195f, 210f); wait(200); save("w2-mask-up"); check("mask hataane par text kam dikhe", white().first < before.first * .9, "$before ${white()}")
        tap("Done"); wait(300); check("clip achhuti", now.clips == texted.clips && history.past.size == 1, history.past.size)
    }

    /** Dikhna: naap, jagah, ghumav, halkapan, aur ulta mask. */
    @Test fun look() {
        var bare = 0; fun seen(b: TextBlock?) = desk(one.copy(words = listOfNotNull(b)), w = 390, h = 844) { wait(200); last = white() }.let { last.first - bare to last.second }
        bare = seen(null).first   // clip aur button ki apni safedi
        val plain = seen(block); val big = seen(block.copy(keys = Keys.write(listOf(Key(0.0, scale = .5))))); assertTrue(big.first in (plain.first * .15).toInt()..(plain.first * .4).toInt(), "$plain $big")
        val moved = seen(block.copy(keys = Keys.write(listOf(Key(0.0, x = 0.0, y = .2))))); assertTrue(moved.second.y - plain.second.y in 80f..105f, "$plain $moved")
        assertEquals(0, seen(block.copy(keys = Keys.write(listOf(Key(0.0, alpha = 0.0))))).first)
        val half = Mask("rectangle", x = .5, y = .5, w = .3, h = 3.0); val inside = seen(block.copy(mask = half.write())); val outside = seen(block.copy(mask = half.copy(reverse = true).write()))
        assertTrue(inside.first in 1 until plain.first && outside.first in 1 until plain.first && abs(inside.first + outside.first - plain.first) < plain.first * .15, "$plain $inside $outside")
    }
    private var last = 0 to Offset.Zero

    /** Sticker par bhi mask aur blend. */
    @Test fun sticker() = desk(one.copy(overlays = listOf(Overlay("sticker:fire", 0.0, 4.0, width = .6))), w = 390, h = 844) {
        val at = Offset(195f, 250f); click(at.x, at.y); wait(400); tool("Mask"); wait(500); tap("Rectangle"); wait(300); save("w3-sticker-mask"); check("mask", now.overlays[0].mask.startsWith("rectangle"), now.overlays[0].mask); tap("Done"); wait(400)
        tool("Blend mode"); wait(500); tile("Multiply"); wait(200); save("w3-sticker-blend"); check("blend", now.overlays[0].blend == "multiply", now.overlays[0].blend); tap("Done"); wait(300); check("do undo", history.past.size == 2, history.past.size)
    }

    /** Text ka blend: Style ka hissa, toolbar se seedha; parde par rang milta hai. */
    @Test fun blend() = desk(texted, w = 390, h = 844) {
        pickText(); val before = white().first; tool("Blend mode"); wait(500); save("w4-blend"); tap("Multiply"); wait(300); save("w4-multiply")
        check("blend", now.words[0].blend == "multiply" && now.words[0].item == block.item, now.words[0]); check("safed text multiply me gayab", white().first < before / 4, "$before ${white()}")
        tap("Normal"); wait(200); check("wapas", now.words[0].blend == "", now.words[0].blend); tap("Screen"); tap("Done"); wait(300); check("ek undo", history.past.size == 1 && now.words[0].blend == "screen", history.past.size)
    }

    /** Track: text apne neeche ki cheez ke saath; poora samooh ek saath, pehle ke keyframe bache. */
    @Test fun track() {
        val path = (0..10).map { Track.Spot(1.0 + it * .1, .5 + it * .02, .5 + it * it * .002, 1.0 + it * .03) }
        val was = Keys.write(listOf(Key(0.0, x = -.1), Key(1.0, x = 0.0))); val k = Keys.parse(Track.keys(was, path, true))
        assertEquals(-.1, k.first().x, .001); assertEquals(.2, k.last().x, .001); assertEquals(1.3, k.last().scale, .001); assertEquals(was, Track.keys(was, emptyList(), true))
        val o = Track.keys(Overlay("a.png", keys = was, animIn = "pop"), path, true); assertEquals(o.keys, Track.keys(was, path, true)); assertEquals("", o.animIn)
        desk(texted, w = 390, h = 844) { pickText(); tool("Motion tracking"); wait(300); save("w4-tools") }
    }

    /** Kaatna, kinara khinchna, samooh: keyframe apni jagah rahein. */
    @Test fun cutting() {
        val keyed = block.copy(keys = Keys.write(listOf(Key(0.0), Key(4.0, x = .4))), group = "g"); val t = one.copy(words = listOf(keyed, keyed.copy(item = block.item.styled { it.copy(y = .7) })))
        val s = Words.split(t, 0, 2.0); assertEquals(4, s.words.size); assertEquals(.2, Keys.value(Keys.parse(s.words[0].keys), 2.0).x, .001); assertEquals(.2, Keys.value(Keys.parse(s.words[2].keys), 0.0).x, .001)
        val cut = Words.trim(t, 0, true, 1.0); assertEquals(.1, Keys.value(Keys.parse(cut.words[0].keys), 0.0).x, .001); assertEquals(cut.words[0].keys, cut.words[1].keys)
        assertEquals(.5 to .6, Words.pivot(t, 1).let { (a, b) -> kotlin.math.round(a * 100) / 100 to kotlin.math.round(b * 100) / 100 })
    }
}
