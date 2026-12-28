@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.ANIM_TABS
import org.droidhubworld.timeline.ui.mobile.Finder
import kotlin.math.abs
import kotlin.test.*

/** Popup me khoj, animation ke samooh, Velocity aur Speed ka bada graph (tasveer build/shots/v11-find-*, v11-velo-*, v11-curve-*). */
class PhoneFindTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, motion = "none"), Clip("b.mp4", duration = 4.0, motion = "none")))
    private fun Desk.lens() { click(27f, near("Done", 42f)); wait(300) }

    @Test fun matching() {
        val names = mapOf("a" to listOf("फ़्लैश", "White flash", "Flash"), "b" to listOf("Zoom beat", "Zoom beat"), "c" to listOf("Big zoom", "Big zoom"))
        fun f(q: String) = Finder.match(q, names.keys.toList()) { names.getValue(it) }
        assertEquals(listOf("b", "c"), f("zoom")); assertEquals(listOf("a"), f("flash")); assertEquals(listOf("a"), f("फ़्लै")); assertEquals(listOf("c"), f(" ZOOM big ")); assertEquals(emptyList(), f("qqq")); assertEquals(3, f("").size)
    }

    @Test fun animationGroups() {
        assertEquals(Filters.ALL.toSet() - setOf(""), org.droidhubworld.timeline.ui.mobile.FILTER_TABS.drop(1).flatten().toSet() - setOf(""))   // har filter kisi samooh me
        val all = ANIM_TABS.drop(1).flatten(); val want = ClipAnim.IN_OUT + Reveal.IDS + ShaderAnim.IDS
        assertEquals(want.toSet(), all.toSet()); assertEquals(want.size, all.size); assertTrue(ANIM_TABS[0].all { it in want } && ANIM_TABS[0].toSet().size == ANIM_TABS[0].size)
        assertEquals(ANIM_TABS.size, EditorLabels().prop(Prop.ANIM_TABS).split(',').size); assertEquals(Velocity.KINDS.size + 1, EditorLabels().prop(Prop.VELOCITY_NAMES).split(',').size)
    }

    @Test fun findEffect() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Effects"); wait(400); save("v11-find-fx-chips"); lens(); save("v11-find-fx-open"); type("quake"); wait(400); save("v11-find-fx")
        check("Earthquake mila", shows("Earthquake") && !shows("Trending")); tile("Earthquake"); check("laga", now.clips[0].motion == "quake", now.clips[0].motion)
        click(200f, near("Done", 42f)); wait(200); type("zz"); wait(300); check("kuchh nahi", shows("Nothing found")); save("v11-find-none"); click(360f, near("Done", 42f)); wait(300); check("chips wapas", shows("Flash & beat"))
    }

    @Test fun findAnimation() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Animation"); wait(400); save("v11-find-anim-chips"); tap("Smoke"); wait(300); check("dhuaan", shows("Inky smoke") && !shows("Spin")); save("v11-find-anim-group")
        lens(); type("unf"); wait(400); tile("Unfold"); check("laga", now.clips[0].animIn == "unfold", now.clips[0].animIn); save("v11-find-anim")
        tap("Combo"); wait(300); check("khoj saaf", shows("Sway")); save("v11-find-combo")
    }

    @Test fun findTransition() = desk(two, w = 390, h = 844) {
        drag(375f, 560f, 95f, 560f); wait(300); click(195f, mainY); wait(500); save("v11-find-join-open"); check("popup khula", shows("Slice") && shows("Wipe"))
        lens(); type("flash"); wait(400); save("v11-find-join"); check("samooh ke naam se bhi", !shows("Wipe")); val first = org.droidhubworld.timeline.ui.mobile.joinName(EditorLabels(), Transitions.FLASH[0]); tile(first)
        check("laga", now.clips[1].transition == Transitions.FLASH[0], now.clips[1].transition)
    }

    @Test fun velocityModel() {
        for (k in Velocity.KINDS) {
            val c = TimelineModel.withCurve(Clip("a.mp4", duration = 4.0), k.curve); assertEquals(k, Velocity.of(c.curve))
            val h = Velocity.hits(c, 10.0); assertTrue(h.size == k.hits.sumOf { it.second.size } && h.all { it.id in FxTrack.IDS && it.start >= 10 && it.start + it.duration <= 10 + c.duration + 1e-6 }, "${k.id} $h ${c.duration}")
        }
        val mine = Fx("vhs", 0.5, 2.0); val base = two.copy(fx = listOf(mine)); val kind = Velocity.KINDS[0]
        fun put(t: Timeline, i: Int, curve: String) = Velocity.carry(t, TimelineModel.update(t, i, TimelineModel.withCurve(t.clips[i], curve)))
        val a = put(base, 1, kind.curve); assertEquals(3, a.fx.size); assertEquals(mine, a.fx[0]); assertTrue(a.fx.drop(1).all { it.start > 4.0 })
        // pehli clip chhoti hui: doosri ke jhatke saath khiske, ginti wahi
        val b = put(a, 0, Velocity.KINDS[1].curve); val gone = 4.0 - b.clips[0].duration
        assertEquals(3 + 2, b.fx.size); assertTrue(abs(b.fx[1].start - (a.fx[1].start - gone)) < .01)
        // hatao: sirf apne jhatke gaye
        assertEquals(listOf(mine), Velocity.carry(b, b.copy(clips = b.clips.map { TimelineModel.withSpeed(it, 1.0) })).fx); assertEquals(listOf(mine), Velocity.clear(b).fx)
        // user ne khiskaya: ab uska apna
        val moved = a.copy(fx = a.fx.map { if (it.id == "zoombeat") it.copy(start = it.start + .5) else it }); assertEquals(listOf("vhs", "zoombeat"), Velocity.clear(moved).fx.map { it.id })
    }

    @Test fun velocityPopup() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Speed"); wait(400); save("v11-velo-normal"); tap("Velocity"); wait(300); save("v11-velo-open"); tap("Flash hit"); wait(400); save("v11-velo-on")
        check("speed aur jhatke", Velocity.of(now.clips[0].curve)?.id == "flashhit" && now.fx.map { it.id }.toSet() == setOf("whiteflash", "zoombeat"), now.fx)
        tap("Zoom hit"); check("doosra: purane gaye", now.fx.size == 2 && now.fx.all { it.id == "zoombeat" }, now.fx)
        tap("Preset"); wait(200); tap("Hero"); check("saada curve: jhatke gaye", now.fx.isEmpty(), now.fx); tap("Velocity"); wait(200); tap("Beat pulse"); tap("Done"); wait(400); save("v11-velo-done")
        check("ek hi undo", history.past.size == 1 && now.fx.size == 6, "${history.past.size} ${now.fx.size}")
        tool("Speed"); wait(400); check("Velocity khula", shows("Beat pulse")); save("v11-velo-again"); tap("↺  Reset"); check("sab saaf", now.fx.isEmpty() && now.clips[0].curve.isEmpty() && abs(now.clips[0].duration - 4.0) < .02, now.clips[0])
    }

    @Test fun curveGraph() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Speed"); wait(400); tap("Curve"); wait(400); save("v11-curve-open")
        val top = place("Speed: 1.0x")!!.center.y + 8f + 2f + 10f; val bottom = place("Better quality")!!.center.y; save("v11-curve-open")
        drag(24f, (top + bottom - 30f) / 2, 24f, top); wait(200); save("v11-curve-top")
        val p = SpeedCurve.points(now.clips[0].curve); check("pehla bindu 10x", p.first().speed > 8 && p.size == 5, p); check("naam", (80..100).any { shows("Speed: ${it / 10.0}x") })
        val n = p.size; click(24f + 342f * .5f, (top + bottom - 30f) / 2); wait(200); check("beech wala chuna", shows("−  Remove point") || shows("−  Remove"), ""); save("v11-curve-pick")
        check("ginti wahi", SpeedCurve.points(now.clips[0].curve).size == n)
        tap("Normal"); wait(300); save("v11-curve-back"); check("popup chhota", place("Done") != null)
    }

    /** Naye 21 animation, 6 transition, 9 filter popup se lagte hain. */
    @Test fun newLooks() {
        desk(two, w = 390, h = 844) {
            click(320f, mainY); tool("Animation"); wait(400); tap("Unfold"); wait(300); tile("Fold"); check("fold", now.clips[0].animIn == "fold", now.clips[0].animIn); save("v11-new-anim")
            tap("Out"); wait(300); tap("Light & glitch"); wait(300); tile("Pale out"); check("alag shader ke In aur Out saath", now.clips[0].animIn == "fold" && now.clips[0].animOut == "paleout", now.clips[0].animOut); tap("Done"); wait(300)
            tool("Filters"); wait(400); lens(); type("ren"); wait(400); save("v11-new-filter"); tile("Renoir"); check("filter", now.clips[0].filter == "renoir", now.clips[0].filter)
        }
        desk(two, w = 390, h = 844) {
            drag(375f, 560f, 95f, 560f); wait(300); click(195f, mainY); wait(500); tap("Flash"); wait(300); tile("Heatwave flash"); wait(300); check("transition", now.clips[1].transition == "heatwave", now.clips[1].transition); save("v11-new-join")
        }
    }

    /** Overlay par bhi saari animation (Unfold, Light, Smoke), aur preview me dikhti hain. */
    @Test fun overlayAnimations() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 5.0, motion = "none")), overlays = listOf(Overlay("/v/pic.jpg", 0.0, 4.0, width = .6, y = .3))), w = 390, h = 844) {
        val row = place("pic")!!.center; click(row.x, row.y); wait(200); tool("Animation"); wait(400); tap("Unfold"); wait(300); tile("Fold"); check("overlay par fold", now.overlays[0].animIn == "fold", now.overlays[0].animIn); save("v11-over-anim")
        tap("Light & glitch"); wait(300); tile("Paper".let { "Flash shake" }); check("purani bhi", now.overlays[0].animIn == "flashshake", now.overlays[0].animIn)
        tap("Unfold"); wait(200); tile("Fold"); tap("Done"); wait(300); drag(300f, 540f, 284f, 540f); wait(400); save("v11-over-anim-mid")
    }
}
