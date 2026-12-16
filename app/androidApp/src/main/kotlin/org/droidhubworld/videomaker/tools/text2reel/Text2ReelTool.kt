package org.droidhubworld.videomaker.tools.text2reel

import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.jobs.AndroidTool
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import java.io.File

/**
 * text2reel.py ka Android roop: text -> cards -> `reel.json` (+ `plan.txt`). Args desktop jaise:
 * <text file> [--out project] [--format 9:16|16:9] [--raw folder] [--yes].
 * Raw videos se content dekhkar chunna (bestclips / CLIP) Android par abhi nahi: `--raw` ho to videos cards me
 * baari-baari se baant diye jaate hain (ClipSpreader).
 */
class Text2ReelTool(
    private val paths: AppPaths,
    private val baseKeywords: () -> String,
    private val userKeywords: () -> List<Kw> = { emptyList() },
    private val durationOf: (File) -> Double = { 0.0 },
) : AndroidTool {
    private val VIDEOS = setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp", "ts")
    private fun opt(args: List<String>, name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }

    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val out0 = opt(args, "--out"); val raw = opt(args, "--raw"); val fmt = (opt(args, "--format") ?: "9:16").takeIf { it in setOf("9:16", "16:9") } ?: "9:16"
        val flagVals = setOf(out0, raw, opt(args, "--format"))
        val srcArg = args.firstOrNull { !it.startsWith("--") && it !in flagVals }
        val src = srcArg?.let { paths.safe(it) }?.takeIf { it.isFile }
        if (src == null) { ctx.emit(EngineEvent.Error("Text file nahi mili. Pehle text likho ya file chuno.")); return 2 }
        val text = src.readText()
        if (text.isBlank()) { ctx.emit(EngineEvent.Error("Text khaali hai.")); return 2 }
        val outDir = (out0?.let { paths.safe(it) } ?: File(src.parentFile, src.nameWithoutExtension + "_reel")).also { it.mkdirs() }

        ctx.emit(EngineEvent.Step(1, 2, "टेक्स्ट पढ़कर कार्ड बना रहा हूँ"))
        val kw = KeywordSet.parse(baseKeywords(), userKeywords())
        val plan = ReelPlanner.plan(text, kw, fmt)
        if (plan.scenes.isEmpty()) { ctx.emit(EngineEvent.Error("टेक्स्ट से कोई कार्ड नहीं बना।")); return 2 }

        ctx.emit(EngineEvent.Step(2, 2, "reel.json + plan.txt लिख रहा हूँ"))
        val rawDir = raw?.let { paths.safe(it) }?.takeIf { it.isDirectory }
        val videos = rawDir?.walkTopDown()?.filter { it.isFile && it.extension.lowercase() in VIDEOS }?.sortedBy { it.name }?.toList().orEmpty()
        val picks = ClipSpreader.spread(plan.scenes.map { it.duration * it.speed }, videos.map { it.path to durationOf(it) })
        File(outDir, "reel.json").writeText(ReelWriter.reelJson(plan, fmt, rawDir?.path.orEmpty(), picks))
        File(outDir, "plan.txt").writeText(ReelWriter.planText(src.nameWithoutExtension, plan, fmt, raw != null))

        val total = plan.total
        ctx.emit(EngineEvent.Log("${plan.scenes.size} कार्ड, ~%.0f सेकंड ($fmt)".format(total)))
        ctx.emit(EngineEvent.Log(when {
            total <= 60 -> "✅ Reel / Short में फिट (60s से कम)"
            total <= 90 -> "⚠️ 60-90s: Instagram Reel चलेगा, YouTube Short के लिए थोड़ा लंबा"
            else -> "❌ ${total.toInt()}s बहुत लंबा: ${-(-total.toInt() / 55)} Reels में तोड़ो"
        }))
        ctx.emit(EngineEvent.Log(when {
            picks.any { it != null } -> "ℹ️ ${videos.size} वीडियो कार्डों में क्रम से बाँटे (फ़ोन पर अभी content देखकर नहीं चुनता); Scene editor में बदल सकते हो।"
            raw != null -> "⚠️ चुने folder में कोई वीडियो नहीं मिला; हर कार्ड का वीडियो खाली है।"
            else -> "ℹ️ हर कार्ड का वीडियो खाली है; background सुझाव reel.json में हैं।"
        }))
        return 0
    }
}

/**
 * Abhi content dekhkar chunna (bestclips / CLIP) Android par nahi: videos ko cards me baari-baari se baanto,
 * aur ek hi video dobara aaye to uske agle hisse se. `need` = har scene ko source ke kitne second chahiye.
 */
object ClipSpreader {
    fun spread(need: List<Double>, videos: List<Pair<String, Double>>): List<Pair<String, Double>?> {
        val usable = videos.filter { it.second > 0.0 }
        if (usable.isEmpty()) return need.map { null }
        val at = DoubleArray(usable.size)
        return need.mapIndexed { i, n ->
            val v = i % usable.size; val (path, len) = usable[v]
            if (at[v] + n > len) at[v] = 0.0
            val start = at[v]; at[v] += n
            path to Math.round(start * 100) / 100.0
        }
    }
}

/** reel.json aur plan.txt ka roop (desktop jaisa). */
object ReelWriter {
    private fun scene(s: PlanScene, pick: Pair<String, Double>?) = buildJsonObject {
        put("video", pick?.first.orEmpty()); put("start", pick?.second ?: 0.0); put("speed", s.speed); put("motion", s.motion); put("duration", s.duration)
        put("search", s.search); put("hinted", s.hinted); put("bg_hint", s.bg); put("bg_en", s.en)
        put("lines", JsonArray(s.lines.map { l -> buildJsonObject { put("text", l.text); put("color", l.color); put("anim", l.anim); put("size", l.size) } }))
    }

    fun reelJson(plan: Plan, fmt: String, raw: String, picks: List<Pair<String, Double>?> = emptyList()): String {
        val o = buildJsonObject {
            put("topic", plan.topic.orEmpty()); put("format", fmt); put("raw", raw); put("music", JsonNull)
            put("scenes", JsonArray(plan.scenes.mapIndexed { i, s -> scene(s, picks.getOrNull(i)) }))
        }
        return Json { prettyPrint = true; prettyPrintIndent = " " }.encodeToString(JsonObject.serializer(), o)
    }

    fun planText(name: String, plan: Plan, fmt: String, hasRaw: Boolean): String = buildString {
        appendLine("$name: ${plan.scenes.size} cards = ${plan.scenes.size} scenes, ~%.0f s ($fmt)".format(plan.total)); appendLine()
        plan.scenes.forEachIndexed { i, s ->
            appendLine("%2d. [%gs, %d shabd] %s".format(i + 1, s.duration, s.words, s.card))
            appendLine("     BG: ${s.bg}  | speed ${s.speed}x, ${s.motion}  (${s.why})")
        }
        if (!hasRaw) appendLine("\nHar scene ka 'video' khaali hai - bg_hint dekhkar bharo.")
    }
}
