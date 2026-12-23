package com.jugnuclip.app.ui.state

import androidx.compose.runtime.*
import com.jugnuclip.app.engine.Engine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** makereel ke args: project, aur chuni ho to bahar ki jagah (`EXPORT_PLACE`). */
fun exportArgs(project: String): List<String> {
    val place = FormMemory.map["editor.$EXPORT_PLACE"].orEmpty()
    return listOf(project) + if (place.isEmpty()) emptyList() else listOf("--copy-to", place, "--name", project.substringAfterLast('/'))
}
const val EXPORT_PLACE = "export.place"

/** Ek ke baad ek export: editor khula rehta hai, kaam peechhe chalta hai. App band hone par qataar khatam. */
object ExportQueue {
    class Item(val project: String) {
        val name = project.substringAfterLast('/')
        /** waiting | running | done | failed | stopped */
        var status by mutableStateOf("waiting")
        var runner by mutableStateOf<JobRunner?>(null)
    }

    val items = mutableStateListOf<Item>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var worker: Job? = null
    val busy get() = items.any { it.status == "running" }

    /** Pehle se qataar me ho to dobara nahi. */
    fun add(engine: Engine, project: String): Boolean {
        if (items.any { it.project == project && it.status in setOf("waiting", "running") }) return false
        items += Item(project)
        if (worker?.isActive != true) worker = scope.launch {
            while (true) {
                val next = items.firstOrNull { it.status == "waiting" } ?: break
                val runner = JobRunner(engine, scope)
                next.runner = runner; next.status = "running"
                runner.start("makereel", exportArgs(next.project))?.join()
                next.status = runner.status.takeIf { it != "running" } ?: "failed"
            }
        }
        return true
    }

    fun remove(item: Item) { if (item.status == "running") item.runner?.stop() else items.remove(item) }
}
