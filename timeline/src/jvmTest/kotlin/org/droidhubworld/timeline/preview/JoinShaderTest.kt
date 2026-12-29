package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.skiaImageFilter
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.*
import java.io.File
import kotlin.math.abs
import kotlin.test.*

/** Naye transitions, ek-ek karke: shader banta hai, 0 par sirf jaati clip, 1 par sirf aati clip, beech me badalta hai. Frame `build/shots/join` me (desktop se milaan: scripts/joinpro_compare.py). */
class JoinShaderTest {
    private val w = 135; private val h = 240
    private fun picture(name: String, tint: Int): Image {
        val f = File(System.getProperty("user.home"), ".cache/videomaker-work/media/$name"); val s = Surface.makeRasterN32Premul(w, h)
        val src = if (f.exists()) Image.makeFromEncoded(f.readBytes()) else null
        if (src != null) { val k = maxOf(w / src.width.toFloat(), h / src.height.toFloat()); s.canvas.drawImageRect(src, Rect.makeXYWH((src.width - w / k) / 2, (src.height - h / k) / 2, w / k, h / k), Rect.makeWH(w.toFloat(), h.toFloat()), SamplingMode.LINEAR, null, true) }
        else for (y in 0 until h step 16) for (x in 0 until w step 16) s.canvas.drawRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), 16f, 16f), Paint().apply { color = Color.makeRGB((x + tint) and 255, (y / 2 + tint * 2) and 255, tint) })
        return s.makeImageSnapshot()
    }
    private val old by lazy { picture("pro.jpg", 200) }
    private val new by lazy { picture("3.jpg", 60) }
    private fun shot(id: String, p: Float): Image {
        val both = Surface.makeRasterN32Premul(w, h); both.canvas.drawImage(new, 0f, 0f)
        val pose = Transitions.pose(id, p)
        both.canvas.drawImage(old, 0f, 0f, Paint().apply { alpha = (pose.alpha * 255 + .5f).toInt(); pose.veil?.let { imageFilter = passEffect(it, w.toFloat(), h.toFloat())!!.skiaImageFilter } })
        val pass = Transitions.fx(id, p) ?: return both.makeImageSnapshot()
        val out = Surface.makeRasterN32Premul(w, h)
        out.canvas.drawImage(both.makeImageSnapshot(), 0f, 0f, Paint().apply { imageFilter = passEffect(pass, w.toFloat(), h.toFloat())!!.skiaImageFilter }); return out.makeImageSnapshot()
    }
    private fun off(a: Image, b: Image): Double { val x = Bitmap.makeFromImage(a); val y = Bitmap.makeFromImage(b); var s = 0L; var n = 0
        for (j in 0 until h step 6) for (i in 0 until w step 6) { val p = x.getColor(i, j); val q = y.getColor(i, j); for (k in intArrayOf(0, 8, 16)) s += abs((p shr k and 255) - (q shr k and 255)); n += 3 }; return s / n.toDouble() }

    @Test fun everyOneWorks() {
        val dir = File("build/shots/join").apply { deleteRecursively(); mkdirs() }
        File(dir, "old.png").writeBytes(old.encodeToData()!!.bytes); File(dir, "new.png").writeBytes(new.encodeToData()!!.bytes)
        val bad = java.util.Collections.synchronizedList(ArrayList<String>())
        old; new; for (r in JoinPro.LIST) runCatching { shot(r.id, .5f) }   // shader ek-ek karke banein, phir kaam saath-saath
        JoinPro.LIST.parallelStream().forEach { r -> runCatching {
            r.takeIf { !it.plain }?.let { RuntimeEffect.makeForShader(fxSksl(fxGroup(JoinPro.pose(it.id, .5f)!!.veil!!.kind))) }
            r.takeIf { it.moves }?.let { RuntimeEffect.makeForShader(fxSksl(fxGroup(JoinPro.fx(it.id, .5f)!!.kind))) }
            val a = off(shot(r.id, .002f), old); val b = off(shot(r.id, .998f), new)
            if (a > 3.5) bad += "${r.name}: shuru me jaati clip nahi $a"; if (b > 3.5) bad += "${r.name}: ant me aati clip nahi $b"
            if (off(shot(r.id, 0f), old) > .6 || off(shot(r.id, 1f), new) > .6) bad += "${r.name}: siron par badla ${off(shot(r.id, 0f), old)} ${off(shot(r.id, 1f), new)}"
            for (p in TIMES) File(dir, "${r.id}-$p.png").writeBytes(shot(r.id, p).encodeToData()!!.bytes)
        }.onFailure { bad += "${r.name}: ${it.message?.lines()?.take(4)}" } }
        println("JOIN kul ${JoinPro.LIST.size}, parda ${JoinPro.LIST.map { it.field }.distinct().size}, chaal ${JoinPro.LIST.map { Triple(it.move, it.look, it.over) }.distinct().size}")
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    @Test fun listIsSane() {
        assertEquals(JoinPro.IDS.size, JoinPro.IDS.toSet().size, "id dohraye: " + JoinPro.IDS.groupBy { it }.filter { it.value.size > 1 }.keys)
        assertTrue(JoinPro.LIST.all { r -> r.groups.all { it in JoinPro.GROUPS } }, JoinPro.LIST.filter { r -> r.groups.any { it !in JoinPro.GROUPS } }.joinToString { it.name })
        assertTrue(JoinPro.GROUPS.all { JoinPro.group(it).size >= 8 }, JoinPro.GROUPS.joinToString { "$it ${JoinPro.group(it).size}" }); assertTrue(JoinPro.IDS.none { it in Transitions.IDS || it in Transitions.MORE })
        val same = JoinPro.LIST.groupBy { listOf(it.field, it.move, it.look, it.over) + it.edge.toList() + it.values.toList() }.filter { it.value.size > 1 }.values.map { l -> l.map { it.name } }; assertTrue(same.isEmpty(), "ek jaise $same")
    }
    @Test fun noNestedPick() {
        for (line in (JOIN_FIELDS + JOIN_EDGE + JOIN_MOVES + JOIN_LOOKS).lines()) { var from = line.indexOf("pk("); while (from >= 0) { var depth = 0; var i = from + 2
            do { if (line[i] == '(') depth++ else if (line[i] == ')') depth--; i++ } while (depth > 0); assertFalse("pk(" in line.substring(from + 3, i), line); from = line.indexOf("pk(", from + 3) } }
    }
    companion object { val TIMES = listOf(.15f, .35f, .5f, .65f, .85f) }
}
