package org.droidhubworld.videomaker.config

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission

/**
 * Local server ki settings: pehle asli environment variable, na ho to `.env` file.
 * `.env` sirf standalone server (main) me `load()` se padhi jaati hai; desktop ऐप aur tests me kabhi nahi.
 * File: VIDEOMAKER_ENV_FILE, ./.env, ./server/.env (jo pehle mile). Format: KEY=value, # comment, "..." me value.
 */
object LocalEnv {
    @Volatile private var fromFile: Map<String, String> = emptyMap()
    @Volatile var loadedFrom: File? = null; private set

    fun get(name: String): String? = System.getenv(name) ?: fromFile[name]

    /** `VIDEOMAKER_ENV` = local (default) ya production: tab `.env.local` / `.env.production` padhi jaati hai. */
    val mode: String get() = System.getenv("VIDEOMAKER_ENV")?.trim()?.lowercase()?.takeIf { it in setOf("local", "production") } ?: "local"

    /** Kaun si file: VIDEOMAKER_ENV_FILE, phir mode wali (`.env.<mode>`, `server/.env.<mode>`), phir purani `.env`. */
    fun candidates(base: File = File("."), mode: String = this.mode, explicit: String? = System.getenv("VIDEOMAKER_ENV_FILE")) =
        listOfNotNull(explicit?.let(::File), File(base, ".env.$mode"), File(base, "server/.env.$mode"), File(base, ".env"), File(base, "server/.env"))

    fun load(warn: (String) -> Unit = { System.err.println(it) }, base: File = File(".")) {
        val f = candidates(base).firstOrNull { it.isFile } ?: return
        fromFile = parse(f.readText()); loadedFrom = f
        warn("Settings padhi (${mode}): ${f.path}")
        runCatching {
            val p = Files.getPosixFilePermissions(f.toPath())
            if (p.any { it in setOf(PosixFilePermission.GROUP_READ, PosixFilePermission.OTHERS_READ) })
                warn("CHETAVNI: ${f.path} sabke padhne layak hai (isme token hai). Chalao: chmod 600 ${f.path}")
        }
    }

    fun parse(text: String): Map<String, String> = text.lineSequence().mapNotNull { raw ->
        val line = raw.trim().removePrefix("export ").trim()
        if (line.isEmpty() || line.startsWith("#")) return@mapNotNull null
        val i = line.indexOf('='); if (i <= 0) return@mapNotNull null
        val k = line.substring(0, i).trim()
        if (!Regex("[A-Za-z_][A-Za-z0-9_]*").matches(k)) return@mapNotNull null
        var v = line.substring(i + 1).trim()
        v = if (v.length >= 2 && (v.first() == '"' && v.last() == '"' || v.first() == '\'' && v.last() == '\'')) v.substring(1, v.length - 1) else v.substringBefore(" #").trim()
        k to v
    }.toMap()
}
