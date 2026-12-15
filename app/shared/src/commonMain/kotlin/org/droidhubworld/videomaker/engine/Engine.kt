package org.droidhubworld.videomaker.engine

import kotlinx.coroutines.flow.Flow
import org.droidhubworld.videomaker.model.CheckResult
import org.droidhubworld.videomaker.model.CloudSettings
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.model.KeywordRule
import org.droidhubworld.videomaker.model.SetupStatus

data class JobInfo(val id: String, val script: String, val status: String, val exitCode: Int?) {
    val running get() = status == "running"
}

data class FileEntry(val name: String, val path: String, val kind: String, val size: Long)
data class Project(val name: String, val path: String, val hasFinal: Boolean, val modified: Long)
/** User ka banaya project (naam + tareekh), local suchi me. */
data class AppProject(val id: String, val name: String, val createdAt: Long, val updatedAt: Long)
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
    suspend fun job(jobId: String): JobInfo
    suspend fun stop(jobId: String)
    suspend fun saveText(content: String): String
    suspend fun openFolder(path: String)
    /** User ke chune folder ko ऐप ke padhne/likhne ki ijazat (workspace ke bahar ho to). */
    suspend fun allowFolder(path: String)
    suspend fun projects(): List<Project>
    /** User ke apne projects (local suchi). Naya pehle. */
    suspend fun myProjects(): List<AppProject>
    /** Naya project. Galti par EngineException: message = server ka text, `code` ke liye EngineException.code. */
    suspend fun createProject(name: String): AppProject
    suspend fun deleteProject(id: String)
    suspend fun listFiles(path: String? = null): FileListing
    suspend fun readText(path: String): String
    /** Sirf reel.json save hoti hai. */
    suspend fun writeText(path: String, content: String)
    /** Video/photo ke ek frame ki JPEG bytes. */
    suspend fun thumbnail(path: String, seconds: Double = 0.0): ByteArray
    fun fileUrl(path: String): String

    // --- setup, settings, keywords ---
    suspend fun setupStatus(): SetupStatus
    suspend fun settings(): CloudSettings
    /** Sirf diye hue fields badalte hain. `shareKeywords`: true/false = faisla; clearShare = dobara "poocha nahi" par le jao. */
    suspend fun saveSettings(cloudUrl: String? = null, apiKey: String? = null, shareKeywords: Boolean? = null, shareUsage: Boolean? = null, toolsParent: String? = null, workspace: String? = null)
    /** Nayi notifications (har ek sirf ek baar aati hai). */
    /** Login se chaabi lao. Lautata: null = ho gaya; "badLogin", "keyRevoked", "tooMany" ya error ka text. */
    suspend fun loginForKey(email: String, password: String): String?
    suspend fun notices(): List<org.droidhubworld.videomaker.model.Notice>
    suspend fun keywords(): List<KeywordRule>
    /** Wapas: true = server ko bhi bheja gaya (user ki ijazat se). */
    suspend fun addKeyword(rule: KeywordRule): Boolean
    suspend fun removeKeyword(index: Int)
    /** Wapas: true = server se naya bg_keywords.json aaya. */
    suspend fun syncKeywords(): Boolean
}
