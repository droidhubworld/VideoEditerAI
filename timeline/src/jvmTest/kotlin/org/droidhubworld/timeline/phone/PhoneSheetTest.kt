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

    /** Garam samooh ka pehla: "Warm". */
    private fun Desk.warm() { tap("Warm"); wait(200); click(121f, near("Warm") + 55f); wait(200) }

    /** Filters, Presets, Adjust ek popup: tab badalne par sab bacha rahe, Done ek Undo, ✕ sab wapas; Compare dabane tak pehle jaisa. */
    @Test fun lookTabs() = desk(two, w = 390, h = 844) {
        pick("Filters"); warm(); tap("Adjust"); wait(300); save("m3-look-adjust"); check("filter raha", now.clips[1].filter == "warm", now.clips[1].filter); tap("Contrast"); wait(500); slide("Contrast", 30); check("contrast", now.clips[1].adjust["contrast"] == .3, now.clips[1].adjust)
        tap("Presets"); wait(300); save("m3-look-presets"); check("dono rahe", now.clips[1].filter == "warm" && now.clips[1].adjust["contrast"] == .3, now.clips[1]); tap("Filters"); wait(300); check("chuna hua samooh khula", shows("Golden"))
        tap("Done"); wait(200); check("ek Undo", history.past.size == 1 && now.clips[1].filter == "warm", history.past.size); check("popup band", !shows("Done"))
        tool("Adjust"); wait(300); tap("Filters"); wait(300); tap("Cool"); wait(200); click(121f, near("Cool") + 55f); wait(200); check("cool", now.clips[1].filter == "cool"); tap("Adjust"); wait(200); click(26f, near("Done")); wait(200)
        check("✕ = tabon ke pehle jaisa", now.clips[1].filter == "warm" && history.past.size == 1, now.clips[1].filter)
    }

    /** Naye filter: sab alag, koi tasveer ko poora kaala ya safed nahi karta, har ek kisi samooh me. */
    @Test fun newFilters() {
        val all = FilterPro.LIST; assertTrue(all.size >= 280, "${all.size}"); assertEquals(all.size, all.map { it.id }.toSet().size, all.groupBy { it.id }.filter { it.value.size > 1 }.keys.toString()); assertTrue(all.all { r -> r.groups.all { it in FilterPro.GROUPS } })
        fun at(id: String, r: Float, g: Float, b: Float) = Filters.look(id)!!.let { m -> List(3) { i -> (m[i * 3] * r + m[i * 3 + 1] * g + m[i * 3 + 2] * b + m[9 + i]).coerceIn(0f, 1f) } }
        for (r in all) { val grey = at(r.id, .5f, .5f, .5f).average(); assertTrue(grey in .32..0.68, "${r.name} $grey"); assertTrue(at(r.id, 1f, 1f, 1f).average() > .75 && at(r.id, 0f, 0f, 0f).average() < .3, r.name) }
        val looks = all.map { r -> r.name to at(r.id, .7f, .45f, .3f) + at(r.id, .2f, .4f, .7f) + at(r.id, .1f, .1f, .1f) }
        val same = looks.indices.flatMap { i -> (0 until i).filter { k -> looks[i].second.zip(looks[k].second).all { (a, b) -> kotlin.math.abs(a - b) < .004f } }.map { looks[i].first to looks[it].first } }; assertTrue(same.isEmpty(), "ek jaise $same")
        assertTrue(FilterPro.GROUPS.all { FilterPro.group(it).size >= 4 }, FilterPro.GROUPS.joinToString { "$it ${FilterPro.group(it).size}" }); assertTrue(FilterPro.IDS.all { id -> org.droidhubworld.timeline.ui.mobile.FILTER_TABS.indices.any { it != 1 && id in org.droidhubworld.timeline.ui.mobile.FILTER_TABS[it] } })
    }

    /** Dabbe ki chalti jhalak: kabhi poori asli, kabhi baayen filter / daayen asli, kabhi poori filter wali. */
    @Test fun sweepTile() {
        fun at(s: Float) = org.droidhubworld.timeline.ui.mobile.sweepAt(s)
        assertEquals(0f, at(0f)); assertEquals(1f, at(3.3f)); assertTrue(kotlin.math.abs(at(1.7f) - .5f) < .01f)
        val steps = (0..240).map { at(.5f + it * .01f) }; assertTrue(steps.zipWithNext().all { (a, b) -> b >= a }); assertTrue(at(1.9f) - at(1.5f) < .05f, "beech me dheemi")
        desk(two, w = 390, h = 844) {
            pick("Filters"); tap("B&W"); wait(300); val y = (near("B&W") + 55f).toInt(); var plain = false; var half = false; var full = false
            repeat(45) {
                wait(100); val shot = org.jetbrains.skia.Bitmap.makeFromImage(scene.render(ns))
                fun dull(x: Int) = (-20..20 step 4).sumOf { up -> shot.getColor(x, y + up).let { c -> val p = listOf(c shr 16 and 255, c shr 8 and 255, c and 255); p.max() - p.min() } } < 60
                val left = dull(100); val right = dull(142); if (left && !right && !half) { half = true; save("m3-sweep") }; if (left && right) full = true; if (!left && !right) plain = true
            }
            check("asli", plain); check("aadha-aadha", half); check("poora filter", full)
        }
    }

    @Test fun filters() = desk(two, w = 390, h = 844) {
        pick("Filters")
        save("m3-filter-tiles"); warm(); check("warm", now.clips[1].filter == "warm", now.clips[1].filter)
        click(130f, near("Intensity")); wait(200)
        val mix = now.clips[1].adjust[Filters.MIX] ?: 0.0
        check("gehrai kam", mix in -.8..(-.2), mix)
        save("m3-filters")
        tap("Apply to all"); check("sab par", now.clips[0].filter == "warm" && now.clips[0].adjust[Filters.MIX] == mix, now.clips[0])
        tap("Apply to all"); check("sab par band: pehli wapas", now.clips[0].filter == "" && now.clips[1].filter == "warm", now.clips[0])
        tap("Apply to all")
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
        // chuna hua icon beech me; doosra chuno to pehla baayen; ungli se khiskao to beech wala chuna
        fun mid(n: String) = kotlin.math.abs(place(n)!!.center.x - 195f) < 2f
        check("pehla beech me", mid("Brightness"), place("Brightness")); tap("Contrast"); wait(500); check("doosra beech me, pehla baayen", mid("Contrast") && place("Brightness")!!.center.x < 150f, place("Contrast")); save("m3-adjust-centre")
        wheel(195f, place("Contrast")!!.top - 20f, 8f); wait(900); check("khiskane par koi ek theek beech me", listOf("Saturation", "Brilliance", "Sharpen", "Clarity", "Highlights", "Shadows", "Whites", "Blacks").any { place(it) != null && mid(it) }); save("m3-adjust-swiped"); wheel(195f, place("Contrast")!!.top - 20f, -60f); wait(900); check("wapas pehla", mid("Brightness"), place("Brightness"))
        tap("Contrast"); wait(500); slide("Contrast", 30); check("contrast 30", now.clips[1].adjust["contrast"] == .3, now.clips[1].adjust)
        tap("Apply to all"); check("sab par", now.clips[0].adjust["contrast"] == .3, now.clips[0].adjust); tap("Apply to all"); check("sab par hataya", now.clips[0].adjust.isEmpty(), now.clips[0].adjust)
        save("m3-adjust-set"); tap("↺"); check("reset", now.clips == two.clips, now.clips[1].adjust)
        click(340f, near("Done", -1f))
        tap("Opacity")
        ruler(-50, one = true); check("opacity 50", now.clips[1].opacity == 0.5, now.clips[1].opacity)
        save("m3-opacity")
        click(26f, near("Done")); check("✕ se wapas", now.clips[1].opacity == 1.0, now.clips[1].opacity)
    }

    @Test fun transitions() = desk(two, w = 390, h = 844) {
        pick("Transitions")
        tap("Basic"); wait(200); click(121f, near("Basic") + 55f); wait(200); check("dissolve", now.clips[1].transition == "dissolve" && now.clips[0].transition == "", now.clips)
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
        // Filters poori timeline dhakta hai; Adjust chhota popup hai: doosri clip chuno to pehli ka badlav rahe, popup nayi par
        pick("Adjust"); tap("Contrast"); wait(500); slide("Contrast", 30); check("pehle", now.clips[1].adjust["contrast"] == .3, now.clips[1].adjust)
        click(160f, mainY); wait(400); check("badlav bacha", now.clips.map { it.adjust["contrast"] } == listOf(null, .3), now.clips.map { it.adjust })
        if (shows("Done")) { tap("Done"); wait(200) }; check("popup band", !shows("Done")); check("ek Undo", history.past.size == 1, history.past.size)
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
        click(253f, 498f); click(60f, 498f)    // popup khula ho to undo, jod aur poora parda chhupe: dabane par kuchh nahi
        check("kuchh nahi hua", now.clips[1].keys.isEmpty() && now.linked == two.linked && shows("Done"))
        warm()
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
