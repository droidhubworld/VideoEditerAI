package com.jugnuclip.app.timeline

import com.jugnuclip.app.engine.Engine
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline

private fun absolute(path: String) = path.startsWith("/") || path.getOrNull(1) == ':'

private suspend fun exists(engine: Engine, path: String): Boolean {
    val folder = path.substringBeforeLast('/')
    runCatching { engine.allowFolder(folder) } // app ke private folder par mana hota hai, listing phir bhi alag se koshish
    val items = runCatching { engine.listFiles(folder).items }.getOrNull() ?: return false
    return items.any { it.name == path.substringAfterLast('/') }
}

/** Timeline ke wo source (jaise likhe hain) jinki file ab disk par nahi. */
internal suspend fun missingMedia(engine: Engine, host: TimelineHost, t: Timeline): List<String> {
    // app ke apne sound effect private folder me rehte hain: uski listing nahi milti, server unhe list karke wapas bhi bana deta hai
    val own = runCatching { engine.sounds() }.getOrDefault(emptyList()).map { it.path }.toSet()
    return (t.clips.map { it.source } + t.overlays.map { it.source } + t.voices.map { it.source })
        .filter { it.isNotBlank() }.distinct()
        .filter { source -> host.resolve(t, source).let { it != null && it !in own && absolute(it) && !exists(engine, it) } }
}

/** `old` ki jagah `picked`; usi folder me baaki khoyi files mil jayein to wo bhi jud jati hain. Naya timeline aur jo ab bhi nahi mili. */
internal suspend fun relink(engine: Engine, host: TimelineHost, t: Timeline, missing: List<String>, old: String, picked: String): Pair<Timeline, List<String>> {
    val folder = picked.substringBeforeLast('/')
    val found = mutableMapOf(old to picked)
    for (other in missing) if (other != old) {
        val near = folder + "/" + other.substringAfterLast('/')
        if (exists(engine, near)) found[other] = near
    }
    fun now(source: String) = found[source] ?: source
    val next = t.copy(
        clips = t.clips.map { it.copy(source = now(it.source)) },
        overlays = t.overlays.map { it.copy(source = now(it.source)) },
        voices = t.voices.map { it.copy(source = now(it.source)) },
    )
    return next to missing.filter { it !in found }
}
