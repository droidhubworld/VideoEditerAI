package org.droidhubworld.videomaker

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Ek chalti hui (ya ho chuki) Python script. `events` me script ki har JSON line judti jaati hai. */
class Job(val id: String, val script: String, val args: List<String>) {
    val events = CopyOnWriteArrayList<String>()
    /** Har nayi event ya status badalne par badhta hai; SSE isi par intezaar karta hai. */
    val version = MutableStateFlow(0L)
    @Volatile var status = "running" // running | done | failed | stopped
    @Volatile var exitCode: Int? = null
    @Volatile var process: Process? = null
    @Volatile var stopRequested = false
    val startedAt = System.currentTimeMillis()

    fun add(line: String) {
        events.add(line); version.update { it + 1 }
    }

    fun finish(code: Int) {
        exitCode = code
        status = when {
            stopRequested -> "stopped"
            code == 0 -> "done"
            else -> "failed"
        }
        version.update { it + 1 }
    }

    val running get() = status == "running"

    fun toJson(): JsonObject = buildJsonObject {
        put("id", id); put("script", script)
        put("args", JsonArray(args.map { JsonPrimitive(it) }))
        put("status", status)
        put("exitCode", exitCode?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
        put("startedAt", startedAt)
        put("events", events.size)
    }
}

object Jobs {
    private val all = ConcurrentHashMap<String, Job>()

    fun get(id: String) = all[id]
    fun list() = all.values.sortedByDescending { it.startedAt }

    /** Script ko `--json` ke saath chalata hai; stdout/stderr dono ki lines Job.events me aati hain. */
    fun start(script: String, args: List<String>): Job {
        require(script in Config.scripts) { "unknown script: $script" }
        val file = File(Config.tools, "$script.py")
        require(file.exists()) { "script nahi mili: ${file.path}" }

        val job = Job(java.util.UUID.randomUUID().toString().take(8), script, args)
        val pb = ProcessBuilder(listOf(Config.pythonCmd(), file.path) + args + "--json")
            .directory(Config.tools)
            .redirectErrorStream(true)
            .redirectInput(ProcessBuilder.Redirect.from(File("/dev/null")))
        applyToolsEnv(pb.environment())
        val proc = pb.start()
        job.process = proc
        all[job.id] = job

        thread(name = "job-${job.id}", isDaemon = true) {
            try {
                proc.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { line ->
                    if (line.isNotBlank()) job.add(if (line.startsWith("{")) line else logEvent(line))
                }
            } finally {
                job.finish(proc.waitFor())
            }
        }
        return job
    }

    /** Roko: script ke ffmpeg jaise child process bhi band hote hain. */
    fun stop(job: Job): Boolean {
        val p = job.process ?: return false
        if (!job.running) return false
        job.stopRequested = true
        p.descendants().forEach { it.destroy() }
        p.destroy()
        thread(isDaemon = true) {
            if (!p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) {
                p.descendants().forEach { it.destroyForcibly() }
                p.destroyForcibly()
            }
        }
        return true
    }

    /** Chhoti script (doctor) ek baar chala kar poora output lauta do. */
    fun runOnce(script: String, vararg args: String): Pair<Int, String> {
        val pb = ProcessBuilder(listOf(Config.pythonCmd(), File(Config.tools, script).path) + args)
            .directory(Config.tools)
            .redirectErrorStream(false)
            .redirectInput(ProcessBuilder.Redirect.from(File("/dev/null")))
        applyToolsEnv(pb.environment())
        val p = pb.start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText()
        return p.waitFor() to out
    }

    private fun logEvent(text: String) =
        buildJsonObject { put("type", "log"); put("text", text) }.toString()

    /** Tools/env.sh jaisa PATH, taaki ffmpeg, node, Whisper mil jayein. */
    private fun applyToolsEnv(env: MutableMap<String, String>) {
        val t = Config.tools.path
        env["PATH"] = listOf("$t/node/bin", "$t/bin", "$t/venv/bin", env["PATH"] ?: "/usr/bin:/bin").joinToString(":")
        env["XDG_CACHE_HOME"] = "$t/cache"
        env["WHISPER_CACHE"] = "$t/models/whisper"
        env["PYTHONUNBUFFERED"] = "1"
        env["PYTHONIOENCODING"] = "utf-8"
    }
}
