@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test

/** Effects ki patti: jodna, chunna, Object, khinchna, aur preview me asar. */
class PhoneFxTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0)))
    private val pic = Overlay("/v/pic.jpg", 0.0, 6.0)
    private fun Desk.pixel(x: Int, y: Int): List<Int> { settle(6); val c = Bitmap.makeFromImage(scene.render(ns)).getColor(x, y); return listOf(c shr 16 and 255, c shr 8 and 255, c and 255) }
    private fun Desk.block() = place("VHS")?.center ?: place("1994")!!.center

    /** Kuchh chuna na ho: main menu ka Effects, phir Add. */
    private fun Desk.newFx() { tool("Effects"); wait(300); tool("Add") }

    @Test fun addPickEdit() = desk(t, w = 390, h = 844) {
        newFx(); wait(400); save("v11-fx-sheet")
        check("insaan wale yahan nahi", !shows("Body Effects")); tap("Camera shake"); wait(200)
        check("bana", now.fx.singleOrNull()?.let { it.id == "shake" && it.start == 0.0 && it.duration == 3.0 && !it.all } == true, now.fx)
        tap("Flashes"); check("badla, doosra nahi", now.fx.map { it.id } == listOf("flash"), now.fx); check("ek Undo", history.past.size == 1, history.past.size)
        tap("Done"); wait(300); save("v11-fx-track"); check("patti ke tool", shows("Replace") && shows("Applies to: Main"))
        tool("Applies to: Main"); wait(300); tap("All"); check("sab par", now.fx[0].all, now.fx); tap("Done"); wait(300); click(255f, 757f); wait(200); save("v11-fx-two"); check("do", now.fx.size == 2 && FxTrack.rows(now.fx) == listOf(0, 1), now.fx)
        click(292f, 757f); wait(200); check("hata", now.fx.size == 1); check("kuchh chuna nahi", !shows("Applies to: All"))
    }
    /** Filters ki apni patti: Effects mode se filter aur Adjust; ek popup ek Undo; ✕ wapas; apni qataar; kaato, nakal, hatao. */
    @Test fun lookStrip() = desk(t.copy(fx = listOf(Fx("vhs", 0.0, 3.0))), w = 390, h = 844) {
        tool("Effects"); wait(300); save("v11-look-mode"); check("bina chune: Filters aur Adjust", shows("Filters") && shows("Adjust") && !shows("Replace"))
        tool("Filters"); wait(400); save("v11-look-sheet"); check("Presets yahan nahi", !shows("Presets") && shows("Compare")); tap("Warm"); wait(200); click(196f, near("Warm") + 55f); wait(200)
        check("patti bani", now.fx.size == 2 && now.fx[1].let { it.isLook && it.filter == "golden" && it.start == 0.0 && it.duration == 6.0 && !it.all }, now.fx); check("clip wahi", now.clips == t.clips)
        tap("Adjust"); wait(300); tap("Contrast"); wait(500); slide("Contrast", 30); check("sudhaar usi patti par", now.fx.size == 2 && now.fx[1].adjust == mapOf("contrast" to .3), now.fx); tap(EditorLabels().prop(Prop.FX_EVERY)); check("sab layer", now.fx[1].all, now.fx)
        tap("Done"); wait(300); save("v11-look-track"); check("ek Undo", history.past.size == 1, history.past.size); check("apni qataar", FxTrack.rows(now.fx) == listOf(0, 1)); check("naam", shows("Golden + Adjust · 6.0s"))
        check("patti ke tool", shows("Filters") && shows("Adjust") && shows("Applies to: All") && !shows("Replace"))
        click(255f, 757f); wait(300); check("nakal", now.fx.size == 3 && now.fx[2].isLook, now.fx); click(292f, 757f); wait(300); check("hati", now.fx.size == 2, now.fx)
        tool("Adjust"); wait(300); tap("Contrast"); wait(500); slide("Contrast", 20); click(26f, near("Done")); wait(300); check("✕ = kuchh nahi bana", now.fx.size == 2, now.fx)
        tool("Adjust"); wait(300); tap("Done"); wait(300); check("bina badle Done: khaali patti nahi", now.fx.size == 2, now.fx)
    }

    /** Patti ka rang sirf apne samay par, main par ya sab par; Compare me hat jata hai. */
    @Test fun lookShows() {
        fun see(fx: List<Fx>) = mutableListOf<List<Int>>().also { out -> desk(t.copy(overlays = listOf(pic), fx = fx), w = 390, h = 844) { out += pixel(195, 60); out += pixel(140, 240) } }
        val plain = see(emptyList())
        fun far(a: List<Int>, b: List<Int>) = a.zip(b).sumOf { abs(it.first - it.second) }
        fun grey(p: List<Int>) = p.max() - p.min() < 6
        see(listOf(Fx("look:bw", 0.0, 3.0))).let { kotlin.test.assertTrue(grey(it[0]) && far(it[1], plain[1]) < 8, "main $it $plain") }
        see(listOf(Fx("look:bw", 0.0, 3.0, all = true))).let { kotlin.test.assertTrue(grey(it[0]) && grey(it[1]), "sab $it") }
        see(listOf(Fx("look:bw", 1.0, 3.0, all = true))).let { kotlin.test.assertTrue(far(it[0], plain[0]) < 8, "bahar $it") }
        see(listOf(Fx("look:bw", 0.0, 3.0, strength = 0.0))).let { kotlin.test.assertTrue(far(it[0], plain[0]) < 8, "gehrai 0 $it") }
    }

    @Test fun cancelUndoes() = desk(t, w = 390, h = 844) { newFx(); wait(300); tap("Flashes"); check("juda", now.fx.size == 1); click(26f, near("Done")); wait(300); check("wapas", now.fx.isEmpty() && history.past.isEmpty(), now.fx) }
    @Test fun moveTrimSplit() = desk(t.copy(fx = listOf(Fx("xray", 1.0, 2.0))), w = 390, h = 844) {
        val at = place("X-ray")!!.center; click(at.x, at.y); wait(300); check("chuna", shows("Applies to: Main")); val was = now.fx[0]
        val edge = place("X-ray · 2.0s")!!
        // daayan kinara: 2 s = patti ki chaudai
        val pps = 64f; val right = 195f + 3 * pps
        if (right < 330f) { drag(right + 9, edge.center.y, right + 9 + pps, edge.center.y); check("lamba", now.fx[0].duration > 2.4 && now.fx[0].start == was.start, now.fx) }
        save("v11-fx-picked"); check("clip nahi badli", now.clips == t.clips)
    }
    /** "Main" overlay ko nahi chhoota, "All" dono ko; samay ke bahar kuchh nahi. */
    @Test fun whoGetsIt() {
        var plain = listOf<List<Int>>()
        fun see(fx: List<Fx>) = mutableListOf<List<Int>>().also { out -> desk(t.copy(overlays = listOf(pic), fx = fx), w = 390, h = 844) { out += pixel(195, 60); out += pixel(140, 240); if (fx.size == 2) save("v11-fx-both") } }
        fun far(a: List<Int>, b: List<Int>) = a.zip(b).sumOf { abs(it.first - it.second) }
        plain = see(emptyList())
        see(listOf(Fx("xray", 0.0, 3.0))).let { kotlin.test.assertTrue(far(it[0], plain[0]) > 60 && far(it[1], plain[1]) < 8, "main $it $plain") }
        see(listOf(Fx("xray", 0.0, 3.0, all = true))).let { kotlin.test.assertTrue(far(it[0], plain[0]) > 60 && far(it[1], plain[1]) > 60, "all $it $plain") }
        see(listOf(Fx("xray", 1.0, 3.0, all = true))).let { kotlin.test.assertTrue(far(it[0], plain[0]) < 8, "bahar $it") }
        // do baar ulta = seedha: dono ek saath lagte hain
        see(listOf(Fx("xray", 0.0, 3.0), Fx("night", 0.0, 3.0))).let { kotlin.test.assertTrue(it[0][1] > it[0][0] + 30, "dono $it") }
    }

    /** Naya samooh "Flash & beat": patti par aur ek clip par, dono jagah. */
    @Test fun beatEffects() {
        desk(t, w = 390, h = 844) {
            newFx(); wait(400); tap("Flash & beat"); wait(500); save("v11-fx-beat")
            for ((name, id) in listOf("Black flash" to "blackflash", "Strobe" to "strobe", "Jitter" to "jitter")) { tile(name); check(name, now.fx.singleOrNull()?.id == id, now.fx) }
            tap("Done"); wait(300); check("patti par naam", shows("Jitter · 3.0s"))
        }
        desk(t, w = 390, h = 844) { click(320f, mainY); tool("Effects"); wait(300); tap("Flash & beat"); tile("Earthquake"); check("clip par", now.clips[0].motion == "quake", now.clips[0].motion) }
    }

    /** Samooh "Film & noise": baarah ke baarah chune ja sakein, patti par naam sahi, aur project file me bachein. */
    @Test fun filmEffects() = desk(t, w = 390, h = 844) {
        newFx(); wait(400); tap("Film & noise"); wait(500); save("v11-fx-film")
        for ((name, id) in listOf("Old footage", "Fuzzy memory", "Retro flicker", "Vintage film", "Noir noise", "BW noise pulse", "VHS noise", "Video noise", "Retro noise", "Noise leak", "Black noise", "Jumpy film").zip(Effects.FILM)) {
            tile(name); check(name, now.fx.singleOrNull()?.id == id, now.fx)
        }
        tap("Done"); wait(300); check("patti par naam", shows("Jumpy film · 3.0s")); save("v11-fx-film-track")
    }

    @Test fun monoEffects() = desk(t, w = 390, h = 844) {
        newFx(); wait(400); tap("B&W"); wait(500); save("v11-fx-mono")
        for ((name, id) in listOf("B&W classic", "B&W comic", "B&W sketch", "B&W electric", "B&W flash", "B&W VHS", "B&W error", "B&W brush", "Trippy shadow", "Retro cinema").zip(Effects.MONO)) {
            tile(name); check(name, now.fx.singleOrNull()?.id == id, now.fx)
        }
    }

    /** Blur aur Light ke tab me purane ke saath naye bhi. */
    @Test fun softAndLightEffects() = desk(t, w = 390, h = 844) {
        newFx(); wait(400)
        for ((tab, all) in listOf("Blur" to listOf("Chrome blur", "Halo blur", "Radial blur", "Motion blur", "Galaxy blur", "Dynamic blur", "Smoky focus").zip(Effects.SOFT),
            "Light" to listOf("Orange leak", "God rays", "Delicate rays", "Passing light", "Light swipe", "Light pulse", "Backlight", "Sun flare", "Dreamy light", "Light bokeh", "Edge glow", "Hazy noir", "Dreamy clouds", "Whiteout").zip(Effects.LIGHT))) {
            tap(tab); wait(400); save("v11-fx-$tab"); for ((name, id) in all) { tile(name); check(name, now.fx.singleOrNull()?.id == id, now.fx) }
        }
    }

    /** Naye samooh (Cut & zoom, Decor, Frames & 3D): bade popup me grid, har effect ka naam teeno bhasha me, aur lagta bhi hai. */
    @Test fun extraShelves() {
        kotlin.test.assertEquals(37, Effects.EXTRA.size); kotlin.test.assertTrue(Effects.EXTRA.all { it in FxTrack.IDS && Effects.kind(it) >= 120 } && Effects.MORE.last() == "sparklegrain" && Effects.kind("whiteout") == 76)
        for (id in Effects.EXTRA) kotlin.test.assertTrue(org.droidhubworld.timeline.ui.mobile.FX_TABS.drop(2).any { id in it }, id)
        desk(Timeline(clips = listOf(Clip("a.mp4", duration = 5.0, motion = "none"))), w = 390, h = 844) {
            newFx(); wait(500); save("v11-extra-open"); tap("Decor"); wait(300); check("grid: sab saamne", listOf("Butterflies", "Kirakira", "Explosion").all(::shows)); save("v11-extra-decor")
            val at = place("Kirakira")!!.center; click(at.x, at.y - 30f); wait(400); check("laga", now.fx.single().id == "kirakira", now.fx); save("v11-extra-on"); check("popup bada hi, samooh wahi", shows("Dotted snow") && popupTop()!! < 560f, popupTop())
        }
    }

    /** Body effect overlay par bhi (pehle "sirf main track par" wala message aata tha); sticker par insaan nahi. Clip ko overlay banane par effect saath jaye. */
    @Test fun bodyOnOverlay() {
        val t = Timeline(clips = listOf(Clip("a.jpg", duration = 4.0, motion = "none")), overlays = listOf(Overlay("pic.png", 0.0, 4.0, width = .5)))
        desk(t, w = 390, h = 844) {
            val at = place("pic")!!.center; click(at.x, at.y); wait(200); tool("Effects"); wait(400); tap("Body Effects"); wait(300); save("fx-body-overlay"); tile("Body Outline Glow"); wait(600)
            check("overlay par laga", now.overlays[0].motion in Effects.BODY, now.overlays[0].motion to host.said); check("main wahi", now.clips[0].motion == "none", now.clips[0].motion)
        }
        val (lifted, k) = Layers.toOverlay(Timeline(clips = listOf(Clip("a.jpg", duration = 3.0, motion = "b_glow"), Clip("b.jpg", duration = 3.0))), 0, 1f)!!; kotlin.test.assertEquals("b_glow", lifted.overlays[k].motion); kotlin.test.assertFalse(Layers.loses(Clip("a.jpg", motion = "b_glow")))
    }

    /** Effects mode (user ki recording, 29 disambar): main menu wahi; Effects dabate hi timeline me sirf main aur effects; Add se popup; Done par patti chuni; Object chhota popup; ⌄ se wapas. */
    @Test fun effectsMode() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), overlays = listOf(Overlay("/v/pic.jpg", 0.0, 4.0, width = .4))), w = 390, h = 844) {
        save("mode-0"); val clock = place("0:00 / 0:06")!!.center
        tool("Effects"); wait(400); save("mode-1"); check("sirf main", popupTop() == null && !shows("Add overlay") && !shows("Add audio") && !shows("Add text") && place("pic") == null); check("main upar", mainY < 640f, mainY)
        val top = mainY; check("kuchh chuna nahi: nayi patti ke hi button", !shows("Replace") && shows("Filters") && shows("Adjust"))
        tool("Add"); wait(400); save("mode-2"); check("popup, chalane ki patti wahin", popupTop() != null && place("0:00 / 0:06")!!.center.y == clock.y, "${popupTop()} ${place("0:00 / 0:06")?.center}")
        tile("Ghost image"); wait(300); save("mode-3"); check("juda", now.fx.size == 1, now.fx); tap("Done"); wait(500); save("mode-4"); check("playhead wahin laut aaya", shows("0:00 / 0:06"))
        val row = place("Ghost image · 3.0s"); check("patti main ke neeche, chuni", row != null && row.center.y > mainY && mainY == top, "$row $mainY $top")
        tool("Applies to: Main"); wait(400); save("mode-5"); check("chhota popup, timeline dikhe", popupTop()!! > row!!.bottom, "${popupTop()} $row"); tap("All"); wait(200); check("sab par", now.fx[0].all); tap("Done"); wait(300)
        tool("Add"); wait(400); tile("Prism"); wait(300); tap("Done"); wait(400); save("mode-6"); check("doosra neeche", now.fx.size == 2 && place("Prism · 3.0s")!!.center.y > place("Ghost image")!!.center.y, now.fx)
        click(26f, scene.constraints.maxHeight - 32f); wait(400); save("mode-7"); check("poori timeline wapas", shows("Add text") && shows("Collage"))
    }

    /** Taaj wale naye effect apne-apne samooh me (alag "Premium" tab nahi); lagte hain, aur abhi sab khule. */
    @Test fun premium() {
        desk(Timeline(clips = listOf(Clip("a.jpg", duration = 4.0, motion = "none"))), w = 390, h = 844) {
            newFx(); wait(400); check("Premium tab nahi", !shows("Premium")); tap("Open & close"); wait(400); save("fx-premium-open"); tile("Shatter Out"); wait(500)
            check("laga", now.fx.single().id == "p_shatter_out", now.fx); tap("Zoom"); wait(300); save("fx-premium-zoom"); tile("Slow Pull Out"); wait(400); check("doosra", now.fx.single().id == "p_slow_pull_out", now.fx)
        }
        val tabs = org.droidhubworld.timeline.ui.mobile.FX_TABS; kotlin.test.assertEquals(EditorLabels().prop(Prop.PHONE_FX_TABS).split(',').size, tabs.size); kotlin.test.assertTrue(Pro.IDS.none { Pro.locked(it) })
        for (id in Pro.IDS) kotlin.test.assertTrue(tabs.drop(2).any { id in it }, id)
    }

    /** Collage ke khaane / overlay par pixel effect: preview me sach me dikhe, apne dabbe ke bahar kuchh na badle, aur ruke hue shuru par khulne wala effect tasveer na chhupaye. */
    @Test fun effectOnOverlay() {
        fun t(id: String) = Timeline(clips = listOf(Clip("a.jpg", duration = 4.0, motion = "none")), overlays = listOf(Overlay("/v/pic.jpg", 0.0, 4.0, x = .5, y = .5, width = .5, motion = id)))
        fun shot(id: String): Bitmap { var out: Bitmap? = null; desk(t(id), w = 390, h = 844) { wait(300); pixel(1, 1); save("fx-over-$id"); out = Bitmap.makeFromImage(scene.render(ns)) }; return out!! }
        fun off(a: Bitmap, b: Bitmap, x0: Int, y0: Int, x1: Int, y1: Int): Double { var s = 0L; var n = 0
            for (y in y0 until y1 step 3) for (x in x0 until x1 step 3) { val p = a.getColor(x, y); val q = b.getColor(x, y); for (k in intArrayOf(0, 8, 16)) s += abs((p shr k and 255) - (q shr k and 255)); n += 3 }; return s.toDouble() / n }
        val plain = shot("")
        for (id in listOf("p_corner_zoom", "p_heat_map", "p_neon_hearts", "vhs", "technicolor", "strobe")) { val now = shot(id)
            kotlin.test.assertTrue(off(plain, now, 130, 170, 260, 290) > 1.0, "$id overlay par nahi dikha: ${off(plain, now, 130, 170, 260, 290)}"); kotlin.test.assertTrue(off(plain, now, 70, 20, 120, 100) < .6, "$id bahar bhi") }
        kotlin.test.assertTrue(off(plain, shot("p_circle_open"), 130, 170, 260, 290) < .5, "ruke hue shuru par gayab")
    }
}
