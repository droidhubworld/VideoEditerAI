package com.jugnuclip.app.config

import com.jugnuclip.app.config.*
import com.jugnuclip.app.jobs.*
import com.jugnuclip.app.cloudclient.*
import com.jugnuclip.app.setup.*

import java.io.File

/** Server settings. Sab kuch environment variable se badal sakte ho. */
object Config {
    private val home = File(System.getProperty("user.home"))

    /** Pehle wale naam (VideoMaker) ka folder ho to wahi chalta rahe, warna JugnuClip: kisi ka project / model na chhute. */
    private fun dataDir(parent: String, name: String, old: String) = File(home, "$parent$name").let { new ->
        val before = File(home, "$parent$old")
        if (!new.exists() && before.exists()) before else new
    }

    val appHome: File = (LocalEnv.get("VIDEOMAKER_HOME")?.let(::File)
        ?: if (System.getProperty("os.name").lowercase().contains("mac")) dataDir("Library/Application Support/", "JugnuClip", "VideoMaker")
        else dataDir("", ".jugnuclip", ".videomaker"))

    /** Tools (scripts, venv, models). Ye ek private folder hai: ऐप के UI ya API se kabhi dikhta/khulta nahi. */
    val tools: File get() = LocalEnv.get("VIDEOMAKER_TOOLS")?.let(::File) ?: AppSettings.toolsParent?.let { File(it, TOOLS_DIR_NAME) } ?: File(appHome, "Tools")
    const val TOOLS_DIR_NAME = "VideoMaker-Tools"

    /** User ka kaam ka folder: Rew (raw footage), Output, Export. Yahi UI me dikhta hai. */
    val root: File get() = (LocalEnv.get("VIDEOMAKER_ROOT") ?: LocalEnv.get("VIDEOMAKER_WORKSPACE"))?.let(::File)
        ?: AppSettings.workspace ?: dataDir("Movies/", "JugnuClip", "VideoMaker")

    val python: File get() = File(tools, "venv/bin/python")

    fun ensureWorkspace() { listOf("Rew", "Output", "Export").forEach { File(root, it).mkdirs() } }

    /** Kya ye path Tools ya app ke private folder ke andar hai? (aisi koi file UI/API se nahi milni chahiye) */
    fun isPrivate(f: File): Boolean {
        val c = f.canonicalFile.path
        return listOf(tools, appHome).any { p -> p.canonicalFile.path.let { c == it || c.startsWith(it + File.separator) } }
    }

    /** Standalone server sabke liye khula; desktop app apna server sirf 127.0.0.1 par chalata hai. */
    @Volatile var host: String = LocalEnv.get("VIDEOMAKER_HOST") ?: "0.0.0.0"
    val port: Int = LocalEnv.get("PORT")?.toIntOrNull() ?: 8080

    /**
     * Har request me `X-Token` header chahiye (sirf `/file` aur `/thumb` ke GET me `?token=` bhi chalta hai, video preview ke liye).
     * Desktop ऐप har baar naya random token banata hai. Standalone server env VIDEOMAKER_TOKEN se leta hai, na ho to khud banata hai.
     * null sirf tests me: tab koi jaanch nahi.
     */
    @Volatile var token: String? = LocalEnv.get("VIDEOMAKER_TOKEN")?.takeIf { it.isNotBlank() }

    /** Sirf in websites (Origin) ko browser se baat karne dete hain, comma se. Default: koi nahi. */
    val allowedOrigins: Set<String> = LocalEnv.get("VIDEOMAKER_ALLOWED_ORIGINS")?.split(",")?.map { it.trim().trimEnd('/') }?.filter { it.isNotEmpty() }?.toSet().orEmpty()

    fun newToken(): String = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { java.security.SecureRandom().nextBytes(it) })

    /** Sirf yehi scripts chalayi ja sakti hain. */
    val scripts = setOf("text2reel", "makereel", "bestclips", "autocut", "captions", "setup_tools")

    /** Server ke andar chalne wale kaam (script nahi): Tools download, keywords sync. */
    val tasks = setOf("@download")

    fun ffmpegCmd(): String = File(tools, "bin/ffmpeg").let { if (it.exists()) it.path else "ffmpeg" }

    fun pythonCmd(): String = if (python.exists()) python.path else "python3"
}
