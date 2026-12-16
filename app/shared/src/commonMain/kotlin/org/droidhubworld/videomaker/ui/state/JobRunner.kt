package org.droidhubworld.videomaker.ui.state

import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.*
import org.droidhubworld.videomaker.ui.screens.*

import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.model.EngineEvent

/** Ek script ka chalna: events sunkar UI ke liye state banata hai. */
class JobRunner(private val engine: Engine, private val scope: CoroutineScope) {
    var status by mutableStateOf("idle") // idle | running | done | failed | stopped
        private set
    var jobId by mutableStateOf<String?>(null)
        private set
    var step by mutableStateOf<EngineEvent.Step?>(null)
        private set
    var progress by mutableStateOf<EngineEvent.Progress?>(null)
        private set
    var spinning by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val log = mutableStateListOf<String>()

    /** Kaam kab shuru hua ("beeta samay" ke liye; panel dobara khulne par bhi sahi). */
    var startedAt = kotlin.time.TimeSource.Monotonic.markNow()
        private set
    val running get() = status == "running"

    private var stopRequested = false
    private var last: Pair<String, List<String>>? = null

    /** Roka hua kaam dobara (wahi script aur args). Tool apna pehle ka bana hua (jaise transcript) dobara istemal karta hai. */
    fun resume() { last?.let { start(it.first, it.second) } }

    fun start(script: String, args: List<String>): kotlinx.coroutines.Job? {
        if (running) return null
        jobId = null; stopRequested = false; last = script to args
        RunGuard.current = this
        step = null; progress = null; spinning = null; error = null; log.clear()
        status = "running"
        startedAt = kotlin.time.TimeSource.Monotonic.markNow()
        return scope.launch {
            try {
                // id milne se pehle roka gaya ho (screen chhod di) tab bhi kaam ruke
                val info = withContext(NonCancellable) {
                    engine.startJob(script, args).also { jobId = it.id; if (stopRequested) engine.stop(it.id) }
                }
                engine.events(info.id).collect(::handle)
                status = engine.job(info.id).status
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = "failed"; error = e.message ?: e.toString()
            }
        }
    }

    fun stop() {
        stopRequested = true
        val id = jobId ?: return
        // screen ke scope se nahi: screen band hote hi wo cancel ho jata hai
        CoroutineScope(Dispatchers.Default).launch { runCatching { engine.stop(id) } }
    }

    private fun handle(e: EngineEvent) {
        when (e) {
            is EngineEvent.Step -> { step = e; progress = null }
            is EngineEvent.Progress -> progress = e
            is EngineEvent.Spin -> spinning = if (e.state == "start") e.text else null
            is EngineEvent.Log -> addLog(e.text)
            is EngineEvent.Error -> { addLog(e.text); error = e.text }
            is EngineEvent.Input -> {}
            EngineEvent.End -> {}
        }
    }

    private fun addLog(t: String) {
        log.add(t); if (log.size > 300) log.removeAt(0)
    }
}

/**
 * Technical sandesh (jaise class ka lamba naam, ya connection error) ko user ke samajhne layak banao.
 * Asli sandesh nahi khota: logs/crash-file me pura rehta hai; yahan sirf dikhane ke liye badalta hai.
 */
fun friendlyError(raw: String, s: org.droidhubworld.videomaker.i18n.Strings): String {
    val t = raw.trim()
    val looksLikeClass = Regex("^[A-Za-z0-9_$./]+$").matches(t) && (t.contains("/") || t.contains("$") || t.contains(".")) && !t.contains(" ")
    return when {
        looksLikeClass || t.contains("NoClassDefFound") || t.contains("ClassNotFound") -> s.errRestart
        t.contains("Connection refused", true) || t.contains("Failed to connect", true) || t.contains("connect timed out", true) -> s.errConnect
        t.isBlank() -> s.errGeneric
        else -> t
    }
}

fun fmtEta(sec: Int) = "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
