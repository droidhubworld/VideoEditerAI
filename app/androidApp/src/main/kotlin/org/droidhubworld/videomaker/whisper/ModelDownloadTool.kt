package org.droidhubworld.videomaker.whisper

import org.droidhubworld.videomaker.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.droidhubworld.videomaker.jobs.AndroidTool
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import java.util.concurrent.CancellationException

/**
 * Setup ka "@download": Whisper model pehle uske asli source (Hugging Face) se, na chale to hamare server se.
 * Adhura rahe to dobara dabane par wahin se aage badhta hai.
 */
class ModelDownloadTool(private val paths: AppPaths, private val spec: ModelSpec, private val cloudBase: String, private val apiKey: () -> String) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        if (WhisperModels.isReady(paths, spec)) { ctx.emit(EngineEvent.Log(tr("The Whisper model is already there.", "Whisper मॉडल पहले से मौजूद है।", "Whisper model पहले से है।"))); return 0 }
        ctx.emit(EngineEvent.Step(1, 1, "Whisper model (${spec.sizeBytes / 1_000_000} MB)"))
        var shown = 0L
        val dl = ModelDownloader { url -> if (cloudBase.isNotBlank() && url.startsWith(cloudBase.trimEnd('/'))) apiKey().ifEmpty { null } else null }
        return try {
            runInterruptible(Dispatchers.IO) {
                dl.download(spec, WhisperModels.file(paths, spec), ctx.isStopped) { done, total ->
                    if (done - shown >= 1_000_000 || done == total) { shown = done; ctx.emit(EngineEvent.Progress("MB", (done / 1_000_000).toInt(), (total / 1_000_000).toInt(), "", 0)) }
                }
            }
            ctx.emit(EngineEvent.Log(tr("The Whisper model is ready.", "Whisper मॉडल तैयार है।", "Whisper model ready है।"))); 0
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { ctx.emit(EngineEvent.Error(e.message ?: tr("download failed", "डाउनलोड नहीं हो पाया", "download नहीं हो पाया"))); 1 }
    }
}

/** Desktop ke "setup_tools" ka Android roop: yahan install karne ko kuch nahi. */
class NoopTool : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int = 0
}
