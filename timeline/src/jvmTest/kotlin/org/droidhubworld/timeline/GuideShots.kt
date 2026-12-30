package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Adjust ka naam aur kitna: asar saaf dikhe. Screens aur tutorial video dono me yahi. */
internal val GUIDE_VALUES = listOf("Brightness" to 35, "Contrast" to 45, "Saturation" to 60, "Brilliance" to 70, "Sharpen" to 90, "Clarity" to 90, "Highlights" to -80, "Shadows" to 80, "Whites" to 50, "Blacks" to -50, "Temp" to 60, "Hue" to 35, "Fade" to 70, "Vibrance" to 90,
            "Tint" to 50, "Skin tone" to 60, "Blue tone" to 70, "Vignette" to 90, "Softness" to 70, "Glow" to 80, "Film grain" to 90, "Retouch" to 80)

/** Tasveer lena, buttons ki jagah likhna: har hisse (Adjust, Layers…) ki class isi se. */
internal abstract class GuideBase {
    protected val dir = File("build/shots/guide").apply { mkdirs() }
    /** User ki tasveer (`scripts/guide_media.sh`, GUIDE_MEDIA = folder); na ho to hamari banayi hui `spare`. */
    protected fun pic(n: String, spare: String = "scene.jpg") = System.getenv("GUIDE_MEDIA")?.let { File(it, n) }?.takeIf { it.isFile }?.readBytes() ?: GuideBase::class.java.getResourceAsStream("/guide/$spare")!!.readBytes()
    protected val photo by lazy { pic("temple.jpg") }
    /** Editor tasveer ko file ke naam se yaad rakhta hai, isliye har scene ka apna naam. */
    protected fun one(scene: String = "temple") = Timeline(clips = listOf(Clip("$scene.jpg", duration = 6.0, motion = "none"), Clip("$scene-2.jpg", duration = 4.0, motion = "none")))
    protected val marks = sortedMapOf<String, Map<String, Rect>>()
    protected fun Desk.shot(name: String, vararg at: Pair<String, Rect?>) {
        File(dir, "$name.png").writeBytes(large().encodeToData(EncodedImageFormat.PNG)!!.bytes)
        marks[name] = at.associate { (k, r) -> k to (r ?: error("$name: $k screen par nahi")) }
    }
    protected fun Desk.word(t: String, last: Boolean = false) = place(t, last)
    protected fun Desk.done() = place("Done")!!.let { Rect(it.left - 30f, it.top - 6f, it.right + 14f, it.bottom + 6f) }
    protected fun Rect.grow(by: Float) = Rect(left - by, top - by, right + by, bottom + by)
    /** Icon apne naam ke theek upar. */
    protected fun Rect.icon() = Rect(center.x - 20f, top - 40f, center.x + 20f, bottom)
    protected fun write(part: String) = File(dir, "marks-$part.json").writeText(marks.entries.joinToString(",\n", "{\n", "\n}\n") { (n, m) -> "\"$n\": {" + m.entries.joinToString(", ") { (k, r) -> "\"$k\": [" + listOf(r.left / 390, r.top / 844, r.width / 390, r.height / 844).joinToString(", ") { "%.4f".format(java.util.Locale.US, it) } + "]" } + "}" })
}

/**
 * App guide (website, sirf maalik) ki asli screens: `build/shots/guide/<naam>.png`, aur har button kahan hai (`marks.json`, 0..1 me).
 * Banana aur website me rakhna: `bash scripts/guide_shots.sh`. Tasveer `resources/guide/scene.jpg` hamari apni banayi hui hai.
 */
internal class GuideShots : GuideBase() {
    /** Kis option par kaun si tasveer (baaki sab `temple`). `scripts/guide_content.py` me bhi yahi. */
    private val SCENES = mapOf("dark" to setOf("Brightness", "Brilliance", "Shadows"), "stones" to setOf("Sharpen", "Clarity", "Film grain"), "trees" to setOf("Contrast", "Blacks", "Whites", "Smart"),
        "portrait" to setOf("Skin tone", "Retouch", "Softness", "Vignette", "Vibrance", "HSL"), "night" to setOf("Glow"))
    private fun sceneOf(name: String) = SCENES.entries.firstOrNull { name in it.value }?.key ?: "temple"
    private fun Desk.start() { click(320f, mainY); wait(300); tool("Adjust"); wait(500) }

    /** Dheema hai (do minute): sirf `GUIDE=1` par, aam jaanch me nahi. */
    @Test fun adjust() {
        if (System.getenv("GUIDE") == null) return
        desk(one(), w = 390, h = 844, big = 2f, photo = photo) {
            shot("base"); click(320f, mainY); wait(400)
            var at = place("Adjust", last = true)!!; repeat(4) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place("Adjust", last = true)!! } }
            shot("clip", "tool" to at.icon())
        }
        for (p in listOf("temple") + SCENES.keys) desk(one(p), w = 390, h = 844, big = 2f, photo = pic("$p.jpg")) { start(); shot(if (p == "temple") "before" else "before-$p") }
        for ((name, v) in GUIDE_VALUES) desk(one(sceneOf(name)), w = 390, h = 844, big = 2f, photo = pic(sceneOf(name) + ".jpg")) {
            start(); runCatching { tap(name) }.getOrElse { error("$name: ${it.message}") }; wait(400); slide(name, v); wait(300); val r = place(name)!!
            shot("a-" + name.lowercase().replace(' ', '-'), "icon" to r.icon(), "ruler" to Rect(60f, r.bottom + 14f, 330f, r.bottom + 62f), "done" to done())
        }
        write("sliders")
    }

    @Test fun panes() {
        if (System.getenv("GUIDE") == null) return
        desk(one("portrait"), w = 390, h = 844, big = 2f, photo = pic("portrait.jpg")) {
            // naam ke aage badlav ka nishaan (·) lag jata hai, isliye jagah popup ke upar se
            start(); val tab = word("HSL")!!.grow(8f); tap("HSL"); wait(500); val top = popupTop()!!; click(29f + 47.5f * 5, top + 70f); wait(200); click(30f, top + 113f); wait(200); repeat(4) { click(195f - 25 * 7f, top + 168f) }; wait(300)
            check("deewar ka rang", now.clips[0].adjust.any { it.key.startsWith("hsl5") && it.value < -.8 }, now.clips[0].adjust)
            shot("hsl", "colour" to Rect(10f, top + 52f, 380f, top + 88f), "kind" to Rect(10f, top + 96f, 226f, top + 130f), "ruler" to Rect(40f, top + 140f, 350f, top + 178f), "tab" to tab)
        }
        desk(one(), w = 390, h = 844, big = 2f, photo = photo) {
            start(); val tab = word("Graphs")!!.grow(8f); tap("Graphs"); wait(500); val top = popupTop()!!
            // halki S: roshni thodi upar, chhaya thodi neeche
            drag(264f, top + 140f, 264f, top + 128f); wait(200); drag(126f, top + 180f, 126f, top + 191f); wait(300)
            shot("graphs", "colour" to Rect(108f, top + 46f, 282f, top + 86f), "line" to Rect(24f, top + 102f, 366f, top + 218f), "tab" to tab, "reset" to word("↺")!!.grow(8f))
        }
        desk(one(), w = 390, h = 844, big = 2f, photo = photo) {
            start(); val tab = word("Wheels")!!.grow(8f); tap("Wheels"); wait(500); val y = near("Midtones"); click(215f, y + 40f); wait(300)
            shot("wheels", "part" to word("Midtones")!!.grow(8f), "tab" to tab, "done" to done())
        }
        desk(one("trees"), w = 390, h = 844, big = 2f, photo = pic("trees.jpg")) {
            start(); val tab = word("Smart")!!.grow(8f); tap("Smart"); wait(500); tap("Auto adjust"); wait(1200); println("SMART " + now.clips[0].adjust); shot("smart", "auto" to word("Auto adjust")!!.let { Rect(it.center.x - 58f, it.top - 50f, it.center.x + 58f, it.bottom + 20f) }, "tab" to tab, "done" to done())
        }
        desk(one(), w = 390, h = 844, big = 2f, photo = photo) {
            start(); slide("Brightness", 25); tap("Apply to all"); wait(300); shot("all", "all" to word("Apply to all")!!.let { Rect(it.left - 10f, it.top - 8f, it.right + 50f, it.bottom + 8f) }, "reset" to word("↺")!!.grow(8f), "done" to done())
        }
        write("panes")
    }
}
