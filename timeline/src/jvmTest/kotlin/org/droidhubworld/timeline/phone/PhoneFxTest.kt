@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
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

    @Test fun addPickEdit() = desk(t, w = 390, h = 844) {
        tap("Effects"); wait(400); save("v11-fx-sheet")
        check("insaan wale yahan nahi", !shows("Body Effects")); tap("Camera shake"); wait(200)
        check("bana", now.fx.singleOrNull()?.let { it.id == "shake" && it.start == 0.0 && it.duration == 3.0 && !it.all } == true, now.fx)
        tap("Flashes"); check("badla, doosra nahi", now.fx.map { it.id } == listOf("flash"), now.fx); check("ek Undo", history.past.size == 1, history.past.size)
        tap("Done"); wait(300); save("v11-fx-track"); check("patti ke tool", shows("Duplicate") && shows("Applies to: Main"))
        tool("Applies to: Main"); check("sab par", now.fx[0].all, now.fx); tool("Duplicate"); wait(200); save("v11-fx-two"); check("do", now.fx.size == 2 && FxTrack.rows(now.fx) == listOf(0, 1), now.fx)
        tool("Delete"); check("hata", now.fx.size == 1); check("mukhya patti", !shows("Applies to: All"))
    }
    @Test fun cancelUndoes() = desk(t, w = 390, h = 844) { tap("Effects"); wait(300); tap("Flashes"); check("juda", now.fx.size == 1); click(26f, near("Effects")); wait(300); check("wapas", now.fx.isEmpty() && history.past.isEmpty(), now.fx) }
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
            tap("Effects"); wait(400); tap("Flash & beat"); wait(500); save("v11-fx-beat")
            for ((name, id) in listOf("Black flash" to "blackflash", "Strobe" to "strobe", "Jitter" to "jitter")) { tile(name); check(name, now.fx.singleOrNull()?.id == id, now.fx) }
            tap("Done"); wait(300); check("patti par naam", shows("Jitter · 3.0s"))
        }
        desk(t, w = 390, h = 844) { click(320f, 744f); tool("Effects"); wait(300); tap("Flash & beat"); tile("Earthquake"); check("clip par", now.clips[0].motion == "quake", now.clips[0].motion) }
    }
}
