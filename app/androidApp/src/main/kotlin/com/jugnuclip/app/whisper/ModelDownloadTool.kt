package com.jugnuclip.app.whisper

import com.jugnuclip.app.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import com.jugnuclip.app.jobs.AndroidTool
import com.jugnuclip.app.jobs.ToolContext
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.storage.AppPaths
import java.util.concurrent.CancellationException

/**
 * Setup ka "@download": Whisper model pehle uske asli source (Hugging Face) se, na chale to hamare server se.
 * Adhura rahe to dobara dabane par wahin se aage badhta hai.
 */
class ModelDownloadTool(private val paths: AppPaths, private val spec: ModelSpec, private val cloudBase: String, private val apiKey: () -> String) : AndroidTool {
    /** `--clip-only`: sirf smart clip-matching (3 file, ~380 MB); `--clip`: voice tools ke saath wo bhi. */
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val clipOnly = "--clip-only" in args
        val jobs = buildList {
            if (!clipOnly && !WhisperModels.isReady(paths, spec)) add(Triple(spec, WhisperModels.file(paths, spec), tr("voice tools", "आवाज़ वाले औज़ार", "voice tools")))
            if (clipOnly || "--clip" in args) for (c in com.jugnuclip.app.tools.clip.ClipModels.specs(cloudBase)) {
                val f = com.jugnuclip.app.tools.clip.ClipModels.file(paths, c)
                if (!(f.isFile && f.length() == c.sizeBytes && java.io.File(f.path + ".ok").isFile)) add(Triple(c, f, tr("smart clip matching", "स्मार्ट क्लिप-मिलान", "smart clip-matching")))
            }
        }
        if (jobs.isEmpty()) { ctx.emit(EngineEvent.Log(if (clipOnly) tr("Smart clip matching is already there.", "स्मार्ट क्लिप-मिलान पहले से मौजूद है।", "smart clip-matching पहले से मौजूद है।") else tr("The voice tools are already there.", "आवाज़ वाले औज़ार पहले से मौजूद हैं।", "voice tools पहले से मौजूद हैं।"))); return 0 }
        val all = jobs.sumOf { it.first.sizeBytes }
        ctx.emit(EngineEvent.Step(1, 1, tr("Downloading ${jobs.joinToString(" + ") { it.third }} (${all / 1_000_000} MB)", "${jobs.joinToString(" + ") { it.third }} उतर रहे हैं (${all / 1_000_000} MB)", "${jobs.joinToString(" + ") { it.third }} उतर रहे हैं (${all / 1_000_000} MB)")))
        var shown = 0L; var before = 0L
        val dl = ModelDownloader { url -> if (cloudBase.isNotBlank() && url.startsWith(cloudBase.trimEnd('/'))) apiKey().ifEmpty { null } else null }
        return try {
            for ((sp, file, _) in jobs) {
                runInterruptible(Dispatchers.IO) {
                    dl.download(sp, file, ctx.isStopped) { done, _ ->
                        val total = before + done
                        if (total - shown >= 1_000_000 || total == all) { shown = total; ctx.emit(EngineEvent.Progress("MB", (total / 1_000_000).toInt(), (all / 1_000_000).toInt(), "", 0)) }
                    }
                }
                before += sp.sizeBytes
            }
            ctx.emit(EngineEvent.Log(if (clipOnly) tr("Smart clip matching is ready.", "स्मार्ट क्लिप-मिलान तैयार है।", "smart clip-matching ready है।") else tr("The voice tools are ready.", "आवाज़ वाले औज़ार तैयार हैं।", "voice tools ready हैं।"))); 0
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { ctx.emit(EngineEvent.Error(e.message ?: tr("download failed", "डाउनलोड नहीं हो पाया", "download नहीं हो पाया"))); 1 }
    }
}

/** Desktop ke "setup_tools" ka Android roop: yahan install karne ko kuch nahi. */
class NoopTool : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int = 0
}
