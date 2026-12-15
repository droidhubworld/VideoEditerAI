package org.droidhubworld.videomaker

import java.io.File

/** Server settings. Sab kuch environment variable se badal sakte ho. */
object Config {
    val root: File = File(System.getenv("VIDEOMAKER_ROOT") ?: "/Volumes/MyExternalDrive/VideoEditor")
    val tools: File get() = File(root, "Tools")
    val python: File get() = File(tools, "venv/bin/python")
    val port: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080

    /** Agar set hai to har request me `X-Token` header (ya `?token=`) chahiye. Wi-Fi par chalate waqt set karo. */
    val token: String? = System.getenv("VIDEOMAKER_TOKEN")?.takeIf { it.isNotBlank() }

    /** Sirf yehi scripts chalayi ja sakti hain. */
    val scripts = setOf("text2reel", "makereel", "bestclips", "autocut")

    fun pythonCmd(): String = if (python.exists()) python.path else "python3"
}
