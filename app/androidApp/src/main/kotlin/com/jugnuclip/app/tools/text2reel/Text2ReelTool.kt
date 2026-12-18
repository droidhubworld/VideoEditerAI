package com.jugnuclip.app.tools.text2reel

import com.jugnuclip.app.i18n.tr
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.*
import com.jugnuclip.app.tools.bestclips.ClipScorer
import com.jugnuclip.app.tools.bestclips.VideoStats
import com.jugnuclip.app.jobs.AndroidTool
import com.jugnuclip.app.jobs.ToolContext
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.storage.AppPaths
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
    /** Video ko dekhkar ank (Best Clips wala). null = nahi ho sakta: tab videos bas baari-baari se baante jaate hain. */
    private val analyse: suspend (File) -> VideoStats? = { null },
    /** Smart clip-matching (model utra ho to): card ke text se milta pal. null / taiyar nahi = pehle jaisa tarika. */
    private val clip: com.jugnuclip.app.tools.clip.ClipSearch? = null,
) : AndroidTool {
    private val VIDEOS = setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp", "ts")
    private fun opt(args: List<String>, name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }

    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val out0 = opt(args, "--out"); val raw = opt(args, "--raw"); val fmt = (opt(args, "--format") ?: "9:16").takeIf { it in setOf("9:16", "16:9") } ?: "9:16"
        val flagVals = setOf(out0, raw, opt(args, "--format"))
        val srcArg = args.firstOrNull { !it.startsWith("--") && it !in flagVals }
        val src = srcArg?.let { paths.safe(it) }?.takeIf { it.isFile }
        if (src == null) { ctx.emit(EngineEvent.Error(tr("No text file found. Write some text or choose a file first.", "टेक्स्ट फ़ाइल नहीं मिली। पहले टेक्स्ट लिखो या फ़ाइल चुनो।", "Text file नहीं मिली। पहले text लिखो या file select करो।"))); return 2 }
        val text = src.readText()
        if (text.isBlank()) { ctx.emit(EngineEvent.Error(tr("The text is empty.", "टेक्स्ट खाली है।", "Text खाली है।"))); return 2 }
        val outDir = (out0?.let { paths.safe(it) } ?: File(src.parentFile, src.nameWithoutExtension + "_reel")).also { it.mkdirs() }

        ctx.emit(EngineEvent.Step(1, 2, tr("Reading the text and making cards", "टेक्स्ट पढ़कर कार्ड बना रहा हूँ", "text पढ़कर cards बना रहा हूँ")))
        val kw = KeywordSet.parse(baseKeywords(), userKeywords())
        val plan = ReelPlanner.plan(text, kw, fmt)
        if (plan.scenes.isEmpty()) { ctx.emit(EngineEvent.Error(tr("No cards could be made from the text.", "टेक्स्ट से कोई कार्ड नहीं बना।", "text से कोई card नहीं बना।"))); return 2 }

        ctx.emit(EngineEvent.Step(2, 2, tr("Putting the reel together", "reel जोड़ी जा रही है", "reel जोड़ी जा रही है")))
        val rawDir = raw?.let { paths.safe(it) }?.takeIf { it.isDirectory }
        val videos = rawDir?.walkTopDown()?.filter { it.isFile && it.extension.lowercase() in VIDEOS }?.sortedBy { it.name }?.toList().orEmpty()
        // Har video ko dekho, achhe pal chuno (text2reel.py jaisa: 3s ke, har video se pehle ek); bache cards baari-baari se
        val stats = videos.mapIndexed { i, v ->
            currentCoroutineContext().ensureActive()
            val st = analyse(v)
            ctx.emit(EngineEvent.Progress("videos", i + 1, videos.size, v.name, 0))
            v.path to st
        }
        // Model taiyar ho to har card ke text se milta pal (tasveer dekhkar); warna achhe pal (best)
        val clipChoices = if (clip != null && clip.ready() && videos.isNotEmpty() && stats.any { it.second != null }) {
            ctx.emit(EngineEvent.Log(tr("Matching each card to what the videos show…", "हर कार्ड को वीडियो में दिखती चीज़ से मिला रहा हूँ…", "हर card को video में दिखती चीज़ से मिला रहा हूँ…")))
            try {
                clip.match(plan.scenes.map { it.search }, plan.topic, ClipScorer.best(stats, 3.0, plan.scenes.size * 3).first, 3.0) { d, t -> ctx.emit(EngineEvent.Progress("frames", d, t, "", 0)) }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Throwable) { null }
        } else null
        val best = if (stats.any { it.second != null }) ClipScorer.forCards(ClipScorer.best(stats, 3.0, plan.scenes.size).first) else emptyList()
        val spread = ClipSpreader.spread(plan.scenes.map { it.duration * it.speed }, videos.map { it.path to durationOf(it) })
        val picks = plan.scenes.indices.map { i -> clipChoices?.getOrNull(i)?.let { it.video to Math.round(it.start * 100) / 100.0 } ?: best.getOrNull(i)?.let { it.video to it.start } ?: spread[i] }
        File(outDir, "reel.json").writeText(ReelWriter.reelJson(plan, fmt, rawDir?.path.orEmpty(), picks))
        File(outDir, "plan.txt").writeText(ReelWriter.planText(src.nameWithoutExtension, plan, fmt, raw != null))

        val total = plan.total
        ctx.emit(EngineEvent.Log(tr("${plan.scenes.size} cards, ~%.0f seconds ($fmt)", "${plan.scenes.size} कार्ड, ~%.0f सेकंड ($fmt)", "${plan.scenes.size} cards, ~%.0f seconds ($fmt)").format(total)))
        ctx.emit(EngineEvent.Log(when {
            total <= 60 -> tr("✅ Fits a Reel / Short (under 60s)", "✅ रील / शॉर्ट में फिट (60s से कम)", "✅ Reel / Short में fit (60s से कम)")
            total <= 90 -> tr("⚠️ 60-90s: fine for an Instagram Reel, a bit long for a YouTube Short", "⚠️ 60-90s: इंस्टाग्राम रील चलेगा, यूट्यूब शॉर्ट के लिए थोड़ा लंबा", "⚠️ 60-90s: Instagram Reel चलेगा, YouTube Short के लिए थोड़ा लंबा")
            else -> tr("❌ ${total.toInt()}s is too long: split into ${-(-total.toInt() / 55)} Reels", "❌ ${total.toInt()}s बहुत लंबा: ${-(-total.toInt() / 55)} रीलों में तोड़ो", "❌ ${total.toInt()}s बहुत लंबा: ${-(-total.toInt() / 55)} Reels में तोड़ो")
        }))
        ctx.emit(EngineEvent.Log(when {
            clipChoices != null -> tr("ℹ️ Matched the cards to what is shown in ${videos.size} videos (smart clip matching); change them in the Scene editor.", "ℹ️ कार्डों को ${videos.size} वीडियो में दिखती चीज़ों से मिलाया (स्मार्ट क्लिप-मिलान); सीन एडिटर में बदल सकते हैं।", "ℹ️ cards को ${videos.size} videos में दिखती चीज़ों से match किया (smart clip-matching); Scene editor में बदल सकते हैं।")
            best.isNotEmpty() -> tr("ℹ️ Picked clear, good moments from ${videos.size} videos (it does not yet know what is in them); change them in the Scene editor.", "ℹ️ ${videos.size} वीडियो देखकर साफ़ और अच्छे पल चुने (वीडियो में क्या है, यह अभी नहीं पहचानता); दृश्य संपादक में बदल सकते हो।", "ℹ️ ${videos.size} video देखकर clear और अच्छे पल select किए (video में क्या है, यह अभी नहीं पहचानता); Scene editor में change कर सकते हो।")
            picks.any { it != null } -> tr("ℹ️ Shared ${videos.size} videos across the cards in order; change them in the Scene editor.", "ℹ️ ${videos.size} वीडियो कार्डों में क्रम से बाँटे; दृश्य संपादक में बदल सकते हो।", "ℹ️ ${videos.size} video cards में order से बाँटे; Scene editor में change कर सकते हो।")
            raw != null -> tr("⚠️ No video found in the chosen folder; every card's video is empty.", "⚠️ चुने फ़ोल्डर में कोई वीडियो नहीं मिला; हर कार्ड का वीडियो खाली है।", "⚠️ selected folder में कोई video नहीं मिला; हर card का video खाली है।")
            else -> tr("ℹ️ Every card's video is empty; background suggestions are in reel.json.", "ℹ️ हर कार्ड का वीडियो खाली है; पृष्ठभूमि के सुझाव reel.json में हैं।", "ℹ️ हर कार्ड का वीडियो खाली है; background सुझाव reel.json में हैं।")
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
