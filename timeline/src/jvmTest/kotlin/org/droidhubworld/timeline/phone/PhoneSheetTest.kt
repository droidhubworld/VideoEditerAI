@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.JOIN_TABS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Phone M3: clip ke tools ki sheets, 390 x 844 (tasveer build/shots/m3-*.png). Toolbar ki jagah pixel me. */
class PhoneSheetTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)))

    /** Doosri clip chuno, samooh kholo, tool dabao. */
    private fun Desk.pick(name: String) { click(320f, mainY); tool(name) }
    private fun Desk.undo() = click(58f, 498f)

    @Test fun filters() = desk(two, w = 390, h = 844) {
        pick("Filters")
        save("m3-filter-tiles"); tap("Warm", last = true); check("warm", now.clips[1].filter == "warm", now.clips[1].filter)
        tap("Intensity"); wait(200); ruler(-30, one = true)
        val mix = now.clips[1].adjust[Filters.MIX] ?: 0.0
        check("gehrai kam", mix == -0.3, mix)
        save("m3-filters")
        click(273f, near("Apply to all", -2f)); check("sab par", now.clips[0].filter == "warm" && now.clips[0].adjust[Filters.MIX] == mix, now.clips[0])
        click(273f, near("Apply to all", -2f)); check("sab par band: pehli wapas", now.clips[0].filter == "" && now.clips[1].filter == "warm", now.clips[0])
        click(273f, near("Apply to all", -2f))
        click(340f, near("Done", -2f))   // ✓
        check("rakha", now.clips.all { it.filter == "warm" })
        undo(); check("ek hi undo", now.clips.all { it.filter == "" && Filters.MIX !in it.adjust }, now.clips)
    }

    @Test fun effects() = desk(two, w = 390, h = 844) {
        val before = two.clips[1]
        pick("Effects")
        save("m3-effects")
        tap("None"); check("none", now.clips[1].motion == "none", now.clips[1].motion)
        click(26f, near("Apply to all", -2f))    // ✕
        check("✕ se wapas", now.clips[1] == before, now.clips[1])
        tap("Effects")
        tap("Camera shake"); val picked = now.clips[1].motion
        tap("Speed / Intensity"); wait(200); ruler(-50, one = true); check("matra aadhi", now.clips[1].strength in 0.4..0.6 && now.clips[1].motion == picked, now.clips[1])
        click(340f, near("Done", -2f))
        check("rakha", now.clips[1].motion == picked && now.clips[0].motion == two.clips[0].motion)
        undo(); check("ek hi undo", now.clips[1] == before, now.clips[1])
    }

    @Test fun adjustAndOpacity() = desk(two, w = 390, h = 844) {
        pick("Adjust"); save("m3-adjust")
        tap("Contrast"); wait(100); ruler(30); check("contrast 30", now.clips[1].adjust["contrast"] == .3, now.clips[1].adjust)
        click(250f, near("Done", 0f)); check("sab par", now.clips[0].adjust["contrast"] == .3, now.clips[0].adjust); click(250f, near("Done", 0f)); check("sab par hataya", now.clips[0].adjust.isEmpty(), now.clips[0].adjust)
        save("m3-adjust-set"); tap("↺  Reset"); check("reset", now.clips == two.clips, now.clips[1].adjust)
        click(340f, near("Done", -1f))
        tap("Opacity")
        ruler(-50, one = true); check("opacity 50", now.clips[1].opacity == 0.5, now.clips[1].opacity)
        save("m3-opacity")
        click(26f, near("Apply to all", -1f)); check("✕ se wapas", now.clips[1].opacity == 1.0, now.clips[1].opacity)
    }

    @Test fun transitions() = desk(two, w = 390, h = 844) {
        pick("Transitions")
        tap("Dissolve"); check("dissolve", now.clips[1].transition == "dissolve" && now.clips[0].transition == "", now.clips)
        save("m3-transition"); tap("Duration"); wait(200); click(195f + 5 * 14, near("Done", 68f)); check("lambai", kotlin.math.abs(now.clips[1].transitionSeconds - Transitions.SECONDS - .5) < .01, now.clips[1].transitionSeconds); save("m3-transition-time")
        click(273f, near("Apply to all", -1f)); check("sab par: pehli clip kabhi nahi", now.clips[0].transition == "", now.clips[0])
        click(340f, near("Done", -1f))
        check("rakha", now.clips[1].transition == "dissolve")
    }

    @Test fun animation() = desk(two, w = 390, h = 844) {
        fun a() = now.clips[1].animIn to now.clips[1].animOut
        pick("Animation"); wait(300); tile("Zoom"); check("In", a() == "zoom" to "", a()); save("m3-animation")
        tap("Out"); wait(200); tile("Fade"); check("Out saath me", a() == "zoom" to "fade", a())
        // popup khula, timeline par kinara kata: animation badalne par wapas nahi aata
        history = history.push(now.copy(clips = listOf(now.clips[0], now.clips[1].copy(duration = 4.0)))); wait(200)
        tap("Combo"); wait(200); tap("Sway"); check("Combo akela", a() == "c_sway" to "", a()); check("kata hi raha", now.clips[1].duration == 4.0, now.clips[1].duration); save("m3-animation-combo")
        click(273f, near("Done")); check("sab par", now.clips[0].animIn == "c_sway", now.clips[0]); click(273f, near("Done")); check("sab par hataya", now.clips[0].animIn == "", now.clips[0])
        tap("↺  Reset"); check("reset", a() == "" to "", a()); click(26f, near("Done")); wait(200); check("✕ se wapas", now.clips == two.clips, now.clips)
    }

    /** Popup khula rehte timeline se doosri clip chuni: ab tak ka badlav rahe, popup band, agla badlav use na mitaye. */
    @Test fun switchClipWhileOpen() = desk(two, w = 390, h = 844) {
        pick("Filters"); tap("Warm", last = true); wait(100)
        click(160f, mainY); wait(400)
        check("popup band", !shows("Done")); check("warm bacha", now.clips.map { it.filter } == listOf("", "warm"), now.clips.map { it.filter }); check("ek Undo", history.past.size == 1, history.past.size)
        tool("Filters"); wait(300); tap("Cool", last = true); check("dono apne", now.clips.map { it.filter } == listOf("cool", "warm"), now.clips.map { it.filter })
    }

    /** Har transition kisi na kisi tab me hai, aur koi naam galat nahi. */
    @Test fun everyTransitionHasATab() {
        assertEquals(emptyList(), Transitions.ALL.filter { id -> JOIN_TABS.none { id in it } })
        assertTrue(JOIN_TABS.flatten().all { it in Transitions.ALL })
    }

    @Test fun rotate() = desk(two, w = 390, h = 844) {
        pick("Rotate"); save("m3-rotate")
        click(147f, near("Flip H", -14f)); check("90 daayen", now.clips[1].rotate == 90, now.clips[1].rotate)
        click(240f, near("Flip H", -14f)); check("palat", Place.parse(now.clips[1].place).flipX, now.clips[1].place)
        click(273f, near("Apply to all")); check("sab par", now.clips[0].rotate == 90 && Place.parse(now.clips[0].place).flipX, now.clips[0])
        click(273f, near("Apply to all")); check("sab par band", now.clips[0] == two.clips[0], now.clips[0])
        click(195f + 70f, near("Flip H", 54f)); save("m3-rotate-angle"); check("10 aage", now.clips[1].rotate == 100, now.clips[1].rotate); click(195f - 70f, near("Flip H", 54f))
        click(340f, near("Done"))
        check("rakha", now.clips[1].rotate == 90 && Place.parse(now.clips[1].place).flipX)
    }

    @Test fun crop() = desk(two, w = 390, h = 844) {
        pick("Crop"); save("m3-crop")
        click(283f, near("Free", -12f))    // 1:1
        click(75f, near("Fill Frame"))
        save("m3-crop-fill"); drag(150f, near("Done", -48f), 300f, near("Done", -48f)); save("m3-crop-strip"); check("patti se aage", !shows("0:00 | 0:05"))
        click(340f, near("Done"))
        val c = now.clips[1]
        check("kata aur bhara", c.crop != null && c.zoom > 1.2, "${c.crop} ${c.zoom}")
        check("pehli clip waisi", now.clips[0] == two.clips[0])
    }

    /** Kuchh chheda nahi: ✓ se na dabba badle, na preview par haath se kiya zoom. */
    @Test fun cropUntouched() = desk(Timeline(clips = listOf(two.clips[0], two.clips[1].copy(crop = CropRect(.1, .1, .5, .5), zoom = 1.2))), w = 390, h = 844) {
        val before = now
        pick("Crop")
        click(340f, near("Done"))
        check("waisi hi", now == before, now.clips[1])
    }

    /** Freeze frame, Copy, Paste. */
    @Test fun freezeCopyPaste() = desk(two, w = 390, h = 844) {
        host.makes = true
        pick("Copy"); save("m11-bar")
        check("batata hai", host.said.last() == "Copied", host.said)
        tap("Freeze frame"); wait(400)
        check("ruki tasveer dono ke beech", now.clips.map { it.source.substringAfterLast('/') } == listOf("a.mp4", "a_still_1.jpg", "b.mp4"), now.clips.map { it.source })
        check("3 second", now.clips[1].duration == 3.0, now.clips[1].duration)
        save("m11-photo-bar")
    }

    @Test fun mask() = desk(two, w = 390, h = 844) {
        fun m() = Mask.parse(now.clips[1].mask)
        /** Ruler `by` ank aage (7 dp = 1). */
        fun rule(by: Int) { val y = place("Size")!!.center.y + 44; drag(195f, y, 195f - by * 7f, y); wait(100) }
        pick("Mask"); wait(300); save("m3-mask"); tap("Circle"); check("gola, 25% naram", m()?.let { it.shape == "circle" && it.feather == 0.25 } == true, m())
        tap("Adjust"); wait(200); tap("Feather"); rule(20); check("naram ~45", m()!!.feather in .38..0.5, m()); save("m3-mask-ruler")
        tap("Rotation"); rule(-20); check("ghuma", m()!!.turn in -24.0..-12.0, m())
        tap("X"); rule(15); check("daayen", m()!!.x > .58, m())
        tap("Invert"); check("ulta", m()?.reverse == true, m()); tap("↺  Reset"); check("shuru jaisa", m()!!.let { it.turn == 0.0 && it.x == .5 && it.shape == "circle" }, m())
        click(26f, place("Mask")!!.center.y); wait(300); check("✕ se wapas", now.clips[1].mask == "", now.clips[1].mask)
    }

    @Test fun background() = desk(two, w = 390, h = 844) {
        pick("Remove background")
        save("m3-background-none"); click(320f, near("Chroma key", -12f)); save("m3-background")
        val y = near("Intensity") + 46f; click(195f + 70f, y); wait(100)
        click(340f, near("Done"))
        check("chroma laga", ChromaKey.parse(now.clips[1].chroma)?.intensity == 60, now.clips[1].chroma)
    }

    @Test fun locked() = desk(two, w = 390, h = 844) {
        pick("Filters")
        val said = host.said.size
        click(253f, 498f)    // band jod ka button (chalane ki patti): wajah batata hai, kuchh nahi karta
        check("wajah batai", host.said.size == said + 1 && now.clips[1].keys.isEmpty(), host.said)
        tap("Warm", last = true)
        click(298f, 30f); save("m3-export")   // Export: sheet rakh kar band, export khulta hai
        check("filter raha", now.clips[1].filter == "warm", now.clips[1].filter)
    }

    @Test fun again() = desk(two, w = 390, h = 844) {
        pick("Adjust")
        repeat(3) { click(10f, 150f); wait(300); tap("Adjust") }   // kai baar
        save("m3-adjust-again"); click(340f, near("Done", -1f))
        check("clip waisi", now.clips == two.clips, now.clips)
    }

    private val layered = two.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 0.0, duration = 3.0)))

    @Test fun overlayTools() = desk(layered, w = 390, h = 844) {
        place("pic")!!.center.let { click(it.x, it.y) }; wait(200); save("m3-overlay-pick")
        tool("Filters"); save("m3-overlay-filters")
    }

    /** Tang phone par bhi har sheet khule-band ho (kai baar: animation ke beech crash na ho). */
    @Test fun narrow() = desk(two, w = 340, h = 700) {
        click(265f, 600f); save("m3-narrow-pick")
        repeat(3) {
            tool("Filters"); click(10f, 150f)   // Filters, preview par dabakar band
            tool("Effects"); click(10f, 150f)   // Effects
        }
        tool("Filters"); save("m3-narrow-filters"); click(10f, 150f)
        tool("Effects"); save("m3-narrow-effects"); click(10f, 150f)
        check("chuni clip hi rahi", now.clips.size == 2)
    }
}
