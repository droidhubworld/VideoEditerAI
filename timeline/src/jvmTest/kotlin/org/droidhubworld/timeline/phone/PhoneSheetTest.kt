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

/** Toolbar (ya kisi aadi qataar) ko pahiye se khiskao; `dx` 1 = 10 pixel. */
private fun Desk.wheel(x: Float, y: Float, dx: Float) {
    move(x, y)
    scene.sendPointerEvent(PointerEventType.Scroll, position = Offset(x, y), scrollDelta = Offset(dx, 0f), timeMillis = ns / 1_000_000, type = PointerType.Mouse)
    ns += 30_000_000L; settle(30)
}

/** Phone M3: clip ke tools ki sheets, 390 x 844 (tasveer build/shots/m3-*.png). Toolbar ki jagah pixel me. */
class PhoneSheetTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)))

    /** Doosri clip chuno, toolbar `scroll` (10 px ka kadam) khiskao, `x` wala tool dabao. */
    private fun Desk.tool(x: Float, scroll: Float = 0f) {
        click(320f, 744f)
        if (scroll > 0f) wheel(200f, 808f, scroll)
        click(x, 808f)
    }
    private fun Desk.undo() = click(58f, 498f)

    @Test fun filters() = desk(two, w = 390, h = 844) {
        tool(225f)
        click(147f, 636f); check("warm", now.clips[1].filter == "warm", now.clips[1].filter)
        click(253f, 569f)
        val mix = now.clips[1].adjust[Filters.MIX] ?: 0.0
        check("gehrai kam", mix < -0.15 && mix > -0.45, mix)
        save("m3-filters")
        click(273f, 485f); check("sab par", now.clips[0].filter == "warm" && now.clips[0].adjust[Filters.MIX] == mix, now.clips[0])
        click(273f, 485f); check("sab par band: pehli wapas", now.clips[0].filter == "" && now.clips[1].filter == "warm", now.clips[0])
        click(273f, 485f)
        click(340f, 485f)   // ✓
        check("rakha", now.clips.all { it.filter == "warm" })
        undo(); check("ek hi undo", now.clips.all { it.filter == "" && Filters.MIX !in it.adjust }, now.clips)
    }

    @Test fun effects() = desk(two, w = 390, h = 844) {
        val before = two.clips[1]
        tool(294f)
        save("m3-effects")
        click(54f, 650f); check("none", now.clips[1].motion == "none", now.clips[1].motion)
        click(26f, 485f)    // ✕
        check("✕ se wapas", now.clips[1] == before, now.clips[1])
        click(294f, 808f)
        click(240f, 650f); val picked = now.clips[1].motion
        click(195f, 580f); check("matra aadhi", now.clips[1].strength in 0.4..0.6 && now.clips[1].motion == picked, now.clips[1])
        click(340f, 485f)
        check("rakha", now.clips[1].motion == picked && now.clips[0].motion == two.clips[0].motion)
        undo(); check("ek hi undo", now.clips[1] == before, now.clips[1])
    }

    @Test fun adjustAndOpacity() = desk(two, w = 390, h = 844) {
        tool(365f); save("m3-adjust")
        click(340f, 527f)
        wheel(200f, 808f, 23.5f); click(200f, 808f)
        click(195f, 635f); check("opacity 50", now.clips[1].opacity == 0.5, now.clips[1].opacity)
        save("m3-opacity")
        click(26f, 527f); check("✕ se wapas", now.clips[1].opacity == 1.0, now.clips[1].opacity)
    }

    @Test fun transitions() = desk(two, w = 390, h = 844) {
        tool(342f, 23.5f)
        click(147f, 567f); check("dissolve", now.clips[1].transition == "dissolve" && now.clips[0].transition == "", now.clips)
        save("m3-transition")
        click(273f, 461f); check("sab par: pehli clip kabhi nahi", now.clips[0].transition == "", now.clips[0])
        click(340f, 461f)
        check("rakha", now.clips[1].transition == "dissolve")
    }

    /** Har transition kisi na kisi tab me hai, aur koi naam galat nahi. */
    @Test fun everyTransitionHasATab() {
        assertEquals(emptyList(), Transitions.IDS.filter { id -> JOIN_TABS.none { id in it } })
        assertTrue(JOIN_TABS.flatten().all { it in Transitions.IDS })
    }

    @Test fun rotate() = desk(two, w = 390, h = 844) {
        tool(198f, 89.5f); save("m3-rotate")
        click(147f, 690f); check("90 daayen", now.clips[1].rotate == 90, now.clips[1].rotate)
        click(240f, 690f); check("palat", Place.parse(now.clips[1].place).flipX, now.clips[1].place)
        click(273f, 625f); check("sab par", now.clips[0].rotate == 90 && Place.parse(now.clips[0].place).flipX, now.clips[0])
        click(273f, 625f); check("sab par band", now.clips[0] == two.clips[0], now.clips[0])
        click(340f, 625f)
        check("rakha", now.clips[1].rotate == 90 && Place.parse(now.clips[1].place).flipX)
    }

    @Test fun crop() = desk(two, w = 390, h = 844) {
        tool(203f, 125.5f); save("m3-crop")
        click(283f, 693f)    // 1:1
        click(75f, 815f)     // Fill frame
        save("m3-crop-fill")
        click(340f, 632f)
        val c = now.clips[1]
        check("kata aur bhara", c.crop != null && c.zoom > 1.2, "${c.crop} ${c.zoom}")
        check("pehli clip waisi", now.clips[0] == two.clips[0])
    }

    /** Kuchh chheda nahi: ✓ se na dabba badle, na preview par haath se kiya zoom. */
    @Test fun cropUntouched() = desk(Timeline(clips = listOf(two.clips[0], two.clips[1].copy(crop = CropRect(.1, .1, .5, .5), zoom = 1.2))), w = 390, h = 844) {
        val before = now
        tool(203f, 125.5f)
        click(340f, 632f)
        check("waisi hi", now == before, now.clips[1])
    }

    /** Freeze frame, Copy, Paste (patti ke aakhir me). */
    @Test fun freezeCopyPaste() = desk(two, w = 390, h = 844) {
        host.makes = true
        tool(319f, 150f); save("m11-bar")   // Copy
        check("batata hai", host.said.last() == "Copied", host.said)
        click(243f, 808f); wait(400)
        check("ruki tasveer dono ke beech", now.clips.map { it.source.substringAfterLast('/') } == listOf("a.mp4", "a_still_1.jpg", "b.mp4"), now.clips.map { it.source })
        check("3 second", now.clips[1].duration == 3.0, now.clips[1].duration)
        wheel(200f, 808f, 200f); save("m11-photo-bar")
    }

    @Test fun mask() = desk(two, w = 390, h = 844) {
        tool(272f, 125.5f)
        click(224f, 586f); check("gola, 25% naram", Mask.parse(now.clips[1].mask)?.let { it.shape == "circle" && it.feather == 0.25 } == true, now.clips[1].mask)
        save("m3-mask")
        click(195f, 673f); check("naram 50", Mask.parse(now.clips[1].mask)?.feather?.let { it in 0.4..0.6 } == true, now.clips[1].mask)
        click(80f, 731f); check("ulta", Mask.parse(now.clips[1].mask)?.reverse == true, now.clips[1].mask)
        fun turn() = Mask.parse(now.clips[1].mask)!!.turn
        click(188f, 731f); check("90°", turn() == 90.0, now.clips[1].mask)
        click(188f, 731f); click(188f, 731f); click(188f, 731f); check("poora chakkar", turn() == 0.0, now.clips[1].mask)
        // kone wala button beech (195, 219) ke charon taraf; thoda idhar-udhar 0 par chipke
        drag(300f, 87f, 327f, 219f, "m3-mask-turn"); check("button se ghuma", turn() in 35.0..65.0, now.clips[1].mask)
        click(26f, 527f); check("✕ se wapas", now.clips[1].mask == "", now.clips[1].mask)
    }

    @Test fun background() = desk(two, w = 390, h = 844) {
        tool(270f, 23.5f)
        click(320f, 488f); save("m3-background")
        click(340f, 426f)
        check("chroma laga", ChromaKey.parse(now.clips[1].chroma) != null, now.clips[1].chroma)
    }

    @Test fun locked() = desk(two, w = 390, h = 844) {
        tool(225f)
        val said = host.said.size
        click(221f, 431f)    // band Keyframe: wajah batata hai, kuchh nahi karta
        check("wajah batai", host.said.size == said + 1 && now.clips[1].keys.isEmpty(), host.said)
        click(147f, 636f)    // Warm
        click(298f, 30f); save("m3-export")   // Export: sheet rakh kar band, export khulta hai
        check("filter raha", now.clips[1].filter == "warm", now.clips[1].filter)
    }

    @Test fun again() = desk(two, w = 390, h = 844) {
        click(320f, 744f)
        repeat(3) { click(365f, 808f); click(10f, 150f) }   // Adjust kai baar
        click(365f, 808f); save("m3-adjust-again"); click(340f, 527f)
        check("clip waisi", now.clips == two.clips, now.clips)
    }

    private val layered = two.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 0.0, duration = 3.0)))

    @Test fun overlayTools() = desk(layered, w = 390, h = 844) {
        click(230f, 661f); save("m3-overlay-pick")
        click(225f, 808f); save("m3-overlay-filters")
    }

    /** Tang phone par bhi har sheet khule-band ho (kai baar: animation ke beech crash na ho). */
    @Test fun narrow() = desk(two, w = 340, h = 700) {
        click(265f, 600f); save("m3-narrow-pick")
        repeat(3) {
            click(225f, 668f); click(10f, 150f)   // Filters, preview par dabakar band
            click(294f, 668f); click(10f, 150f)   // Effects
        }
        click(225f, 668f); save("m3-narrow-filters"); click(10f, 150f)
        click(294f, 668f); save("m3-narrow-effects"); click(10f, 150f)
        check("chuni clip hi rahi", now.clips.size == 2)
    }
}
