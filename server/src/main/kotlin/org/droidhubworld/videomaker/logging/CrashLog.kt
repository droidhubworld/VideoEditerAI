package org.droidhubworld.videomaker.logging

import org.droidhubworld.videomaker.config.Config
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Crash aur galtiyon ka log, sirf is computer par (kahin bheja nahi jata): `<ऐप folder>/logs/`.
 *  - crash-<tareekh-samay>.log : ऐप ya server ka uncaught crash (stack trace + system ki jaankari)
 *  - app.log                   : normal log (INFO+), badhne par apne aap ghoomta hai (5 MB x 3)
 * Token, password ya API chaabi kabhi nahi likhi jaati. Bug dhundhne ke liye yahi folder dekho.
 */
object CrashLog {
    /** Sirf tests ke liye: asli folder ki jagah koi aur. */
    @Volatile var dirOverride: File? = null
    val dir: File get() = dirOverride ?: File(Config.appHome, "logs")
    private const val KEEP = 20
    @Volatile private var installed = false

    /** Sabse pehle (logback shuru hone se pehle) bulao: log folder tay karta hai aur crash pakadne wala laga deta hai. */
    fun install() {
        if (installed) return
        installed = true
        runCatching { dir.mkdirs() }
        System.setProperty("VM_LOG_DIR", dir.absolutePath) // logback.xml isi ko padhta hai
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            record("uncaught crash (thread: ${t.name})", e)
            previous?.uncaughtException(t, e)
        }
    }

    /** Ek galti ko crash-file me likho; file ka path lautata hai (likh na paye to null). Kabhi khud nahi girta. */
    fun record(what: String, e: Throwable?, detail: String? = null): File? = runCatching {
        dir.mkdirs()
        val stamp = ZonedDateTime.now(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
        val f = File(dir, "crash-$stamp.log")
        f.writeText(buildString {
            appendLine("VideoMaker crash report"); appendLine("time    : $stamp"); appendLine("what    : $what")
            appendLine("os      : ${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})")
            appendLine("java    : ${System.getProperty("java.version")} (${System.getProperty("java.vendor")})")
            val rt = Runtime.getRuntime()
            appendLine("memory  : used ${(rt.totalMemory() - rt.freeMemory()) / 1_000_000} MB of max ${rt.maxMemory() / 1_000_000} MB")
            appendLine("disk    : ${Config.appHome.usableSpace / 1_000_000_000} GB free")
            appendLine(); if (e != null) append(redact(stack(e)))
            if (detail != null) { appendLine(); appendLine("--- last lines ---"); append(redact(detail)) }
            if (e == null && detail == null) appendLine("(no details)")
        })
        prune(); f
    }.getOrNull()

    private fun stack(e: Throwable) = StringWriter().also { e.printStackTrace(PrintWriter(it)) }.toString()

    /** Ghar ka folder-naam (user ka naam) stack me aaye to chhupa do, aur token/key jaisi lambi cheezein bhi. */
    internal fun redact(s: String): String {
        var out = s.replace(System.getProperty("user.home") ?: "~", "~")
        out = out.replace(Regex("vm_[A-Za-z0-9_-]{20,}"), "vm_<hidden>")
        out = out.replace(Regex("(?i)(x-token|authorization|x-api-key|password|token)\\s*[:=]\\s*\\S+"), "$1=<hidden>")
        return out
    }

    /** Sirf sabse naye KEEP crash-files rakho. */
    private fun prune() {
        dir.listFiles { f -> f.name.startsWith("crash-") && f.name.endsWith(".log") }?.sortedByDescending { it.name }?.drop(KEEP)?.forEach { it.delete() }
    }

    fun list(): List<File> = dir.listFiles { f -> f.name.startsWith("crash-") }?.sortedByDescending { it.name }.orEmpty()
}
