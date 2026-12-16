package org.droidhubworld.videomaker.logging

import java.io.File

/**
 * Phone par crash / fail-job ki report: `filesDir/logs/crash-*.log` (sabse nayi [KEEP]). Cloud le le to file hata di jaati hai.
 * Privacy: video / audio / text ke naam, ऐप ke andar ke path, token kabhi nahi; job ka log (bola hua text) report me nahi jata.
 */
class CrashStore(private val home: File, private val info: String) {
    private val dir get() = File(home, "logs")
    private var seq = 0

    /** `kind`: "crash" ya "job". Kabhi khud nahi girta. */
    @Synchronized
    fun record(kind: String, title: String, error: Throwable?, detail: String = "") {
        runCatching {
            dir.mkdirs()
            File(dir, "crash-%013d-%03d-%s.log".format(System.currentTimeMillis(), ++seq % 1000, kind)).writeText(buildString {
                appendLine(redact(title).lineSequence().first().take(200))
                appendLine(info); appendLine()
                if (error != null) append(redact(error.stackTraceToString()))
                if (detail.isNotBlank()) appendLine(redact(detail))
            })
            pending().dropLast(KEEP).forEach { it.delete() }
        }
    }

    /** Purani pehle. */
    fun pending(): List<File> = dir.listFiles { f -> f.name.startsWith("crash-") }?.sortedBy { it.name }.orEmpty()

    fun redact(s: String): String = s
        .replace(home.absolutePath, "<app>").replace(home.canonicalPath, "<app>")
        .replace(Regex("""(?i)[^/\n:"']+\.(mp4|mov|mkv|webm|avi|3gp|m4v|jpg|jpeg|png|heic|mp3|m4a|wav|aac|txt|srt)\b"""), "<file>")
        .replace(Regex("""(content|file)://\S+"""), "<uri>")
        .replace(Regex("""/(storage|sdcard)/\S+"""), "<path>")
        .replace(Regex("""vm_[A-Za-z0-9_-]{16,}"""), "vm_<hidden>")
        .replace(Regex("""(?i)(x-api-key|authorization|password|token)\s*[:=]\s*\S+"""), "$1=<hidden>")

    companion object { const val KEEP = 20 }
}
