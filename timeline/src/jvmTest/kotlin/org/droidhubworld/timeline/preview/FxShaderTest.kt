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
        for (k in 1..21 + Effects.MORE.size) assertNotNull(fxEffect(k, 0.4f, 540f, 960f), "kind $k")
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
                val out = Surface.makeRasterN32Premul(270, 480)
                val filter = passEffect(FxPass(Effects.kind(id), ms / 1000f, mix), 270f, 480f)!!.skiaImageFilter
                out.canvas.drawImage(plain, 0f, 0f, Paint().apply { imageFilter = filter })
                val image = out.makeImageSnapshot(); File(dir, "$id-$ms-$mix.png").writeBytes(image.encodeToData()!!.bytes)
                val a = Bitmap.makeFromImage(plain); val b = Bitmap.makeFromImage(image)
                if ((0 until 480 step 20).sumOf { y -> (0 until 270 step 9).sumOf { x -> abs((a.getColor(x, y) shr 16 and 255) - (b.getColor(x, y) shr 16 and 255)) } } > 1500) changed = true
            }
            assertTrue(changed, id)
        }
    }
}
