package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.skiaImageFilter
import org.droidhubworld.timeline.model.Effects
import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.model.Pro
import org.jetbrains.skia.*
import java.io.File
import kotlin.math.abs
import kotlin.test.*

/** Premium effects, ek-ek karke: shader banta hai, samay ke saath sach me kuchh karta hai, aur frame `build/shots/pro` me (desktop ke numba se milaan: scripts/pro_compare.py). */
class ProShaderTest {
    private val w = 270; private val h = 480
    private val picture: Image by lazy {
        val f = File(System.getProperty("user.home"), ".cache/videomaker-work/media/pro.jpg")
        val src = if (f.exists()) Image.makeFromEncoded(f.readBytes()) else null
        val s = Surface.makeRasterN32Premul(w, h)
        if (src != null) s.canvas.drawImageRect(src, Rect.makeWH(src.width.toFloat(), src.height.toFloat()), Rect.makeWH(w.toFloat(), h.toFloat()), SamplingMode.LINEAR, null, true)
        else { val c = s.canvas; for (y in 0 until h step 20) for (x in 0 until w step 20) c.drawRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), 20f, 20f), Paint().apply { color = Color.makeRGB(40 + x * 180 / w, 60 + y * 150 / h, if ((x + y) / 20 % 2 == 0) 90 else 190) }); c.drawCircle(135f, 180f, 60f, Paint().apply { color = Color.makeRGB(240, 200, 170) }) }
        s.makeImageSnapshot()
    }
    private fun shot(id: String, t: Double, left: Double): Image {
        val out = Surface.makeRasterN32Premul(w, h)
        out.canvas.drawImage(picture, 0f, 0f, Paint().apply { imageFilter = passEffect(Pro.pass(id, t, left, 1.0)!!, w.toFloat(), h.toFloat())!!.skiaImageFilter })
        return out.makeImageSnapshot()
    }
    private fun off(a: Image, b: Image): Double { val x = Bitmap.makeFromImage(a); val y = Bitmap.makeFromImage(b); var s = 0L; var n = 0
        for (j in 0 until h step 6) for (i in 0 until w step 6) { val p = x.getColor(i, j); val q = y.getColor(i, j); for (k in intArrayOf(0, 8, 16)) s += abs((p shr k and 255) - (q shr k and 255)); n += 3 }; return s.toDouble() / n }

    @Test fun everyOneWorks() {
        val dir = File("build/shots/pro").apply { deleteRecursively(); mkdirs() }
        File(dir, "plain.png").writeBytes(picture.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        val bad = ArrayList<String>()
        for (r in Pro.LIST) {
            val problem = runCatching { RuntimeEffect.makeForShader(fxSksl(fxGroup(Pro.kind(r.id)))) }.exceptionOrNull()
            if (problem != null) { bad += "${r.name}: ${problem.message?.lines()?.take(3)}"; continue }
            val shots = TIMES.map { shot(r.id, it, 2.4 - it).also { im -> File(dir, "${r.id}-$it.png").writeBytes(im.encodeToData(EncodedImageFormat.PNG)!!.bytes) } }
            if (shots.maxOf { off(it, picture) } < .6) bad += "${r.name}: kuchh nahi badla ${shots.maxOf { off(it, picture) }}"
        }
        println("PRO kul ${Pro.LIST.size}, shader ${Pro.LIST.map { fxGroup(Pro.kind(it.id)) }.distinct().size}")
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    @Test fun listIsSane() {
        assertEquals(Pro.IDS.size, Pro.IDS.toSet().size, "id dohraye: " + Pro.IDS.groupBy { it }.filter { it.value.size > 1 }.keys)
        assertTrue(Pro.IDS.none { it in Effects.IDS || it in Effects.MORE || it in Effects.BODY }); assertTrue(FxTrack.IDS.containsAll(Pro.IDS)); assertTrue(Pro.LIST.all { it.group in Pro.GROUPS && it.move in PRO_MOVE && it.look in PRO_LOOK && it.over in PRO_OVER }, "anjaan samooh / hissa")
        assertEquals(Pro.LIST.size, Pro.LIST.map { listOf(it.move, it.look, it.over) + it.values.toList() }.toSet().size, "do effect bilkul ek jaise")
    }
    /** `pk( .. pk( .. ) )` Skia galat jodta hai (flip wale chaar effect isi se khaali aate the). */
    @Test fun noNestedPick() {
        for (line in (PRO_MOVES + PRO_LOOKS + PRO_OVERS + PRO_BACK).lines()) { var from = line.indexOf("pk("); while (from >= 0) { var depth = 0; var i = from + 2
            do { if (line[i] == '(') depth++ else if (line[i] == ')') depth--; i++ } while (depth > 0); assertFalse("pk(" in line.substring(from + 3, i), line); from = line.indexOf("pk(", from + 3) } }
    }
    companion object { val TIMES = listOf(.1, .45, .8, 1.25, 1.7, 2.2) }
}
