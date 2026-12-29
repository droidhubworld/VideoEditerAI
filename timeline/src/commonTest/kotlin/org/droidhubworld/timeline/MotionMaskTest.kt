package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MotionMaskTest {
    @Test fun keyframesMoveBetweenTwoPoints() {
        var keys = Keys.toggle("", 1.0)
        keys = Keys.set(keys, 3.0) { it.copy(x = 0.4, scale = 2.0) }
        val middle = Keys.pose("", "", keys, 2.0, 5.0)
        assertTrue(abs(middle.dx - 0.2f) < 0.001f && abs(middle.scale - 1.5f) < 0.001f)
        assertEquals(0, Keys.between(keys, 2.0))
        assertEquals(-1, Keys.between(keys, 3.5))
        assertTrue(Keys.pose("", "", Keys.ease(keys, 0, "quadin"), 2.0, 5.0).dx < 0.11f)
        assertEquals("", Keys.toggle(Keys.toggle("", 1.0), 1.0))
    }

    @Test fun splitAndSpeedKeepKeyframes() {
        val keys = Keys.set(Keys.set("", 0.0) { it }, 4.0) { it.copy(x = 0.8) }
        val t = TimelineModel.split(Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, keys = keys))), 1.0)
        assertTrue(abs(Keys.value(Keys.parse(t.clips[0].keys), 1.0).x - 0.2) < 0.001)
        assertTrue(abs(Keys.value(Keys.parse(t.clips[1].keys), 0.0).x - 0.2) < 0.001)
        val fast = TimelineModel.withSpeed(Clip("a.mp4", duration = 4.0, keys = keys), 2.0)
        assertEquals(2.0, Keys.parse(fast.keys).last().t)
    }

    @Test fun everyEaseStartsAtZeroAndEndsAtOne() {
        for (id in Ease.IDS + Ease.MORE) assertTrue(abs(Ease.at(id, 0.0)) < 0.01 && abs(Ease.at(id, 1.0) - 1) < 0.01, id)
    }

    /** Naam jaisa roop: Rebound seema se bahar, Flow 1 beech me wapas, 2-4 ruk-ruk kar aage hi. */
    @Test fun newGraphsHaveTheirShape() {
        fun line(id: String) = (0..100).map { Ease.at(id, it / 100.0) }
        assertTrue(line("reboundin").min() in -.25..-.15); assertTrue(line("reboundout").max() in 1.15..1.25)
        assertTrue(line("flow1").zipWithNext().any { (a, b) -> b < a - 1e-6 } && line("flow1").all { it in -.01..1.01 })
        for (id in listOf("circular", "flow2", "flow3", "flow4")) assertTrue(line(id).zipWithNext().all { (a, b) -> b >= a - 1e-9 }, id)
        assertTrue(line("flow2")[50] == .5 && Ease.at("flow3", .5) == .5 && abs(Ease.at("flow4", 1 / 3.0) - 1 / 3.0) < 1e-9)
    }

    @Test fun everyMaskShowsItsOwnPartAndReverses() {
        for (id in Mask.SHAPES) {
            val m = Mask.start(id)
            assertEquals(m, Mask.parse(m.write()), id)
            val a = m.alphas(40, 40); val b = m.copy(reverse = true).alphas(40, 40)
            assertTrue(a.any { it == 255 } && a.any { it == 0 }, id)
            assertTrue(a.indices.all { abs(a[it] + b[it] - 255) <= 1 }, id)
        }
        // naap 0 = poora band, naram kinare ke saath bhi; ulta = poora khula
        for (id in Mask.SHAPES - "line") for (soft in listOf(0.0, .25, 1.0)) {
            val shut = Mask.start(id).copy(w = if (id == "mirror") .6 else 0.0, h = 0.0, feather = soft)
            assertTrue(shut.alphas(40, 60).all { it == 0 }, "$id $soft")
            assertTrue(shut.copy(reverse = true).alphas(40, 60).all { it == 255 }, "$id $soft")
        }
        // chhota karte jao to beech halka hota jaye, achanak nahi
        val strip = listOf(.2, .05, .01, .002).map { Mask.start("mirror").copy(h = it, feather = .25).alphas(60, 60).max() }
        assertEquals(strip.sortedDescending(), strip); assertTrue(strip.last() < 40, "$strip")
        val line = Mask.start("line").alphas(20, 20)
        assertTrue(line[5 * 20 + 10] == 255 && line[15 * 20 + 10] == 0)
    }

    @Test fun cornersRoundFromSharpToPill() {
        val box = Mask("rectangle", w = 1.6, h = .8); val small = Mask("rectangle", w = .8, h = .4)
        assertEquals("rectangle:0.5,0.5,1.6,0.8,0.0,0.0,0", box.write())   // purane project ki likhai wahi
        assertEquals(.35, Mask.parse("rounded:0.5,0.5,0.6,0.6,0.0,0.0,0")!!.round)
        val pill = box.copy(round = 1.0)
        assertEquals(pill, Mask.parse(pill.write()))
        // 100%: chhoti bhuja ka aadha = asli gol sira (andakaar nahi)
        for ((x, y) in pill.points(200.0, 200.0)) {
            val dx = maxOf(0.0, abs(x - 100) - 80); val d = kotlin.math.hypot(dx, y - 100)
            assertTrue(abs(d - 80) < .01, "$x $y")
        }
        fun area(m: Mask) = m.alphas(100, 100).sum()
        val steps = listOf(0.0, .3, .6, 1.0).map { area(small.copy(round = it)) }
        assertEquals(steps.sortedDescending().distinct(), steps)
        // "rounded" ka shuru wala roop, naye raaste se bhi wahi
        assertTrue(abs(area(Mask.start("rounded")) - area(Mask.start("rectangle").copy(round = .35))) < area(Mask.start("rounded")) / 200)
        assertEquals(.35, Mask.start("circle").to("rounded").round); assertEquals(0.0, Mask.start("rounded").to("star").round); assertEquals(.8, box.copy(round = .8).to("star").round)
    }

    /** Pen: bindu string me jaate-aate hain; naya bindu ya khiskaya bindu tasveer par baaki ko nahi hilata; 3 se kam = poori tasveer. */
    @Test fun penMask() {
        val w = 400.0; val h = 800.0
        var m = Mask.start(Mask.PEN); assertTrue(m.pen && m.nodes.isEmpty()); assertTrue(m.alphas(20, 40).all { it == 255 })
        val want = listOf(60.0 to 100.0, 300.0 to 140.0, 340.0 to 600.0, 180.0 to 420.0, 40.0 to 640.0)
        for ((k, p) in want.withIndex()) { m = m.with(m.nodes + m.nodeOf(p.first, p.second, w, h), w, h); m = Mask.parse(m.write())!!
            m.nodesAt(w, h).forEachIndexed { i, q -> assertTrue(kotlin.math.hypot(q.first - want[i].first, q.second - want[i].second) < .6, "$k $i $q") } }
        val a = m.alphas(400, 800); fun at(x: Int, y: Int) = a[y * 400 + x]
        assertTrue(at(200, 200) > 250); assertTrue(at(180, 560) < 5, "andar mudi hui jagah"); assertTrue(at(380, 300) < 5)
        val turned = m.copy(turn = 30.0); val p = turned.nodeOf(123.0, 456.0, w, h); val back = turned.with(turned.nodes + p, w, h).nodesAt(w, h).last(); assertTrue(kotlin.math.hypot(back.first - 123, back.second - 456) < .6)
        // keyframe: aakar badla to baaki keyframe apni jagah
        val moving = MaskKeys.add(MaskKeys.add(m.write(), 0.0, m), 1.0, m.copy(x = .8)); val now = MaskKeys.at(moving, 0.0)!!
        val changed = MaskKeys.put(moving, 0.0, now.with(now.nodes.dropLast(1), w, h, fit = false).write()); val end = MaskKeys.at(changed, 1.0)!!
        assertTrue(end.x == .8 && end.nodes.size == 4 && end.w == m.w); assertTrue(MaskKeys.track(changed, 1.0).size >= 2)
    }
}
