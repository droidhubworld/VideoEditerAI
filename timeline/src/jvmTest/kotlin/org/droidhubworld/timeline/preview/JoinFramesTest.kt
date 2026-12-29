package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.skiaImageFilter
import org.droidhubworld.timeline.model.Transitions
import org.jetbrains.skia.*
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import java.io.File
import kotlin.test.*

/** Har transition ke frame, theek waise jaise preview aur phone export banate hain (`Transitions.pose` + `regions`): `scripts/join_compare.py` inhe desktop export se milata hai. */
class JoinFramesTest {
    private val w = 270; private val h = 480
    private fun picture(top: Int, low: Int, spot: Int): Image = Surface.makeRasterN32Premul(w, h).run {
        fun mix(shift: Int, y: Int) = ((top shr shift and 255) * (h - y) + (low shr shift and 255) * y) / h
        for (y in 0 until h) canvas.drawRect(Rect.makeXYWH(0f, y.toFloat(), w.toFloat(), 1f), Paint().apply { color = 0xFF000000.toInt() or (mix(16, y) shl 16) or (mix(8, y) shl 8) or mix(0, y) })
        for (i in 0 until 6) canvas.drawRect(Rect.makeXYWH(20f + i * 40, 60f + i * 55, 60f, 40f), Paint().apply { color = spot; alpha = 120 + i * 20 })
        canvas.drawCircle(150f, 250f, 70f, Paint().apply { color = 0xFFF2D8C0.toInt() }); makeImageSnapshot()
    }

    @Test fun frames() {
        val old = picture(0xFFB04A2A.toInt(), 0xFF3A1030.toInt(), 0xFF20D0A0.toInt()); val new = picture(0xFF2A6AB0.toInt(), 0xFF103A20.toInt(), 0xFFE0C020.toInt())
        val dir = File("build/shots/joinframes").apply { deleteRecursively(); mkdirs() }
        fun save(name: String, i: Image) = File(dir, "$name.png").writeBytes(i.encodeToData()!!.bytes)
        save("old", old); save("new", new)
        for (id in Transitions.ALL - "") for ((p, ease) in listOf(.2f to "", .4f to "", .6f to "", .8f to "", .4f to "cubeinout", .6f to "cubein")) {
            val on = Surface.makeRasterN32Premul(w, h); val c = on.canvas; c.drawImage(new, 0f, 0f)
            val pose = Transitions.pose(id, p, ease); c.save()
            Transitions.regions(pose, w.toFloat(), h.toFloat())?.let { all ->
                val path = PathBuilder().apply { for (xy in all) { moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); closePath() } }.detach()
                c.translate(w * pose.shiftX, h * pose.shiftY); c.clipPath(path); c.translate(-w * pose.shiftX, -h * pose.shiftY) }
            c.translate(w * pose.shiftX, h * pose.shiftY); c.translate(w / 2f, h / 2f); c.scale(pose.scale, pose.scale); c.translate(-w / 2f, -h / 2f)
            c.drawImageRect(old, Rect.makeWH(w.toFloat(), h.toFloat()), Rect.makeWH(w.toFloat(), h.toFloat()), SamplingMode.LINEAR, Paint().apply { alpha = (pose.alpha.coerceIn(0f, 1f) * 255).toInt(); pose.veil?.let { imageFilter = passEffect(it, w.toFloat(), h.toFloat())!!.skiaImageFilter } }, true); c.restore()   // naye: parde ka shader
            if (pose.cover > 0) c.drawRect(Rect.makeWH(w.toFloat(), h.toFloat()), Paint().apply { color = if (pose.white) -1 else 0xFF000000.toInt(); alpha = (pose.cover.coerceIn(0f, 1f) * 255).toInt() })
            save("$id-$p$ease", on.makeImageSnapshot())
        }
        assertEquals((Transitions.ALL.size - 1) * 6 + 2, dir.list()!!.size)
    }
}
