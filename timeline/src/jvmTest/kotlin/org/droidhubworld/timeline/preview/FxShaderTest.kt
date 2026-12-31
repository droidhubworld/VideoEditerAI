package org.droidhubworld.timeline.preview

import org.droidhubworld.timeline.model.Effects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.math.abs
import java.io.File
import androidx.compose.ui.graphics.skiaImageFilter
import org.droidhubworld.timeline.model.FxPass
import org.jetbrains.skia.*

class FxShaderTest {
    @Test fun spatialKindsAreOneToNineteenInOrder() {
        assertEquals((1..19).toList(), Effects.SPATIAL.map { Effects.kind(it) })
        assertEquals(0, Effects.kind("night"))
        assertEquals(emptyList(), Effects.PENDING)
    }

    /** Skia (SkSL) shader har kind ke liye compile ho; galat likhavat par fxEffect null deta. */
    @Test fun shaderCompilesOnSkia() {
        for (group in 0 until FX_GROUPS) RuntimeEffect.makeForShader(fxSksl(group))   // galti ho to Skia ka sandesh yahin dikhe
        for (k in (1..21).toList() + Effects.MORE.map { Effects.kind(it) }) assertNotNull(fxEffect(k, 0.4f, 540f, 960f), "kind $k")
    }

    /** Naye effect ke frame: build/shots/fxcmp/<id>-<ms>-<strength>.png; makereel.py wale se milane ke liye (docs/test-steps.md). Yahan: kuchh badla zaroor. */
    @Test fun framesForTheExportComparison() {
        val dir = File("build/shots/fxcmp").apply { mkdirs() }
        val plain = Surface.makeRasterN32Premul(270, 480).also { s ->
            val c = s.canvas; c.clear(0xFF406080.toInt())
            for (y in 0..9) for (x in 0..5) c.drawRect(Rect.makeXYWH(x * 45f + 4, y * 48f + 4, 34f, 36f), Paint().apply { color = (0xFF000000.toInt()) or ((x * 45 + 20) shl 16) or ((y * 24 + 10) shl 8) or ((x + y) % 3 * 90 + 20) })
        }.makeImageSnapshot()
        File(dir, "plain.png").writeBytes(plain.encodeToData()!!.bytes)
        for (id in Effects.MORE) {
            var changed = false
            for ((ms, mix) in listOf(33 to 1f, 300 to 1f, 700 to 1f, 1100 to .5f)) {
                // baareek bunavat (bindu, rekhayein) chhote naap par bigadti hai: export wale naap par bana kar chhota karo
                val times = if (id in listOf("bwcomic", "bwsketch", "bwvhs", "bwelectric", "edgeglow", "motionblur")) 4 else 1
                val w = 270f * times; val h = 480f * times
                val big = Surface.makeRasterN32Premul(270 * times, 480 * times)
                val filter = passEffect(FxPass(Effects.kind(id), ms / 1000f, mix), w, h)!!.skiaImageFilter
                big.canvas.saveLayer(null, Paint().apply { imageFilter = filter }); big.canvas.scale(times.toFloat(), times.toFloat()); big.canvas.drawImage(plain, 0f, 0f); big.canvas.restore()
                val out = Surface.makeRasterN32Premul(270, 480)
                out.canvas.drawImageRect(big.makeImageSnapshot(), Rect.makeWH(w, h), Rect.makeWH(270f, 480f), FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR), null, true)
                val image = out.makeImageSnapshot(); File(dir, "$id-$ms-$mix.png").writeBytes((if (times > 1) big.makeImageSnapshot() else image).encodeToData()!!.bytes)
                val a = Bitmap.makeFromImage(plain); val b = Bitmap.makeFromImage(image)
                val fine = id == "sparklegrain"   // baareek daane
                if ((0 until 480 step if (fine) 2 else 20).sumOf { y -> (0 until 270 step if (fine) 2 else 9).sumOf { x -> abs((a.getColor(x, y) shr 16 and 255) - (b.getColor(x, y) shr 16 and 255)) } } > 1500) changed = true
            }
            assertTrue(changed, id)
        }
    }

    /** Unfold / roshni wali animation: poori khulne par asli tasveer, shuru me lagbhag khaali. Frame `build/shots/opening/` me: `scripts/fx_compare.py opening`. */
    @Test fun openingEndsAtThePlainPicture() {
        val dir = File("build/shots/opening").apply { mkdirs() }; val plain = Image.makeFromEncoded(File("build/shots/fxcmp/plain.png").takeIf { it.isFile }?.readBytes() ?: return framesForTheExportComparison().also { openingEndsAtThePlainPicture() })
        val a = Bitmap.makeFromImage(plain)
        assertEquals(ANIM_PARTS, org.droidhubworld.timeline.model.AnimPro.LIST.map { it.shader }.toSet())
        for (r in org.droidhubworld.timeline.model.AnimPro.LIST) runCatching { RuntimeEffect.makeForShader(fxSksl(fxGroup(org.droidhubworld.timeline.model.ShaderAnim.kind(r.id)))) }.exceptionOrNull()?.let { println("SHADER ${r.shader}: ${it.message?.take(400)}"); throw it }
        for (id in org.droidhubworld.timeline.model.ShaderAnim.IDS) for (p in listOf(0f, .25f, .5f, .75f, 1f)) {
            val out = Surface.makeRasterN32Premul(270, 480); out.canvas.clear(0xFF000000.toInt())
            val filter = passEffect(FxPass(org.droidhubworld.timeline.model.ShaderAnim.kind(id), p * 1.2f, p), 270f, 480f)!!.skiaImageFilter
            out.canvas.saveLayer(null, Paint().apply { imageFilter = filter }); out.canvas.drawImage(plain, 0f, 0f); out.canvas.restore()
            val image = out.makeImageSnapshot(); File(dir, "$id-$p.png").writeBytes(image.encodeToData()!!.bytes)
            val b = Bitmap.makeFromImage(image); fun gap() = (0 until 480 step 10).sumOf { y -> (0 until 270 step 9).sumOf { x -> abs((a.getColor(x, y) and 255) - (b.getColor(x, y) and 255)) } } / 1440.0
            if (p == .5f) {   // gol kati tasveer (overlay): kaale par, taaki rang aur kinara dono dikhein
                val round = Surface.makeRasterN32Premul(270, 480); round.canvas.clear(0)
                round.canvas.saveLayer(null, null); round.canvas.clipPath(PathBuilder().apply { addCircle(135f, 240f, 110f) }.detach(), ClipMode.INTERSECT, true); round.canvas.drawImage(plain, 0f, 0f); round.canvas.restore()
                val on = Surface.makeRasterN32Premul(270, 480); on.canvas.clear(0xFF000000.toInt())
                on.canvas.saveLayer(null, Paint().apply { imageFilter = filter }); on.canvas.drawImage(round.makeImageSnapshot(), 0f, 0f); on.canvas.restore()
                File("build/shots/openingcut").apply { mkdirs() }.let { File(it, "$id-$p.png") }.writeBytes(on.makeImageSnapshot().encodeToData()!!.bytes)
                val lone = Surface.makeRasterN32Premul(270, 480); lone.canvas.clear(0xFF00FF00.toInt()); lone.canvas.saveLayer(null, Paint().apply { imageFilter = filter }); lone.canvas.drawImage(round.makeImageSnapshot(), 0f, 0f); lone.canvas.restore()
                if (id !in org.droidhubworld.timeline.model.AnimPro.run { tab("cards") + tab("motion") }) assertEquals(0xFF00FF00.toInt(), Bitmap.makeFromImage(lone.makeImageSnapshot()).getColor(3, 3), "$id: khaali kona khaali hi")
            }
            if (p == 1f) assertTrue(gap() < 2, "$id ${gap()}") else if (p == .25f) assertTrue(gap() > 6, "$id ${gap()}")
        }
    }

    /** Dhundhle transition (`Transitions.BLUR`): sire par kuchh nahi, beech me asar. Frame `build/shots/joinfx/`: `scripts/fx_extra_compare.py`. */
    @Test fun blurJoins() {
        val dir = File("build/shots/joinfx").apply { mkdirs() }; val plain = Image.makeFromEncoded(File("build/shots/fxcmp/plain.png").takeIf { it.isFile }?.readBytes() ?: return framesForTheExportComparison().also { blurJoins() })
        val a = Bitmap.makeFromImage(plain); val t = org.droidhubworld.timeline.model.Transitions
        for (id in t.BLUR) {
            assertEquals(null, t.fx(id, 0f)); assertEquals(null, t.fx(id, 1f)); assertEquals(null, t.fx("dissolve", .5f))
            for (p in listOf(.004f, .2f, .5f, .8f)) {
                val out = Surface.makeRasterN32Premul(270, 480); val filter = passEffect(t.fx(id, p)!!, 270f, 480f)!!.skiaImageFilter
                out.canvas.saveLayer(null, Paint().apply { imageFilter = filter }); out.canvas.drawImage(plain, 0f, 0f); out.canvas.restore()
                val image = out.makeImageSnapshot(); File(dir, "$id-$p.png").writeBytes(image.encodeToData()!!.bytes); val b = Bitmap.makeFromImage(image)
                val gap = (0 until 480 step 10).sumOf { y -> (0 until 270 step 9).sumOf { x -> abs((a.getColor(x, y) and 255) - (b.getColor(x, y) and 255)) } } / 1440.0
                if (p < .01f) assertTrue(gap < 7, "$id $gap") else if (p == .5f) assertTrue(gap > 8, "$id $gap")
            }
        }
        // jaati aur aati clip par ek hi asar, ek ke baad ek
        assertEquals(.3f, t.fx("shot", .3f)!!.seconds); assertTrue(t.fx("shot", .3f, "cubein")!!.seconds < .05f)
    }
}
