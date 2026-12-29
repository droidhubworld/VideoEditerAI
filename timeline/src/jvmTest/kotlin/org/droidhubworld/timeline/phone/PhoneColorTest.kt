package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.Detail
import org.droidhubworld.timeline.preview.detailEffect
import org.droidhubworld.timeline.preview.lutEffect
import org.jetbrains.skia.*
import androidx.compose.ui.graphics.skiaImageFilter
import java.io.File
import kotlin.math.abs
import kotlin.test.*

/** Naye filter, Brilliance, Clarity aur HSL. */
class PhoneColorTest {
    private fun apply(m: FloatArray, r: Float, g: Float, b: Float) = List(3) { m[it * 3] * r + m[it * 3 + 1] * g + m[it * 3 + 2] * b + m[9 + it] }
    @Test fun filtersStayInRangeAndDiffer() {
        assertEquals(25, Filters.MORE.size)
        for (id in Filters.MORE) { val m = Filters.look(id)!!; val grey = apply(m, .5f, .5f, .5f); assertTrue(grey.average() in .3..0.7, "$id $grey"); assertTrue(apply(m, 1f, 1f, 1f).average() > .55, id) }
        val looks = Filters.MORE.map { apply(Filters.look(it)!!, .6f, .45f, .35f) }; for (i in looks.indices) for (k in 0 until i) assertTrue(looks[i].zip(looks[k]).sumOf { (a, b) -> abs(a - b).toDouble() } > .03, "${Filters.MORE[i]} = ${Filters.MORE[k]}")
        val none = Filters.look("film", mapOf(Filters.MIX to -1.0))!!; assertTrue(apply(none, .2f, .5f, .8f).zip(listOf(.2f, .5f, .8f)).all { (a, b) -> abs(a - b) < .002f })
    }
    @Test fun brillianceBecomesOtherSliders() {
        val lit = Adjust.lit(mapOf("brilliance" to 1.0, "shadows" to .6)); assertFalse("brilliance" in lit); assertEquals(1.0, lit["shadows"]); assertTrue(lit["clarity"]!! > 0 && lit["highlights"]!! < 0)
        assertNull(Filters.look("", mapOf("clarity" to 1.0, "hsl0h" to .5))); assertNotNull(Filters.look("", mapOf("brilliance" to 1.0)))
    }
    @Test fun hslTouchesOnlyItsColour() {
        fun go(n: Map<String, Double>, vararg c: Float) = c.also { Hsl.change(it, Hsl.numbers(n)!!) }
        val red = go(mapOf("hsl0s" to -1.0), .9f, .15f, .15f); assertTrue(red.max() - red.min() < .02f)
        val blue = go(mapOf("hsl0s" to -1.0), .15f, .25f, .9f); assertTrue(abs(blue[2] - .9f) < .01f && abs(blue[0] - .15f) < .01f)
        val grey = go(mapOf("hsl3l" to 1.0), .4f, .4f, .4f); assertContentEquals(floatArrayOf(.4f, .4f, .4f), grey)
        val green = go(mapOf("hsl3h" to 1.0), .1f, .8f, .1f); assertTrue(green[2] > .3f)   // hara -> firozi
        assertNull(Hsl.lut(mapOf("saturation" to 1.0))); assertTrue(Hsl.owns("hsl7l") && !Hsl.owns("hsl8l") && Adjust.known("clarity"))
    }
    /** `scripts/fx_compare.py color` ke frame. */
    @Test fun frames() {
        val dir = File("build/shots/color").apply { mkdirs() }; val plain = Image.makeFromEncoded(File("build/shots/fxcmp/plain.png").takeIf { it.isFile }?.readBytes() ?: return)
        fun save(n: String, f: ImageFilter?, c: ColorFilter?) { val s = Surface.makeRasterN32Premul(270, 480); s.canvas.saveLayer(null, Paint().apply { imageFilter = f }); s.canvas.drawImage(plain, 0f, 0f, Paint().apply { colorFilter = c }); s.canvas.restore(); File(dir, "$n.png").writeBytes(s.makeImageSnapshot().encodeToData()!!.bytes) }
        val looks = LinkedHashMap<String, String>()   // Reel.kt ka `look` jaisa
        fun note(n: String, id: String, a: Map<String, Double>) { val (black, white, k) = Filters.tone(a); val lit = Adjust.lit(a)
            looks[n] = "{\"matrix\":${Filters.grade(id, a).toList()},\"add\":${Filters.shift(id, a).toList()},\"black\":$black,\"white\":$white,\"contrast\":$k" + (Adjust.DETAIL - "brilliance").joinToString("") { ",\"$it\":${lit[it] ?: 0.0}" } + (Hsl.numbers(a)?.let { ",\"hsl\":${it.toList()}" } ?: "") + "}" }
        val hsl = mapOf("hsl0h" to 1.0, "hsl2s" to -1.0, "hsl3l" to .8, "hsl5s" to .6, "hsl6h" to -.7)
        Filters.MORE.forEach { note(it, it, emptyMap()) }; note("clarity", "", mapOf("clarity" to 1.0)); note("soft", "", mapOf("clarity" to -1.0)); note("brilliance", "", mapOf("brilliance" to 1.0)); note("hsl", "", hsl)
        File(dir, "looks.json").writeText(looks.entries.joinToString(",", "{", "}") { "\"${it.key}\":${it.value}" })
        for (id in Filters.MORE) save(id, null, Filters.look(id)!!.let { m -> ColorFilter.makeMatrix(ColorMatrix(m[0], m[1], m[2], 0f, m[9], m[3], m[4], m[5], 0f, m[10], m[6], m[7], m[8], 0f, m[11], 0f, 0f, 0f, 1f, 0f)) })
        for ((n, a) in listOf("clarity" to mapOf("clarity" to 1.0), "soft" to mapOf("clarity" to -1.0), "brilliance" to mapOf("brilliance" to 1.0))) { val lit = Adjust.lit(a); val m = Filters.look("", a)
            save(n, detailEffect(Detail.of { (lit[it] ?: 0.0).toFloat() }, .25f, 0f)!!.skiaImageFilter, m?.let { ColorFilter.makeMatrix(ColorMatrix(it[0], it[1], it[2], 0f, it[9], it[3], it[4], it[5], 0f, it[10], it[6], it[7], it[8], 0f, it[11], 0f, 0f, 0f, 1f, 0f)) }) }
        save("hsl", lutEffect(Hsl.lut(mapOf("hsl0h" to 1.0, "hsl2s" to -1.0, "hsl3l" to .8, "hsl5s" to .6, "hsl6h" to -.7))!!, null)!!.skiaImageFilter, null)
    }
    @Test fun sheets() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0))), w = 390, h = 844) {
        click(320f, mainY); wait(200); tool("Filters"); wait(300); tap("Red"); wait(200); save("color-filters"); tap("Dark crimson"); wait(200); check("filter", now.clips[0].filter == "crimson", now.clips[0].filter); tap("Done"); wait(300)
        tool("Adjust"); wait(300); check("naye", shows("Brilliance") && shows("Clarity")); tap("Clarity"); wait(500); slide("Clarity", 20); check("clarity", now.clips[0].adjust["clarity"] == .2, now.clips[0].adjust); save("color-adjust")
        tap("HSL"); wait(300); tap("Saturation"); wait(100); repeat(2) { click(195f - 25 * 7, near("Done", 140f)) }; save("color-hsl"); check("hsl", now.clips[0].adjust["hsl0s"] == -.5, now.clips[0].adjust)
        tap("↺"); wait(200); check("sirf hsl gaya", now.clips[0].adjust.keys == setOf("clarity"), now.clips[0].adjust); tap("Done")
    }

    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))

    /** Motion blur ka apna popup: Blur, Blend, Direction, Times aur Reset. */
    @Test fun motionBlur() = desk(one, w = 390, h = 844) {
        click(232f, mainY); wait(300); tool("Motion blur"); wait(300)
        ruler(25); check("blur", (now.clips[0].adjust["motionBlur"] ?: 0.0) > .2, now.clips[0].adjust); save("v11-motion-blur")
        tap("Blend"); ruler(10); check("blend", (now.clips[0].adjust["blurBlend"] ?: 0.0) > .05, now.clips[0].adjust)
        tap("More"); wait(200); tap("Back"); tap("4×"); save("v11-motion-blur-more")
        check("disha aur kitni baar", now.clips[0].adjust["blurSide"] == -1.0 && now.clips[0].adjust["blurTimes"] == 4.0, now.clips[0].adjust)
        assertEquals(MotionBlur(MotionBlur.of(now.clips[0].adjust)!!.amount, MotionBlur.of(now.clips[0].adjust)!!.blend, -1, 4), MotionBlur.of(now.clips[0].adjust))
        tap("↺  Reset"); wait(200); check("sab hata", now.clips[0].adjust.isEmpty(), now.clips[0].adjust)
    }
}
