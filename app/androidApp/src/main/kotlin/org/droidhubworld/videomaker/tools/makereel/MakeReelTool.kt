package org.droidhubworld.videomaker.tools.makereel

import org.droidhubworld.videomaker.jobs.AndroidTool
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import java.io.File

/** Scene me kaunsi file, kahan se, kis speed par (video chhota ho to theek kiya hua). */
data class SceneClip(val file: File, val start: Double, val speed: Double, val isImage: Boolean)

fun interface ReelRenderer { suspend fun render(spec: ReelSpec, clips: List<SceneClip>, music: File?, out: File, progress: (Float) -> Unit) }

/**
 * makereel.py ka Android roop: `reel.json` -> `final.mp4` (aur gallery). Args desktop jaise: <project ya reel.json> [--out folder].
 * Abhi desktop se kam: awaaz ka -14 LUFS level aur check_sheet.jpg nahi.
 */
class MakeReelTool(
    private val paths: AppPaths,
    private val durationOf: (File) -> Double,
    private val renderer: ReelRenderer,
    private val exporter: (File) -> Boolean = { false },
) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val out0 = args.indexOf("--out").takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
        val given = args.firstOrNull { !it.startsWith("--") && it != out0 }?.let { paths.safe(it) }
        val reelFile = given?.let { if (it.isDirectory) File(it, "reel.json") else it }?.takeIf { it.isFile }
            ?: return fail(ctx, "reel.json नहीं मिली। पहले Text to Reel चलाओ।")

        ctx.emit(EngineEvent.Step(1, 3, "reel.json और वीडियो जाँच रहा हूँ"))
        val spec = runCatching { ReelSpec.parse(reelFile.readText()) }.getOrNull() ?: return fail(ctx, "reel.json पढ़ी नहीं जा सकी।")
        if (spec.scenes.isEmpty()) return fail(ctx, "reel.json में कोई scene नहीं है।")
        val missing = spec.scenes.indices.filter { spec.scenes[it].video.isBlank() }.map { it + 1 }
        if (missing.isNotEmpty()) return fail(ctx, "Scene $missing में वीडियो नहीं है। Scene editor में चुनो।")
        val proj = reelFile.parentFile!!
        val clips = spec.scenes.mapIndexed { i, s ->
            val f = resolve(s.video, spec.raw, proj) ?: return fail(ctx, "Scene ${i + 1}: वीडियो नहीं मिला: ${File(s.video).name}")
            fit(ctx, i, s, f) ?: return fail(ctx, "Scene ${i + 1}: वीडियो पढ़ा नहीं जा सका: ${f.name}")
        }
        val music = spec.music?.let { resolve(it, spec.raw, proj) }
        if (spec.music != null && music == null) ctx.emit(EngineEvent.Log("⚠️ music फ़ाइल नहीं मिली, बिना music के बना रहा हूँ।"))

        val outDir = (out0?.let { paths.safe(it) } ?: proj).also { it.mkdirs() }
        val total = spec.scenes.sumOf { it.duration }
        ctx.emit(EngineEvent.Step(2, 3, "वीडियो बना रहा हूँ (${spec.scenes.size} scenes, ${total.toInt()}s)"))
        val final = File(outDir, "final.mp4")
        renderer.render(spec, clips, music, final) { f -> ctx.emit(EngineEvent.Progress("render", (f * 100).toInt().coerceIn(0, 100), 100, "", 0)) }
        if (!final.isFile || final.length() == 0L) { ctx.emit(EngineEvent.Error("वीडियो बनी नहीं।")); return 1 }

        ctx.emit(EngineEvent.Step(3, 3, "गैलरी में रख रहा हूँ"))
        // gallery me project ke naam se (har project ki "final.mp4" alag dikhe)
        val named = File(ctx.workDir.apply { mkdirs() }, "${proj.name}.mp4")
        val saved = runCatching { final.copyTo(named, overwrite = true); exporter(named) }.getOrDefault(false)
        named.delete()
        ctx.emit(EngineEvent.Log(if (saved) "हो गया: गैलरी में Movies/VideoMaker/${proj.name}.mp4" else "हो गया: final.mp4 (गैलरी में नहीं रख पाया)"))
        return 0
    }

    private fun fail(ctx: ToolContext, text: String): Int { ctx.emit(EngineEvent.Error(text)); return 2 }

    /** reel.json me poora path, ya sirf naam (raw / input/raw me dhundho). Sirf app ke private folder ke andar. */
    private fun resolve(name: String, raw: String, proj: File): File? =
        listOfNotNull(name, raw.takeIf { it.isNotBlank() }?.let { File(it, name).path }, File(proj, "input/raw/$name").path, File(proj, name).path)
            .filter { File(it).isAbsolute }.firstNotNullOfOrNull { paths.safe(it)?.takeIf { f -> f.isFile } }

    /** Video `start` se poore scene ke liye kaafi na ho to start peechhe karo; tab bhi chhota ho to dheema chalao. */
    private fun fit(ctx: ToolContext, i: Int, s: SpecScene, f: File): SceneClip? {
        if (f.extension.lowercase() in IMAGES) return SceneClip(f, 0.0, 1.0, true)
        val len = durationOf(f)
        if (len <= 0.0) return null
        val need = s.duration * s.speed
        if (s.start + need <= len) return SceneClip(f, s.start, s.speed, false)
        if (need <= len) return SceneClip(f, len - need, s.speed, false)
        val speed = (len / s.duration * 1000).toInt() / 1000.0
        ctx.emit(EngineEvent.Log("⚠️ Scene ${i + 1}: वीडियो छोटा है (%.1fs), धीमा चलाकर भर रहा हूँ।".format(len)))
        return SceneClip(f, 0.0, speed.coerceAtLeast(0.1), false)
    }

    private companion object { val IMAGES = setOf("jpg", "jpeg", "png", "webp", "heic") }
}
