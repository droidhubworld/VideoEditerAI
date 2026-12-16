package org.droidhubworld.videomaker.jobs

import org.droidhubworld.videomaker.config.*
import org.droidhubworld.videomaker.jobs.*
import org.droidhubworld.videomaker.cloudclient.*
import org.droidhubworld.videomaker.setup.*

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

private const val MAX_EVENTS = 5000

/** Ek chalti hui (ya ho chuki) Python script. `events` me script ki har JSON line judti jaati hai. */
class Job(val id: String, val script: String, val args: List<String>) {
    val events = CopyOnWriteArrayList<String>()
    /** Har nayi event ya status badalne par badhta hai; SSE isi par intezaar karta hai. */
    val version = MutableStateFlow(0L)
    @Volatile var status = "running" // running | done | failed | stopped
    @Volatile var exitCode: Int? = null
    @Volatile var process: Process? = null
    @Volatile var stopRequested = false
    /** Server ke andar ke kaam (process nahi) ka thread: roko to ise jagaya/interrupt kiya jata hai. */
    @Volatile var worker: Thread? = null
    val startedAt = System.currentTimeMillis()

    private var lastProgressAt = 0L
    private var lastProgressLabel = ""

    /**
     * Har line judti hai, par bahut tez progress (ek download me hazaaron) 250ms me ek hi rakhi jaati hai
     * (aakhri `done == total` hamesha rehti hai), aur events 5000 se zyada nahi badhte (end/error hamesha jaate hain).
     */
    fun add(line: String) {
        val isProgress = line.contains("\"type\":\"progress\"") || line.contains("\"type\": \"progress\"")
        if (isProgress) {
            val now = System.currentTimeMillis()
            val label = Regex("\"label\"\\s*:\\s*\"([^\"]*)\"").find(line)?.groupValues?.get(1).orEmpty()
            val finished = Regex("\"done\"\\s*:\\s*(\\d+).*\"total\"\\s*:\\s*(\\d+)").find(line)?.let { it.groupValues[1] == it.groupValues[2] } == true
            if (!finished && label == lastProgressLabel && now - lastProgressAt < 250) return
            lastProgressAt = now; lastProgressLabel = label
        }
        val important = line.contains("\"type\":\"end\"") || line.contains("\"type\":\"error\"") || line.contains("\"type\":\"result\"")
        if (events.size >= MAX_EVENTS && !important) return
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
        // Script fail hui: aakhri 40 lines crash-file me, taaki bug ka kaaran baad me bhi dikhe
        if (status == "failed") org.droidhubworld.videomaker.logging.CrashLog.record("job failed: $script (exit $code)", null, events.takeLast(40).joinToString("\n"))
    }

    val running get() = status == "running"

    fun step(i: Int, n: Int, text: String) = add(buildJsonObject { put("type", "step"); put("step", i); put("of", n); put("text", text) }.toString())
    fun progress(label: String, done: Int, total: Int) =
        add(buildJsonObject { put("type", "progress"); put("label", label); put("done", done); put("total", total); put("note", ""); put("eta", 0) }.toString())
    fun log(text: String) = add(buildJsonObject { put("type", "log"); put("text", text) }.toString())
    fun error(text: String) = add(buildJsonObject { put("type", "error"); put("text", text) }.toString())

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
    init {
        // ऐप band hote hi script, ffmpeg jaise chalte hue child process bhi band (warna anaath process chalte rehte hain)
        Runtime.getRuntime().addShutdownHook(Thread { stopAll() })
    }

    fun stopAll() { all.values.filter { it.running }.forEach { j -> j.process?.let { p -> j.stopRequested = true; p.descendants().forEach { it.destroyForcibly() }; p.destroyForcibly() } } }

    private val all = ConcurrentHashMap<String, Job>()

    fun get(id: String) = all[id]
    fun list() = all.values.sortedByDescending { it.startedAt }

    /** Script ko `--json` ke saath chalata hai; stdout/stderr dono ki lines Job.events me aati hain. */
    /** Server ke andar ka kaam (jaise Tools download) ek Job ki tarah: wahi events, wahi SSE. */
    fun startTask(name: String, block: (Job) -> Unit): Job {
        val job = Job(java.util.UUID.randomUUID().toString().take(8), name, emptyList())
        all[job.id] = job
        job.worker = thread(name = "task-${job.id}", isDaemon = true) {
            var code = 0
            try { block(job) } catch (e: Exception) {
                if (job.stopRequested) { job.log("roka gaya"); code = 1 } else { job.error(e.message ?: e.toString()); code = 1; org.droidhubworld.videomaker.logging.CrashLog.record("task failed: $name", e) } }
            job.add("""{"type":"end"}""")
            job.finish(code)
        }
        return job
    }

    fun start(script: String, args: List<String>): Job {
        require(script in Config.scripts || script in Config.tasks) { "unknown script: $script" }
        if (script == "@download") return Setup.startDownload(withClip = "--clip" in args)
        val file = File(Config.tools, "$script.py")
        require(file.exists()) { "script nahi mili: ${file.path}" }

        Telemetry.recordJob(script)
        val job = Job(java.util.UUID.randomUUID().toString().take(8), script, args)
        val pb = ProcessBuilder(listOf(Config.pythonCmd(), file.path) + args + "--json")
            .directory(Config.tools)
            .redirectErrorStream(true)
            .redirectInput(ProcessBuilder.Redirect.from(File("/dev/null")))
        applyToolsEnv(pb.environment())
        if (script == "setup_tools") applySetupEnv(pb.environment())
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
        if (!job.running) return false
        val p = job.process
        if (p == null) { // andar ka kaam (jaise Tools download): flag + thread ko jagao, download har tukde par flag dekhta hai
            job.stopRequested = true; job.worker?.interrupt(); return true
        }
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

    /**
     * Tools kisi dusri drive (external) par ho to installer ki jagah-jaanch, pip/npm/torch ke cache aur temp file bhi usi drive par jayein:
     * HOME aur TMPDIR Tools ke andar. Purani setup_tools.py `~` ki khaali jagah dekhti hai, isse wo sahi drive dekhti hai.
     */
    private fun applySetupEnv(env: MutableMap<String, String>) {
        val t = Config.tools
        val sameDisk = runCatching { java.nio.file.Files.getFileStore(t.parentFile.toPath()) == java.nio.file.Files.getFileStore(File(System.getProperty("user.home")).toPath()) }.getOrDefault(true)
        if (sameDisk) return
        val h = File(t, "home").also { it.mkdirs() }; val tmp = File(t, "tmp").also { it.mkdirs() }
        env["HOME"] = h.path; env["TMPDIR"] = tmp.path
    }

    /** Tools/env.sh jaisa PATH, taaki ffmpeg, node, Whisper mil jayein. */
    private fun applyToolsEnv(env: MutableMap<String, String>) {
        val t = Config.tools.path
        env["PATH"] = listOf("$t/node/bin", "$t/bin", "$t/venv/bin", env["PATH"] ?: "/usr/bin:/bin").joinToString(":")
        env["XDG_CACHE_HOME"] = "$t/cache"
        env["WHISPER_CACHE"] = "$t/models/whisper"
        // doctor ki "jagah" jaanch ab "Tools kahan lage" wali drive par; output ab har project ke apne folder me jata hai
        env["VIDEOMAKER_WORKSPACE"] = (AppSettings.toolsParent ?: Config.appHome).also { it.mkdirs() }.path
        // Kaam ka folder ya Tools dusri drive par hon to temp file bhi wahin (Mac ki chhoti jagah na bhare; doctor bhi wahi jagah dekhta hai)
        val home = java.nio.file.Files.getFileStore(File(System.getProperty("user.home")).toPath())
        listOf(Config.tools).firstOrNull { d -> runCatching { d.mkdirs(); java.nio.file.Files.getFileStore(d.toPath()) != home }.getOrDefault(false) }
            ?.let { d -> File(d, ".tmp").also { it.mkdirs() }.let { t -> env["TMPDIR"] = t.path } }
        env["PYTHONUNBUFFERED"] = "1"
        env["PYTHONIOENCODING"] = "utf-8"
    }
}
