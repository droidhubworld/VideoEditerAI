package org.droidhubworld.videomaker.cloud.config

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission

/**
 * Settings: pehle asli environment variable, na ho to `.env` file.
 * `.env` sirf server shuru hone par (main) padhi jaati hai, tests me kabhi nahi, taaki test galti se asli database ko na chhuen.
 * File dhundhne ka kram: CLOUD_ENV_FILE, ./.env, ./cloud/.env
 * Format: KEY=value  (# se comment, "..." ya '...' me value, aage `export ` chalta hai)
 */
object Env {
    private var fromFile: Map<String, String> = emptyMap()
    var loadedFrom: File? = null; private set

    fun get(name: String): String? = System.getenv(name) ?: fromFile[name]

    /** `CLOUD_ENV` = local (default) ya production: tab `cloud/.env.local` / `cloud/.env.production`. */
    val mode: String get() = System.getenv("CLOUD_ENV")?.trim()?.lowercase()?.takeIf { it in setOf("local", "production") } ?: "local"

    /** Kram: CLOUD_ENV_FILE, mode wali file (`.env.<mode>`, `cloud/.env.<mode>`), phir purani `.env`. */
    fun candidates(base: File = File("."), mode: String = this.mode, explicit: String? = System.getenv("CLOUD_ENV_FILE")) =
        listOfNotNull(explicit?.let(::File), File(base, ".env.$mode"), File(base, "cloud/.env.$mode"), File(base, ".env"), File(base, "cloud/.env"))

    fun load(warn: (String) -> Unit = { System.err.println(it) }, base: File = File(".")) {
        val f = candidates(base).firstOrNull { it.isFile } ?: return
        fromFile = parse(f.readText()); loadedFrom = f
        // Isme password hota hai: group/others ko padhne ka haq nahi hona chahiye
        runCatching {
            val p = Files.getPosixFilePermissions(f.toPath())
            if (p.any { it in setOf(PosixFilePermission.GROUP_READ, PosixFilePermission.OTHERS_READ, PosixFilePermission.GROUP_WRITE, PosixFilePermission.OTHERS_WRITE) })
                warn("CHETAVNI: ${f.path} sabke padhne layak hai. Chalao: chmod 600 ${f.path}")
        }
    }

    fun parse(text: String): Map<String, String> = text.lineSequence().mapNotNull { raw ->
        val line = raw.trim().removePrefix("export ").trim()
        if (line.isEmpty() || line.startsWith("#")) return@mapNotNull null
        val i = line.indexOf('='); if (i <= 0) return@mapNotNull null
        val k = line.substring(0, i).trim()
        if (!Regex("[A-Za-z_][A-Za-z0-9_]*").matches(k)) return@mapNotNull null
        var v = line.substring(i + 1).trim()
        v = if (v.length >= 2 && (v.first() == '"' && v.last() == '"' || v.first() == '\'' && v.last() == '\'')) v.substring(1, v.length - 1)
            else v.substringBefore(" #").trim() // beech me " # tippani" hatao
        k to v
    }.toMap()
}
