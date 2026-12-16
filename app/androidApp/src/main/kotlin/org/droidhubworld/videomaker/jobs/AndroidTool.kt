package org.droidhubworld.videomaker.jobs

import org.droidhubworld.videomaker.i18n.tr
import org.droidhubworld.videomaker.model.EngineEvent

/** Ek tool ko kya milta hai: apni (private) kaam ki jagah, aur events bhejne ka rasta. */
class ToolContext(val workDir: java.io.File, val emit: (EngineEvent) -> Unit, val isStopped: () -> Boolean)

/**
 * Desktop ki ek Python script ka Android (Kotlin) roop. `run` exit code lautata hai (0 = theek).
 * Cancel hone par coroutine hat jaata hai; lambe loop me `ctx.isStopped()` bhi dekho.
 */
interface AndroidTool {
    suspend fun run(args: List<String>, ctx: ToolContext): Int
}

/** Jo tool abhi Android par nahi bana: saaf, dosti wala sandesh. */
class NotYetTool(private val script: String) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        ctx.emit(EngineEvent.Error(tr("\"$script\" is not available on Android yet. Coming soon.", "\"$script\" Android पर अभी जुड़ रहा है। जल्दी आएगा।", "\"$script\" Android पर अभी add हो रहा है। जल्दी आएगा।")))
        return 2
    }
}

/** script ka naam -> tool. Naya tool banane par yahan ek line jodo. */
class ToolRegistry(private val tools: Map<String, AndroidTool> = emptyMap()) {
    fun find(script: String): AndroidTool = tools[script.removeSuffix(".py")] ?: NotYetTool(script)
}
