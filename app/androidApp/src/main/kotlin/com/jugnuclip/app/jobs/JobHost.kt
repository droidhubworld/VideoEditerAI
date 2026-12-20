package com.jugnuclip.app.jobs

import com.jugnuclip.app.i18n.tr
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import com.jugnuclip.app.engine.JobInfo
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.mvi.MviStore
import java.io.File
import java.util.concurrent.ConcurrentHashMap

// ---- MVI: Model / Intent / reduce ----
data class JobModel(val info: JobInfo, val events: List<EngineEvent> = emptyList(), val finished: Boolean = false)
data class JobsState(val jobs: Map<String, JobModel> = emptyMap())

sealed interface JobIntent {
    data class Started(val info: JobInfo) : JobIntent
    data class Emitted(val id: String, val event: EngineEvent) : JobIntent
    data class Finished(val id: String, val exit: Int, val status: String) : JobIntent
}

fun reduceJobs(s: JobsState, i: JobIntent): JobsState = when (i) {
    is JobIntent.Started -> s.copy(jobs = s.jobs + (i.info.id to JobModel(i.info)))
    is JobIntent.Emitted -> s.update(i.id) { it.copy(events = it.events + i.event) }
    is JobIntent.Finished -> s.update(i.id) {
        if (it.finished) it else it.copy(info = it.info.copy(status = i.status, exitCode = i.exit), events = it.events + EngineEvent.End, finished = true)
    }
}

private fun JobsState.update(id: String, f: (JobModel) -> JobModel) =
    jobs[id]?.let { copy(jobs = jobs + (id to f(it))) } ?: this

/** Kaam (export aadi) ki ghatnayen; debug build me host inhe editor ke REC log me likhta hai. */
object JobLog {
    @Volatile var sink: (String) -> Unit = {}
}

/** Jobs chalata hai (ek ke baad ek) aur unka state MVI store me rakhta hai; UI `events()` se purani + nayi events dekhta hai. */
class JobHost(private val scope: CoroutineScope, private val registry: ToolRegistry, private val workRoot: File,
              /** Asli nakami (exit 1 ya exception; 2 = user ki galti, roka hua nahi): script, exit, error sandesh, exception. */
              private val onFailure: (String, Int, List<String>, Throwable?) -> Unit = { _, _, _, _ -> }) {
    /** `workBase` diya ho (project ka folder) to kaam ki temp jagah wahin, warna common `workRoot`. */
    private val store = MviStore(JobsState(), ::reduceJobs)
    private val running = ConcurrentHashMap<String, Job>()
    private val stopFlags = ConcurrentHashMap<String, Boolean>()
    private val one = kotlinx.coroutines.sync.Mutex()   // ek samay me ek hi bhaari kaam (4 GB RAM)
    private var seq = 0

    fun start(script: String, args: List<String>, workBase: ((String) -> File)? = null): JobInfo {
        val id = "job-${System.currentTimeMillis()}-${++seq}"
        val info = JobInfo(id, script, "running", null)
        com.jugnuclip.app.usage.UsageTelemetry.recordJob(script)
        store.dispatch(JobIntent.Started(info))
        val began = System.currentTimeMillis()
        JobLog.sink("$script started ($id)")
        running[id] = scope.launch {
            var exit = 1; var status = "failed"; var thrown: Throwable? = null
            try {
                one.withLock {
                    val dir = (workBase?.invoke(id) ?: File(workRoot, id)).apply { mkdirs() }
                    exit = registry.find(script).run(args, ToolContext(dir, {
                        if (it is EngineEvent.Step) JobLog.sink("$script step ${it.step}/${it.of}: ${it.text}")
                        if (it is EngineEvent.Error) JobLog.sink("$script error: ${it.text}")
                        store.dispatch(JobIntent.Emitted(id, it))
                    }, { stopFlags[id] == true }))
                    status = if (stopFlags[id] == true) "stopped" else if (exit == 0) "done" else "failed"
                }
            } catch (e: CancellationException) {
                status = "stopped"; exit = 130
            } catch (e: Throwable) {
                thrown = e
                store.dispatch(JobIntent.Emitted(id, EngineEvent.Error(e.message ?: e.javaClass.simpleName)))
            } finally {
                runCatching { (workBase?.invoke(id) ?: File(workRoot, id)).deleteRecursively() }   // temp hatao; output alag folder me hai
                if (status == "failed" && (exit == 1 || thrown != null)) runCatching {
                    onFailure(script, exit, store.state.value.jobs[id]?.events.orEmpty().filterIsInstance<EngineEvent.Error>().map { it.text }, thrown)
                }
                JobLog.sink("$script $status (exit $exit) after ${(System.currentTimeMillis() - began) / 1000}s" +
                    thrown?.let { " — ${it.javaClass.simpleName}: ${it.message}" }.orEmpty())
                store.dispatch(JobIntent.Finished(id, exit, status)); running.remove(id); stopFlags.remove(id)
            }
        }
        return info
    }

    val busy get() = running.isNotEmpty()

    fun stop(id: String) { stopFlags[id] = true; running[id]?.cancel() }

    fun job(id: String): JobInfo = store.state.value.jobs[id]?.info ?: throw NoSuchElementException(tr("Job not found", "काम नहीं मिला", "Job नहीं मिला"))

    /** Ab tak ki saari events, phir nayi; job khatam (End ke baad) to flow band. */
    fun events(id: String): Flow<EngineEvent> = flow {
        var sent = 0
        emitAll(store.state.transformWhile { s ->
            val m = s.jobs[id] ?: return@transformWhile false
            while (sent < m.events.size) emit(m.events[sent++])
            !(m.finished && sent >= m.events.size)
        })
    }
}

private suspend inline fun <T> kotlinx.coroutines.sync.Mutex.withLock(block: () -> T): T { lock(); try { return block() } finally { unlock() } }
