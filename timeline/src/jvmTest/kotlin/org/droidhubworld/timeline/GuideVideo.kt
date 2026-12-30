package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.*
import org.jetbrains.skia.paragraph.*
import java.io.File
import kotlin.math.*
import kotlin.test.Test

/**
 * Kachche video / photo se tutorial: asli app khud chalti hai (ungli, chamakta ghera, kadam likhe hue) aur mp4 banti hai. Chalao: `bash scripts/tutorial_video.sh`.
 * env: TUTORIAL = option (`guide.json` ki id, comma se kai), TUT_LANG = hi | hl | en, TUT_RAW = tasveeron ka folder (0001.jpg ..), TUT_GUIDE = likhai (id, naam, ek line, kadam.. TAB se), TUT_OUT = folder.
 */
class GuideVideo {
    private val W = 1080; private val H = 1920; private val K = 690f / 390; private val PX = 195f; private val PY = 388f
    private val lang get() = System.getenv("TUT_LANG") ?: "hi"
    private class Item(val id: String, val name: String, val about: String, val steps: List<String>)
    private fun two(hi: String, hl: String, en: String) = when (lang) { "hi" -> hi; "hl" -> hl; else -> en }

    @Test fun make() {
        val ids = System.getenv("TUTORIAL")?.split(',')?.filter { it.isNotBlank() } ?: return
        val raw = File(System.getenv("TUT_RAW")).listFiles { f -> f.extension == "jpg" }!!.sorted(); val out = File(System.getenv("TUT_OUT")).apply { mkdirs() }
        val items = File(System.getenv("TUT_GUIDE")).readLines().map { it.split('\t') }.map { Item(it[0], it[1], it[2], it.drop(3)) }
        for (id in ids) Film(items.first { it.id == id }, raw, File(out, "$id-$lang.mp4")).run()
    }

    private fun font(size: Float, color: Int, bold: Boolean) = TextStyle().setColor(color).setFontSize(size).setFontFamilies(arrayOf("Inter", "Helvetica Neue", "Kohinoor Devanagari")).setFontStyle(if (bold) FontStyle.BOLD else FontStyle.NORMAL)
    private val fonts = FontCollection().setDefaultFontManager(FontMgr.default)
    /** `**mota**` peela. */
    private fun text(t: String, size: Float, width: Float, color: Int = -1, bold: Boolean = false, middle: Boolean = false): Paragraph {
        val b = ParagraphBuilder(ParagraphStyle().apply { if (middle) alignment = Alignment.CENTER }, fonts)
        t.split("**").forEachIndexed { i, p -> b.pushStyle(font(size, if (i % 2 == 1) 0xFFFFD60A.toInt() else color, bold || i % 2 == 1)); b.addText(p); b.popStyle() }
        return b.build().layout(width)
    }

    private inner class Film(val item: Item, raw: List<File>, val out: File) {
        val name = item.name; val steps = item.steps
        val still = raw[raw.size / 2].readBytes(); val moving = raw.map { it }
        val surface = Surface.makeRaster(ImageInfo(W, H, ColorType.BGRA_8888, ColorAlphaType.PREMUL)); val c = surface.canvas; val bytes = Bitmap().apply { allocPixels(ImageInfo(W, H, ColorType.BGRA_8888, ColorAlphaType.PREMUL)) }
        val part = File(out.path + ".part.mp4")
        val ff = ProcessBuilder("ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", "${W}x$H", "-r", "30", "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "21", "-pix_fmt", "yuv420p", "-movflags", "+faststart", part.path).redirectErrorStream(true).redirectOutput(File(out.path + ".log")).start()
        var px = 300f; var py = 760f; var down = false; var ring: Rect? = null; var ringAge = 0; var at = 0; var age = 0; var last: Image? = null

        fun push() { check(surface.readPixels(bytes, 0, 0)); ff.outputStream.write(bytes.readPixels(bytes.imageInfo, W * 4)!!) }
        fun back() { c.clear(0xFF121216.toInt()) }
        fun fit(i: Image, r: org.jetbrains.skia.Rect) { val k = max(r.width / i.width, r.height / i.height); val w = r.width / k; val h = r.height / k; c.drawImageRect(i, org.jetbrains.skia.Rect.makeXYWH((i.width - w) / 2, (i.height - h) / 2, w, h), r, SamplingMode.LINEAR, null, true) }

        /** Ek tasveer: app ki screen, ghera, ungli, aur upar kadam. */
        fun show(screen: Image) {
            last = screen; back(); val box = RRect.makeXYWH(PX, PY, 390 * K, 844 * K, 46f)
            c.drawRRect(RRect.makeXYWH(PX - 10, PY - 10, 390 * K + 20, 844 * K + 20, 54f), Paint().apply { color = 0xFF3A3A46.toInt() })
            c.save(); c.clipRRect(box, true); c.drawImageRect(screen, org.jetbrains.skia.Rect.makeWH(screen.width.toFloat(), screen.height.toFloat()), org.jetbrains.skia.Rect.makeXYWH(PX, PY, 390 * K, 844 * K), SamplingMode.MITCHELL, null, true)
            ring?.let { r -> val e = 1 - (1 - min(1f, ringAge / 14f)).pow(3); val g = 5f + (1 - e) * 60 + 3 * sin(ringAge / 7f); val q = RRect.makeLTRB(PX + r.left * K - g, PY + r.top * K - g, PX + r.right * K + g, PY + r.bottom * K + g, 22f)
                c.drawRRect(q, Paint().apply { mode = PaintMode.STROKE; strokeWidth = 16f; color = Color.withA(0xFFFFD60A.toInt(), (70 * e).toInt()); isAntiAlias = true }); c.drawRRect(q, Paint().apply { mode = PaintMode.STROKE; strokeWidth = 5f; color = Color.withA(0xFFFFD60A.toInt(), (255 * e).toInt()); isAntiAlias = true }); ringAge++ }
            c.restore()
            val fx = PX + px * K; val fy = PY + py * K; val s = if (down) 30f else 38f
            c.drawCircle(fx, fy, s, Paint().apply { color = 0x66FFFFFF; isAntiAlias = true }); c.drawCircle(fx, fy, s, Paint().apply { mode = PaintMode.STROKE; strokeWidth = 4f; color = -1; isAntiAlias = true })
            text(name, 58f, 800f, bold = true).paint(c, 60f, 46f); val tag = "${at + 1} / ${steps.size}"; text(tag, 34f, 200f, 0xFFFFD60A.toInt(), true).paint(c, W - 60f - 34f * .56f * tag.length, 62f)
            val up = (1 - (1 - min(1f, age / 12f)).pow(3)); val say = steps[at]; var size = 42f; var p = text(say, size, 960f); while (p.height > 218 && size > 28) { size -= 2; p = text(say, size, 960f) }
            c.save(); c.translate(0f, (1 - up) * 26); c.saveLayer(null, Paint().apply { alpha = (255 * up).toInt() }); p.paint(c, 60f, 138f); c.restore(); c.restore()
            steps.indices.forEach { i -> c.drawRRect(RRect.makeXYWH(60f + i * (960f + 12) / steps.size, 1898f, (960f + 12) / steps.size - 12, 7f, 4f), Paint().apply { color = if (i <= at) 0xFFFFD60A.toInt() else 0xFF3A3A46.toInt() }) }
            age++; push()
        }
        fun Desk.hold(n: Int) = repeat(n) { show(tick()) }
        fun Desk.go(x: Float, y: Float, n: Int = 16, held: Boolean = false) { val x0 = px; val y0 = py; for (i in 1..n) { val t = i / n.toFloat(); val e = t * t * (3 - 2 * t); px = x0 + (x - x0) * e; py = y0 + (y - y0) * e; finger(PointerEventType.Move, px, py, held); show(tick()) } }
        fun Desk.press() { finger(PointerEventType.Press, px, py); down = true }
        fun Desk.release() { finger(PointerEventType.Release, px, py); down = false }
        fun Desk.tapAt(x: Float, y: Float) { go(x, y); hold(5); press(); hold(3); release(); hold(12) }
        fun Desk.pull(x: Float, y: Float, toX: Float, toY: Float, n: Int = 40) { go(x, y); hold(4); press(); hold(2); go(toX, toY, n, true); hold(4); release(); hold(8) }
        /** Naap-patti: baayin or = zyada. Ek kheench me 28 ank tak. */
        fun Desk.rule(y: Float, v: Int) { var left = v; while (left != 0) { val k = left.coerceIn(-28, 28); pull(195f + k * 3.6f, y, 195f - k * 3.6f - sign(k.toFloat()) * 3f, y, 12 + abs(k)); left -= k } }
        fun step(i: Int, r: Rect?) { at = i; age = 0; ring = r; ringAge = 0 }
        /** Padhne jitna samay. */
        fun Desk.read(from: Int) { val need = (steps[at].length * 1.35f).toInt().coerceIn(66, 190); hold((need - age).coerceAtLeast(10)); check(from == at) }
        fun Desk.pick(label: String): Rect { for (k in 0..14) { val r = place(label) ?: error(label); if (r.center.x in 30f..360f) return r; val seen = GUIDE_VALUES.mapNotNull { (n, _) -> place(n) }.filter { it.center.x in 30f..360f && abs(it.center.y - r.center.y) < 4 }; val far = if (r.center.x > 360) seen.maxBy { it.center.x } else seen.minBy { it.center.x }; tapAt(far.center.x, far.center.y - 24f) }; return place(label)!! }
        fun icon(r: Rect) = Rect(r.center.x - 24f, r.top - 42f, r.center.x + 24f, r.bottom)
        fun around(r: Rect) = Rect(r.left - 12f, r.top - 8f, r.right + 12f, r.bottom + 8f)

        /** Shuru: kachcha video poore parde par, option ka naam. */
        fun intro() = (0 until 60).forEach { i -> back(); fit(Image.makeFromEncoded(moving[i % moving.size].readBytes()), org.jetbrains.skia.Rect.makeWH(W.toFloat(), H.toFloat()))
            for (y in 0 until H step 8) c.drawRect(org.jetbrains.skia.Rect.makeXYWH(0f, y.toFloat(), W.toFloat(), 8f), Paint().apply { color = Color.withA(0xFF000000.toInt(), (30 + 200 * ((y - H * .45f) / (H * .55f)).coerceIn(0f, 1f)).toInt()) })
            val e = 1 - (1 - min(1f, i / 16f)).pow(3); text(name, 110f, 960f, 0xFFFFD60A.toInt(), true).paint(c, 60f, 1420f + (1 - e) * 60); text(item.about, 46f, 940f).paint(c, 60f, 1580f + (1 - e) * 90); push() }
        /** Ant: wahi tasveer pehle | baad, beech ki rekha chalti hui. `a`, `b` = poori screens; preview ka hissa 64..326 x 0..464 dp. */
        fun outro(a: Image, b: Image) = (0 until 105).forEach { i -> back(); val r = org.jetbrains.skia.Rect.makeXYWH(80f, 250f, 920f, 1504f); val src = org.jetbrains.skia.Rect.makeLTRB(66f * 2, 2f, 324f * 2, 422f * 2 + 2)
            val t = (i / 80f).coerceIn(0f, 1f); val cut = r.left + r.width * (1f - .5f * (t * t * (3 - 2 * t)) - .0f); c.save(); c.clipRRect(RRect.makeXYWH(r.left, r.top, r.width, r.height, 40f), true)
            c.drawImageRect(b, src, r, SamplingMode.MITCHELL, null, true); c.save(); c.clipRect(org.jetbrains.skia.Rect.makeLTRB(r.left, r.top, cut, r.bottom)); c.drawImageRect(a, src, r, SamplingMode.MITCHELL, null, true); c.restore()
            c.drawRect(org.jetbrains.skia.Rect.makeXYWH(cut - 3, r.top, 6f, r.height), Paint().apply { color = -1 }); c.restore()
            text(name, 64f, 960f, 0xFFFFD60A.toInt(), true, true).paint(c, 60f, 70f); fun tag(t: String, x: Float, seen: Boolean) { if (!seen) return; val p = text(t, 38f, 400f, bold = true); val w = p.maxIntrinsicWidth; val left = if (x < 0) W + x - w - 48 else x; c.drawRRect(RRect.makeXYWH(left, 1664f, w + 48, 66f, 33f), Paint().apply { color = 0xCC000000.toInt(); isAntiAlias = true }); p.paint(c, left + 24, 1674f) }
            tag(two("पहले", "Pehle", "Before"), 104f, true); tag(two("बाद में", "Baad me", "After"), -104f, i > 34); push() }

        fun run() {
            val t = Timeline(clips = listOf(Clip("a.jpg", duration = 6.0, motion = "none"), Clip("b.jpg", duration = 4.0, motion = "none")))
            try {
                intro()
                desk(t, w = 390, h = 844, big = 2f, photo = still) {
                    val v = GUIDE_VALUES.firstOrNull { it.first == name }?.second
                    step(0, null); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; hold(8); tapAt(300f, mainY); fun adjust(): Rect { for (k in 0..60) { place("Adjust", last = true)?.let { return it }; hold(1) }; save("tutorial-atka"); error("clip chuni nahi gayi") }
                    var tool = adjust(); if (tool.center.x !in 60f..350f) { wheel(200f, tool.center.y, (tool.center.x - 220f) / 10f); tool = adjust() }
                    ring = icon(tool); ringAge = 0; hold(24); tapAt(tool.center.x, tool.center.y - 12f); ring = null; read(0); val before = tick()
                    fun done(i: Int) { val d = place("Done")!!; step(i, Rect(d.left - 30f, d.top - 6f, d.right + 14f, d.bottom + 6f)); hold(20) }
                    fun tab(i: Int, n: String) { val r = place(n)!!; step(i, around(r)); hold(14); tapAt(r.center.x, r.center.y); read(i) }
                    val end: Image
                    if (v != null) {
                        step(1, null); val r = pick(name); ring = icon(r); ringAge = 0; tapAt(r.center.x, r.center.y - 24f); ring = icon(place(name)!!); read(1)
                        val q = place(name)!!; step(2, Rect(30f, q.bottom + 14f, 360f, q.bottom + 64f)); hold(16); rule(q.bottom + 46f, v); read(2); end = tick(); done(3); tapAt(place("Done")!!.center.x, place("Done")!!.center.y); ring = null; read(3)
                    } else when (item.id) {
                        "hsl" -> { tab(1, "HSL"); val top = popupTop()!!; val k = hue(); step(2, Rect(10f, top + 52f, 380f, top + 88f)); hold(12); tapAt(29f + 47.5f * k, top + 70f); read(2); step(3, Rect(10f, top + 96f, 226f, top + 130f)); hold(12); tapAt(102f, top + 113f); read(3)
                            step(4, Rect(30f, top + 138f, 360f, top + 184f)); hold(12); rule(top + 168f, -90); read(4); end = tick() }
                        "graphs" -> { tab(1, "Graphs"); val top = popupTop()!!; step(2, Rect(108f, top + 46f, 282f, top + 86f)); read(2); step(3, Rect(24f, top + 102f, 366f, top + 218f)); hold(12); pull(264f, top + 140f, 264f, top + 126f); pull(126f, top + 180f, 126f, top + 193f); read(3); end = tick()
                            step(4, around(place("↺")!!)); read(4) }
                        "wheels" -> { tab(1, "Wheels"); val sh = place("Shadows")!!; val hi = place("Highlights")!!; step(2, Rect(14f, sh.top - 8f, 376f, sh.bottom + 120f)); read(2); step(3, null); pull(sh.center.x, sh.center.y + 69f, sh.center.x - 26f, sh.center.y + 82f); pull(hi.center.x, hi.center.y + 69f, hi.center.x + 26f, hi.center.y + 56f); read(3); end = tick(); done(4); tapAt(place("Done")!!.center.x, place("Done")!!.center.y); ring = null; read(4) }
                        "smart" -> { tab(1, "Smart"); val r = place("Auto adjust")!!; step(2, Rect(r.center.x - 58f, r.top - 50f, r.center.x + 58f, r.bottom + 20f)); hold(12); tapAt(r.center.x, r.center.y - 20f); hold(20); read(2); end = tick(); done(3); tapAt(place("Done")!!.center.x, place("Done")!!.center.y); ring = null; read(3) }
                        else -> { step(1, null); val q = place("Brightness")!!; rule(q.bottom + 46f, 25); val r = place("Apply to all")!!; ring = Rect(r.left - 10f, r.top - 8f, r.right + 50f, r.bottom + 8f); ringAge = 0; hold(12); tapAt(r.right + 26f, r.center.y); read(1); step(2, ring); read(2); end = tick(); done(3); tapAt(place("Done")!!.center.x, place("Done")!!.center.y); ring = null; read(3) }
                    }
                    outro(before, end)
                }
                ff.outputStream.close(); check(ff.waitFor() == 0) { File(out.path + ".log").readText() }; check(part.renameTo(out.apply { delete() })); File(out.path + ".log").delete(); println("TUTORIAL ${out.name} ${out.length() / 1024} KB")
            } catch (e: Throwable) { ff.destroyForcibly(); part.delete(); throw e }
        }
        /** Tasveer me sabse zyada gaadha rang HSL ke kis gole ka hai (0 laal, 1 narangi, 2 peela, 3 hara, 4 aasmani, 5 neela, 6 baingani, 7 gulabi). */
        fun hue(): Int { val i = Image.makeFromEncoded(still); val b = Bitmap.makeFromImage(i); val sum = DoubleArray(8); for (y in 0 until b.height step 9) for (x in 0 until b.width step 9) { val p = b.getColor(x, y); val hsb = java.awt.Color.RGBtoHSB(p shr 16 and 255, p shr 8 and 255, p and 255, null); if (hsb[2] > .25f && hsb[1] > .5f) { val h = hsb[0] * 360; val at = doubleArrayOf(0.0, 30.0, 55.0, 120.0, 185.0, 225.0, 275.0, 320.0, 360.0); val k = at.indices.minBy { abs(at[it] - h) } % 8; sum[k] += hsb[1].toDouble() * (if (k in listOf(0, 7, 6)) 1.6 else 1.0) } }; return sum.indices.maxBy { sum[it] } }
    }
}
