package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Vibrance (aur overlay par HSL), Preset sehejne ka button upar, do ◆ ke beech graph, Background Fit. */
class PhoneFourTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val over = one.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = .6)))
    private fun sat(c: FloatArray) = c.max().let { t -> if (t == 0f) 0f else (t - c.min()) / t }

    @Test fun vibranceMaths() {
        fun lit(v: Float, vararg c: Float) = floatArrayOf(*c).also { Hsl.change(it, FloatArray(24), v) }
        val dull = floatArrayOf(.5f, .55f, .7f); val deep = floatArrayOf(.1f, .1f, .95f); val skin = floatArrayOf(.8f, .62f, .5f)
        val up = sat(lit(1f, *dull)) / sat(dull); assertTrue(up > 1.3f, "$up"); assertTrue(sat(lit(1f, *deep)) / sat(deep) < 1.1f, "gehra lagbhag wahi")
        assertTrue(sat(lit(1f, *skin)) / sat(skin) < up, "twacha kam"); assertTrue(sat(lit(-1f, *dull)) < sat(dull) * .6f); assertTrue(lit(1f, .4f, .4f, .4f).all { abs(it - .4f) < 1e-4 })
        assertNull(Hsl.lut(mapOf("vibrance" to 0.0))); assertNotNull(Hsl.lut(mapOf("vibrance" to .5))); assertNotSame(Hsl.lut(mapOf("vibrance" to .5)), Hsl.lut(mapOf("vibrance" to -.5)))
        assertNull(Filters.look("", mapOf("vibrance" to .5)), "matrix ka kaam nahi"); assertTrue("vibrance" in Adjust.OVER && "clarity" in Adjust.OVER && "grain" !in Adjust.OVER)
    }
    @Test fun overlayColours() = desk(over, w = 390, h = 844) {
        click(195f, 250f); wait(400); tool("Adjust"); wait(500); tap("Vibrance"); wait(600); slide("Vibrance", 50); wait(200); save("four-vibrance"); check("vibrance", now.overlays[0].adjust["vibrance"] == .5, now.overlays[0].adjust)
        tap("HSL"); wait(300); save("four-hsl"); tap("Saturation"); wait(100); repeat(2) { click(195f - 25 * 7, near("Done", 140f)) }; check("overlay par hsl", now.overlays[0].adjust["hsl0s"] == -.5, now.overlays[0].adjust); check("main wahi", now.clips == over.clips)
    }
    @Test fun saveOnTop() = desk(one, w = 390, h = 844) {
        click(320f, mainY); wait(300); tool("Filters"); wait(400); tap("Presets"); wait(400); save("four-preset"); val b = place("＋ Save current as preset"); check("button dikhta hai", b != null); check("upar", b!!.center.y < place("Done")!!.center.y + 70f, b)
    }
    @Test fun overlayPresetKeepsGraphs() { val g = Grade().withCurve(0, listOf(Dot(0.0, .1), Dot(1.0, .8))).write(); val o = Overlay("x.jpg", grade = g); val p = Presets.of("Mera", o); assertEquals(g, p.grade)
        val on = PresetMark.put(Overlay("y.jpg"), Presets.decode(Presets.encode(listOf(p))).single(), p.key); assertEquals(g, on.grade); assertEquals("", PresetMark.strip(on).grade) }

    @Test fun graphMark() = desk(one.copy(clips = one.clips.map { it.copy(keys = Keys.write(listOf(Key(0.0, ease = "bounce"), Key(2.0, scale = 1.5), Key(4.0)))) }), w = 390, h = 844) {
        click(320f, mainY); wait(400); save("four-mark"); check("naam", shows("Bounce")); check("seedhi chaal par nahi", !shows("Linear"))
        val m = place("Bounce")!!.center; click(m.x, m.y); wait(700); save("four-mark-open"); check("Graphs khula", shows("Graphs") && shows("Custom")); check("kuchh badla nahi", history.past.isEmpty())
    }
    @Test fun fit() { assertTrue(Pro.has("p_background_fit")); assertEquals("Background Fit", Pro.name("p_background_fit")) }
}
