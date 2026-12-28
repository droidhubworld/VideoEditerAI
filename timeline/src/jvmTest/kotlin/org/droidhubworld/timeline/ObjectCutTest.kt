package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.ObjectCut
import org.droidhubworld.timeline.model.Shot
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Custom background hatana: brush se cheez pakadna aur agle frame me uske peechhe chalna. */
class ObjectCutTest {
    private val w = 192; private val h = 108
    /** Do rang ki gaadi (laal, safed patti) khurdure hare-slaty peechhe par; `x` = baayan kinara. */
    private fun inCar(i: Int, x: Int) = i % w in x until x + 70 && i / w in 40 until 80
    private fun scene(x: Int) = Shot(w, h, IntArray(w * h) { i ->
        val n = (i * 7919 % 23) - 11; val px = i % w; val py = i / w
        fun c(r: Int, g: Int, b: Int) = ((r + n).coerceIn(0, 255) shl 16) or ((g + n).coerceIn(0, 255) shl 8) or (b + n).coerceIn(0, 255)
        if (inCar(i, x)) { if (py in 56..62) c(235, 235, 235) else c(205, 45, 35) } else if ((px / 12 + py / 12) % 2 == 0) c(70, 110, 70) else c(110, 115, 120)
    })
    private fun match(on: BooleanArray, x: Int): Double { var both = 0; var any = 0
        for (i in on.indices) { val t = inCar(i, x); if (t && on[i]) both++; if (t || on[i]) any++ }
        return both.toDouble() / any }

    @Test fun brushFindsTheWholeObject() {
        val seeds = BooleanArray(w * h) { it % w in 50..90 && it / w in 50..64 }
        assertTrue(match(ObjectCut.grow(scene(40), seeds, null, null), 40) > .93)
    }
    @Test fun eraseIsKeptOut() {
        val seeds = BooleanArray(w * h) { it % w in 50..90 && it / w in 50..64 }; val never = BooleanArray(w * h) { it % w in 95..109 && it / w in 38..82 }
        val on = ObjectCut.grow(scene(40), seeds, null, never)
        assertTrue(on.indices.none { on[it] && never[it] }); assertTrue(on.any { it })
    }
    @Test fun followsAMovingObject() {
        var on = BooleanArray(w * h) { inCar(it, 20) }
        for (k in 1..12) on = ObjectCut.follow(scene(20 + (k - 1) * 6), on, scene(20 + k * 6))
        assertTrue(match(on, 92) > .9, "${match(on, 92)}")
    }
    /** Quick brush: mota ranga, chunav gaadi ke kinare par baithe; gaadi ke bina range hisse me na phaile. */
    @Test fun quickBrushTightensToTheObject() {
        val rough = BooleanArray(w * h) { it % w in 34..116 && it / w in 33..86 }   // charon taraf 6-7 pixel bahar
        val on = ObjectCut.tighten(scene(40), rough, 14f); assertTrue(match(on, 40) > .9, "${match(on, 40)}")
        val half = ObjectCut.tighten(scene(40), BooleanArray(w * h) { it % w in 34..70 && it / w in 33..86 }, 14f)
        assertTrue(half.indices.none { half[it] && it % w > 80 }, "na range hisse me"); assertTrue(half.count { it } > 900, "${half.count { it }}")
    }
    /** Insaan ka mask pata ho: utna insaan jitna ranga; cheez par ranga ho to insaan nahi judta. */
    @Test fun personMaskHelpsOnlyOnPeople() {
        val person = BooleanArray(w * h) { inCar(it, 40) || it % w in 60..80 && it / w in 80..95 }   // "pair" ka rang peechhe jaisa
        val body = ObjectCut.tighten(scene(40), BooleanArray(w * h) { it % w in 36..114 && it / w in 36..98 }, 12f, person, null)
        assertTrue(body[88 * w + 70], "pair chhoota")
        val other = BooleanArray(w * h) { it % w > 150 }; val thing = ObjectCut.tighten(scene(40), BooleanArray(w * h) { it % w in 36..114 && it / w in 36..84 }, 12f, other, null)
        assertTrue(thing.indices.none { thing[it] && it % w > 150 })
    }
    @Test fun walksCoverEveryFrameOnce() {
        val m = listOf(3, 9).map { org.droidhubworld.timeline.model.Marked(it, w, h, BooleanArray(w * h) { i -> inCar(i, 20 + it * 4) }) }; val seen = IntArray(14)
        ObjectCut.walks(14, m).forEach { way -> ObjectCut.walk(way, { scene(20 + it * 4) }) { k, _, on -> seen[k]++; assertTrue(match(on, 20 + k * 4) > .85, "$k ${match(on, 20 + k * 4)}") } }
        assertTrue(seen.all { it == 1 }, seen.toList().toString())
    }
    @Test fun softEdgeKeepsInsideAndOutside() {
        val a = ObjectCut.soft(scene(40), BooleanArray(w * h) { inCar(it, 40) }, w, h)
        assertTrue((a[60 * w + 75].toInt() and 255) > 240); assertTrue((a[20 * w + 75].toInt() and 255) < 15); assertTrue(abs(a.size - w * h) == 0)
    }
}

/** Overlay ka video main video ke saath: farq mitta hai, theek hone par chhedta nahi. */
class TogetherTest {
    private val t = org.droidhubworld.timeline.preview.Together
    @Test fun closesTheGapAndStops() {
        for (start in listOf(.35, -.3, .08, -.05)) { var gap = start; var push = 1f; var steps = 0
            while (steps++ < 60) { push = t.pace(gap, push)!!; gap -= (push - 1) * .05 }
            assertTrue(abs(gap) < .033, "$start -> $gap"); assertTrue(push == 1f || abs(gap) > .01, "$start push $push") }
    }
    @Test fun farMeansJump() { assertTrue(t.pace(.9, 1f) == null); assertTrue(t.pace(.01, 1f) == 1f) }
}
