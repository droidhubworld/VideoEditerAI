package org.droidhubworld.videomaker.storage

import java.io.File

/**
 * Saara data ऐप ke private `filesDir` me (dusre ऐप / gallery / file manager yahan nahi pahunch sakte).
 * Gallery (Movies) me sirf final video jaati hai (GalleryExporter se).
 */
class AppPaths(val home: File) {
    val config get() = File(home, "config").apply { mkdirs() }
    val projects get() = File(home, "projects").apply { mkdirs() }
    val models get() = File(home, "models").apply { mkdirs() }
    val work get() = File(home, "work").apply { mkdirs() }
    val inputs get() = File(home, "inputs").apply { mkdirs() }

    /** `p` home ke andar hi hai? (../ ya symlink se bahar nikalna nahi chalega.) Nahi to null. */
    fun safe(p: String): File? {
        val f = runCatching { File(p).canonicalFile }.getOrNull() ?: return null
        val root = home.canonicalFile
        if (f != root && !f.path.startsWith(root.path + File.separator)) return null
        // private (config, models) folder kabhi nahi
        val priv = listOf(config, models, work).map { it.canonicalFile }
        return if (priv.any { f == it || f.path.startsWith(it.path + File.separator) }) null else f
    }
}
