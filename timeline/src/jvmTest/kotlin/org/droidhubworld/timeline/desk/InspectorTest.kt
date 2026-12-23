package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.DeskLayout
import org.droidhubworld.timeline.ui.desktop.Inspect
import kotlin.test.Test

private typealias KeyAt = org.droidhubworld.timeline.model.Key

class InspectorTest {
    private val keys = Keys.write(listOf(KeyAt(0.5, ease = "cubeinout"), KeyAt(3.0, x = .13, y = -.01, scale = 1.2, turn = 3.2), KeyAt(5.0, scale = .8)))
    private val base = Timeline(clips = listOf(Clip(source = "a.mp4", duration = 6.0, motion = "none"), Clip(source = "b.mp4", duration = 4.0, motion = "none")), overlays = listOf(Overlay("p.png", 1.0, 3.0)))

    @Test fun looks() = desk(base.copy(clips = base.clips.map { it.copy(keys = keys, curve = "montage", mask = Mask.start("circle").write(), grade = Grade().withCurve(0, listOf(Dot(0.0, .05), Dot(.3, .2), Dot(.7, .85), Dot(1.0, 1.0))).withWheel(1, Wheel(.3, -.4, .2)).write()) }), w = 1500, h = 1700) {
        click(300f, 1454f)
        for (t in Inspect.entries) { DeskLayout.inspect = t; settle(20); save("p4-$t") }
        DeskLayout.inspect = Inspect.ADJUST; settle()
        click(1172f, 176f); save("p4-CURVES"); click(1232f, 176f); save("p4-WHEELS")
    }

    // ---- kaam ---- (naap: 1500 x 1700, taaki poora tab bina scroll dikhe)
    private fun open(t: Timeline = base, tab: Inspect = Inspect.BASIC, x: Float = 300f, y: Float = 1454f, body: Desk.() -> Unit) =
        desk(t, w = 1500, h = 1700) { click(x, y); DeskLayout.inspect = tab; settle(20); body() }
    private val Desk.clip get() = now.clips[0]
    private val Desk.steps get() = history.past.size

    @Test fun basic() = open {
        drag(1300f, 203f, 1350f, 203f)
        check("scale slider", clip.zoom > 1.2, clip.zoom); check("poora khinchna ek undo", steps == 1, steps)
        press(Key.Z, ctrl = true); check("undo", clip.zoom == 1.0 && steps == 0, clip.zoom)
        click(1290f, 235f); type("140"); press(Key.Enter)
        check("X px", kotlin.math.abs(Place.parse(clip.place).x - 140 / 1080.0) < 0.001, clip.place)
        press(Key.Spacebar); settle(4); press(Key.Spacebar); check("Enter ke baad shortcut wapas", clip.place.isNotEmpty(), clip.place)
        drag(1300f, 267f, 1323f, 267f); check("ghumav", Place.parse(clip.place).turn > 20, clip.place)
        click(1407f, 298f); check("90 aur", Place.parse(clip.place).turn > 110, clip.place)
        click(1438f, 298f); check("palat", Place.parse(clip.place).flipX && !Place.parse(clip.place).flipY, clip.place)
        save("p4-placed")
        drag(1316f, 550f, 1380f, 550f); check("volume 100% se upar", clip.volume > 1.3, clip.volume)
        val before = steps
        drag(775f, 900f, 815f, 940f); check("preview par khinchna = place", clip.panX == 0.5 && Place.parse(clip.place).y > 0.02, clip.place); check("wo bhi ek undo", steps == before + 1, steps - before)
        click(1138f, 1270f); check("reset", clip.zoom == 1.0 && clip.place.isEmpty() && clip.volume == 1.0, clip)
    }

    @Test fun keyframes() = open {
        click(1164f, 469f); check("keyframe juda", Keys.parse(clip.keys).size == 1, clip.keys)
        click(480f, 1352f)   // playhead 4s par
        drag(1300f, 203f, 1350f, 203f)
        val k = Keys.parse(clip.keys)
        check("playhead par naya keyframe, zoom wahi", k.size == 2 && k[1].scale > 1.2 && clip.zoom == 1.0, clip.keys)
        DeskLayout.inspect = Inspect.MOTION; settle(20); save("p4-graph")
        // pehle keyframe ka haindal (cyan) khincho: apni curve
        val x0 = 1128f + 332f * (k[0].t / 6).toFloat(); val gap = 332f * ((k[1].t - k[0].t) / 6).toFloat()
        drag(x0 + gap / 3, 527f, x0 + gap * .6f, 555f); save("p4-handle")
        check("haindal = apni chaal", Keys.parse(clip.keys)[0].ease.startsWith("b:"), clip.keys)
        click(1254f, 620f); check("Ease-Out", Keys.parse(clip.keys)[0].ease == "cubeout", clip.keys)
        click(1294f, 797f); check("animation", clip.animIn.isNotEmpty(), clip.animIn)
    }

    @Test fun color() = open(tab = Inspect.ADJUST) {
        drag(1317f, 364f, 1380f, 364f); check("garmahat", (clip.adjust["warmth"] ?: 0.0) > 0.5 && steps == 1, clip.adjust)
        click(1294f, 213f); check("apne aap", clip.adjust.size > 1, clip.adjust)
        click(1178f, 177f); settle(10); val s0 = steps
        drag(1200f, 350f, 1200f, 300f)
        var g = Grade.parse(clip.grade); check("curve par naya bindu", g.curves[0].size == 3 && steps == s0 + 1, clip.grade); save("p4-curve-edit")
        twice(1200f, 300f); g = Grade.parse(clip.grade); check("do click = hata", g.curves[0].isEmpty(), clip.grade)
        click(1232f, 177f); settle(10)
        drag(1166f, 280f, 1186f, 250f); g = Grade.parse(clip.grade); check("pahiya", g.wheels[0].x > 0.2 && g.wheels[0].y < -0.3, clip.grade); save("p4-wheel-edit")
        click(1138f, 1270f); check("reset", clip.adjust.isEmpty() && clip.grade.isEmpty(), clip.grade)
    }

    @Test fun speed() = open(tab = Inspect.SPEED) {
        save("p4-speed-normal")
        drag(1326f, 205f, 1360f, 205f); check("raftaar", clip.speed > 1.3 && clip.duration < 5, clip.speed to clip.duration); check("ek undo", steps == 1, steps)
        click(1185f, 177f); click(1263f, 272f); check("hero", clip.curve == "hero", clip.curve); save("p4-ramp")
        val s0 = steps
        drag(1294f, 419f, 1294f, 360f); check("bindu khincha = apni curve", clip.curve.startsWith("c:") && steps == s0 + 1, clip.curve)
        click(1138f, 1270f); DeskLayout.inspect = Inspect.SPEED; click(884f + 260, 177f); settle(10)
        click(1113f, 360f); settle(10); check("ulta", clip.source == "/v/a_rev_1700000000000.mp4" && clip.start == 0.0, clip.source to host.said); save("p4-reversed")
    }

    @Test fun mask() = open(tab = Inspect.MASK) {
        click(1166f, 353f); check("dil", Mask.parse(clip.mask)?.shape == "heart", clip.mask)
        drag(775f, 700f, 835f, 700f); val m = Mask.parse(clip.mask)!!
        check("preview par khiska", m.x > 0.52, clip.mask); check("do undo", steps == 2, steps)
        drag(1337f, 575f, 1360f, 575f); check("naap, jagah wahi", Mask.parse(clip.mask)!!.let { it.h > .65 && it.x == m.x }, clip.mask)
        val was = Mask.parse(clip.mask)!!; drag(1337f, 607f, 1370f, 607f); check("chaudai alag = oval", Mask.parse(clip.mask)!!.let { it.w > was.w && it.h == was.h }, clip.mask); save("p4-oval"); press(Key.Z, ctrl = true)
        press(Key.Z, ctrl = true); check("undo sirf naap", Mask.parse(clip.mask) == m, clip.mask)
        check("phone ki sheet nahi", DeskLayout.inspect == Inspect.MASK, DeskLayout.inspect)
    }

    @Test fun offAndOverlay() = open {
        drag(1300f, 203f, 1350f, 203f); click(1455f, 100f); check("OFF", clip.off && clip.zoom > 1.2, clip); save("p4-off")
        check("dikhne wali clip saadi", now.shown().clips[0].zoom == 1.0, now.shown().clips[0])
        val z = clip.zoom; drag(1300f, 235f, 1340f, 235f); drag(1300f, 250f, 1250f, 250f); check("band ho to slider nahi", clip.zoom == z, clip.zoom)
        click(1455f, 100f); check("ON", !clip.off, clip.off)
        click(400f, 1407f); settle(10); val o = { now.overlays[0] }
        drag(1300f, 203f, 1270f, 203f); check("overlay ka naap", o().width != 0.5, o().width)
        click(1438f, 298f); check("overlay palta", Place.parse(o().place).flipX, o().place); save("p4-overlay")
        click(1380f, 442f); wait(200); save("p11-blend-list")
        DeskLayout.inspect = Inspect.SPEED; settle(); save("p4-overlay-speed"); check("tasveer par Speed tab nahi (Basic dikhta hai)", o().speed == 1.0, o().speed)
    }

    /** Design image ke naap ki khidki: chhote panel me scroll, neeche ke button hamesha dikhte hain. */
    @Test fun small() = desk(base, w = 1500, h = 843) {
        click(300f, 650f); for (t in Inspect.entries) { DeskLayout.inspect = t; settle(20); save("p4-small-$t") }
    }

    @Test fun locked() = open(base.copy(videoLocked = true)) { val was = now; drag(1300f, 203f, 1350f, 203f); click(1438f, 298f); check("lock wali clip nahi badli", now.clips == was.clips, clip) }

    @Test fun soundTune() = open(tab = Inspect.BASIC) { save("p4-tune") }
}
