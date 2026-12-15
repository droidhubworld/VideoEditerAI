package org.droidhubworld.videomaker.engine

import kotlinx.coroutines.flow.Flow
import org.droidhubworld.videomaker.model.CheckResult
import org.droidhubworld.videomaker.model.EngineEvent

data class JobInfo(val id: String, val script: String, val status: String, val exitCode: Int?) {
    val running get() = status == "running"
}

data class FileEntry(val name: String, val path: String, val kind: String, val size: Long)
data class FileListing(val path: String, val parent: String?, val items: List<FileEntry>)

/**
 * Screens sirf is interface se baat karti hain. Desktop aur Android dono me Ktor server wala
 * `HttpEngine` chalega (agla step); isliye UI code ek hi rehta hai.
 */
interface Engine {
    suspend fun doctor(): List<CheckResult>
    suspend fun startJob(script: String, args: List<String>): JobInfo
    /** Job ki saari events (purani bhi), job khatam hone par flow band. */
    fun events(jobId: String): Flow<EngineEvent>
    suspend fun stop(jobId: String)
    suspend fun listFiles(path: String? = null): FileListing
    suspend fun readText(path: String): String
    fun fileUrl(path: String): String
}
