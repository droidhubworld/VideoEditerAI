package com.jugnuclip.app.tools.makereel

import com.jugnuclip.app.storage.ImportFile
import com.jugnuclip.app.storage.ProjectStore
import com.jugnuclip.app.storage.GalleryExporter
import org.droidhubworld.timeline.model.CanvasBack
import org.droidhubworld.timeline.model.textureBytes

import org.droidhubworld.timeline.model.Cutout
import android.media.MediaMetadataRetriever
import org.droidhubworld.timeline.model.Stickers
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.jobs.AndroidTool
import com.jugnuclip.app.jobs.ToolContext
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.storage.AppPaths
import java.io.File

/** Scene me kaunsi file, kahan se, kis speed par (video chhota ho to theek kiya hua). */
data class SceneClip(val file: File, val start: Double, val speed: Double, val isImage: Boolean, val curve: String = "")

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
    /** App ka chhota ffmpeg (MOV, bina aawaz). */
    private val ffmpeg: File? = null,
) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val out0 = args.indexOf("--out").takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
        val given = args.firstOrNull { !it.startsWith("--") && it != out0 }?.let { paths.safe(it) }
        val reelFile = given?.let { if (it.isDirectory) File(it, "reel.json") else it }?.takeIf { it.isFile }
            ?: return fail(ctx, tr("reel.json not found. Run Text to Reel first.", "reel.json नहीं मिली। पहले टेक्स्ट से रील चलाओ।", "reel.json नहीं मिली। पहले Text to Reel चलाओ।"))

        ctx.emit(EngineEvent.Step(1, 3, tr("Checking reel.json and videos", "reel.json और वीडियो जाँच रहा हूँ", "reel.json और video check कर रहा हूँ")))
        val spec = runCatching { ReelSpec.parse(reelFile.readText()) }.getOrNull() ?: return fail(ctx, tr("reel.json could not be read.", "reel.json पढ़ी नहीं जा सकी।", "reel.json पढ़ी नहीं जा सकी।"))
        if (spec.scenes.isEmpty()) return fail(ctx, tr("reel.json has no scenes.", "reel.json में कोई दृश्य नहीं है।", "reel.json में कोई scene नहीं है।"))
        val missing = spec.scenes.indices.filter { spec.scenes[it].video.isBlank() }.map { it + 1 }
        if (missing.isNotEmpty()) return fail(ctx, tr("Scenes $missing have no video. Choose them in the Scene editor.", "दृश्य $missing में वीडियो नहीं है। दृश्य संपादक में चुनो।", "Scene $missing में video नहीं है। Scene editor में select करो।"))
        val proj = reelFile.parentFile!!
        val clips = spec.scenes.mapIndexed { i, s ->
            val f = resolve(s.video, spec.raw, proj) ?: return fail(ctx, tr("Scene ${i + 1}: video not found: ${File(s.video).name}", "दृश्य ${i + 1}: वीडियो नहीं मिला: ${File(s.video).name}", "Scene ${i + 1}: video नहीं मिला: ${File(s.video).name}"))
            fit(ctx, i, s, f) ?: return fail(ctx, tr("Scene ${i + 1}: video could not be read: ${f.name}", "दृश्य ${i + 1}: वीडियो पढ़ा नहीं जा सका: ${f.name}", "Scene ${i + 1}: video read नहीं हो पाया: ${f.name}"))
        }
        val music = spec.music?.let { resolve(it, spec.raw, proj) }
        if (spec.music != null && music == null) ctx.emit(EngineEvent.Log(tr("⚠️ Music file not found, making the video without music.", "⚠️ संगीत फ़ाइल नहीं मिली, बिना संगीत के बना रहा हूँ।", "⚠️ music file नहीं मिली, बिना music के बना रहा हूँ।")))

        // Cut out wale scene / overlay ke mask (jo pehle ban chuke hain wo dobara nahi)
        val cutter = com.jugnuclip.app.cutout.CutoutMaker(paths, com.jugnuclip.app.config.AppConfig.cloudUrl)
        val cuts = spec.scenes.indices.filter { spec.scenes[it].needsMask }.map { Triple(clips[it].file, clips[it].start, spec.scenes[it].duration * clips[it].speed) } +
            spec.overlays.filter { Cutout.base(it.chroma) == Cutout.MODE || org.droidhubworld.timeline.model.Effects.body(it.motion) > 0 && !Cutout.isCustom(it.chroma) }.mapNotNull { o -> resolve(o.image, spec.raw, proj)?.let { Triple(it, o.from, o.duration * o.speed) } }
        for ((n, cut) in cuts.withIndex()) {
            ctx.emit(EngineEvent.Log(tr("Removing background ${n + 1}/${cuts.size}", "background हटा रहा हूँ ${n + 1}/${cuts.size}", "background हटा रहा हूँ ${n + 1}/${cuts.size}")))
            runCatching { cutter.make(cut.first, cut.second, cut.third, ctx.isStopped) {} }.onFailure {
                if (it is java.util.concurrent.CancellationException) throw it
                return fail(ctx, tr("Background could not be removed: ${it.message}", "background हट नहीं पाया: ${it.message}", "background remove नहीं हुआ: ${it.message}"))
            }
        }

        val outDir = (out0?.let { paths.safe(it) } ?: proj).also { it.mkdirs() }
        val total = spec.scenes.sumOf { it.duration }
        ctx.emit(EngineEvent.Step(2, 3, tr("Creating the video (${spec.scenes.size} scenes, ${total.toInt()}s)", "वीडियो बना रहा हूँ (${spec.scenes.size} दृश्य, ${total.toInt()}s)", "video बना रहा हूँ (${spec.scenes.size} scenes, ${total.toInt()}s)")))
        val final = File(outDir, "final.mp4")
        // overlay tasveerein: poora path; na mile to us ke bina banao
        val pictures = spec.overlays.mapNotNull { o ->
            if (Stickers.isSticker(o.image)) o else resolve(o.image, spec.raw, proj)?.let { o.copy(image = it.path) }
                ?: null.also { ctx.emit(EngineEvent.Log(tr("⚠️ Overlay picture not found: ${File(o.image).name}", "⚠️ overlay तस्वीर नहीं मिली: ${File(o.image).name}", "⚠️ overlay picture नहीं मिली: ${File(o.image).name}"))) }
        }
        val voices = spec.voices.mapNotNull { v -> resolve(v.source, spec.raw, proj)?.takeIf(::hasAudio)?.let { v.copy(source = it.path) } }
        // Background ki apni tasveer: poora path (na mile to kaala)
        // gradient / texture / badli hui tasveer pehle ek tasveer banti hai
        val back = CanvasBack.parse(spec.canvas)
        val canvas = when {
            back == null -> spec.canvas
            back.baked -> {
                val picture = back.image?.let { resolve(it, spec.raw, proj)?.readBytes() } ?: back.texture?.let { CanvasBack.textureBytes(it) }
                val wide = spec.format == "16:9"
                BackgroundImage.make(back, picture, if (wide) 1920 else 1080, if (wide) 1080 else 1920, File(outDir, "work/background.png"))?.let { "img:" + it.path } ?: ""
            }
            back.image != null -> resolve(back.image!!, spec.raw, proj)?.let { "img:" + it.path } ?: ""
            else -> spec.canvas
        }
        val cover = spec.cover.takeIf { it.isNotEmpty() }?.let { resolve(it, spec.raw, proj) }
        renderer.render(spec.copy(overlays = pictures, voices = voices, canvas = canvas, cover = cover?.path.orEmpty()), clips, music, final) { f -> ctx.emit(EngineEvent.Progress("render", (f * 100).toInt().coerceIn(0, 100), 100, "", 0)) }
        if (!final.isFile || final.length() == 0L) { ctx.emit(EngineEvent.Error(tr("The video was not created.", "वीडियो नहीं बनी।", "वीडियो बनी नहीं।"))); return 1 }

        // compound clip editor ke andar ki cheez hai: gallery me nahi
        if (org.droidhubworld.timeline.model.Compound.isOne(final.path)) { ctx.emit(EngineEvent.Progress("render", 100, 100, "", 0)); return 0 }
        ctx.emit(EngineEvent.Step(3, 3, tr("Saving to gallery", "गैलरी में रख रहा हूँ", "gallery में save कर रहा हूँ")))
        // gallery me project ke naam se (har project ki "final.mp4" alag dikhe)
        val made = ffmpeg?.let { OtherKind.make(it, final, spec.export, total) { f -> ctx.emit(EngineEvent.Progress("render", (f * 100).toInt().coerceIn(0, 100), 100, "", 0)) } } ?: final
        val title = runCatching { ProjectStore(paths).list().firstOrNull { File(it.path).name == proj.name }?.name }.getOrNull()   // folder ka naam to sirf ek ginti hai
        val named = File(ctx.workDir.apply { mkdirs() }, "${ImportFile.safeName(title?.replace('/', '-') ?: proj.name)}.${made.extension}")
        val saved = runCatching { made.copyTo(named, overwrite = true); exporter(named) }.getOrDefault(false)
        named.delete()
        // cover ki alag photo bhi, usi naam se
        if (cover != null) File(ctx.workDir, "${named.nameWithoutExtension} cover.jpg").let { c -> runCatching { cover.copyTo(c, overwrite = true); exporter(c) }; c.delete() }
        ctx.emit(EngineEvent.Log(if (saved) tr("Done: saved to gallery, ${GalleryExporter.folder(named)}/JugnuClip/${named.name}", "हो गया: गैलरी में ${GalleryExporter.folder(named)}/JugnuClip/${named.name}", "Done: gallery में ${GalleryExporter.folder(named)}/JugnuClip/${named.name}") else tr("Done: final.mp4 (could not save to gallery)", "हो गया: final.mp4 (गैलरी में नहीं रख पाया)", "Done: final.mp4 (gallery में save नहीं हुआ)")))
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
        if (s.start + need <= len) return SceneClip(f, s.start, s.speed, false, s.curve)
        if (need <= len) return SceneClip(f, len - need, s.speed, false, s.curve)
        val speed = (len / s.duration * 1000).toInt() / 1000.0
        ctx.emit(EngineEvent.Log(tr("⚠️ Scene ${i + 1}: video is short (%.1fs), slowing it down to fill.", "⚠️ दृश्य ${i + 1}: वीडियो छोटा है (%.1fs), धीमा चलाकर भर रहा हूँ।", "⚠️ Scene ${i + 1}: video छोटा है (%.1fs), slow चलाकर भर रहा हूँ।").format(len)))
        return SceneClip(f, 0.0, speed.coerceAtLeast(0.1), false)
    }

    private fun hasAudio(f: File) = runCatching {
        MediaMetadataRetriever().run { try { setDataSource(f.path); extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null } finally { release() } }
    }.getOrDefault(false)

    private companion object { val IMAGES = setOf("jpg", "jpeg", "png", "webp", "heic") }
}
