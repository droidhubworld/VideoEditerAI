package com.jugnuclip.app.projects

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** Safai ka hisaab: kitni cheezein, kitna size, aur kaun si final files rahengi. */
data class CleanupPlan(val items: List<File>, val bytes: Long, val keeps: List<String>)

/**
 * Project hatate waqt faltu (beech ki) files hatana, final output chhodkar.
 * Bahut sambhal kar: sirf PEHLE SE PATA wale naam hatte hain (jo hamari scripts banati hain), aur sirf project folder
 * (aur uske `bestclips`/`autocut` ke andar). User ki apni files, kachche videos (raw) aur koi bhi anjaani file kabhi nahi chhui jati.
 */
object ProjectCleanup {
    private val SCOPES = listOf("", "bestclips", "autocut")
    /** Beech ki cheezein (script ke naam): inhe hatayenge. */
    private val TEMP_NAMES = setOf("work", "clips", "plan.html", "plan.txt", "reel.json", "check_sheet.jpg", "contact_sheet.jpg",
        "list.txt", "report.txt", "cuts.txt", "transcript.json", ".blank.jpg", "compound")
    /** Final output: inhe nahi hatayenge. */
    private fun isFinal(n: String) = n == "final.mp4" || n == "highlight.mp4" || n.endsWith("_cut.mp4")

    fun plan(project: File, raw: File?): CleanupPlan {
        val root = runCatching { project.canonicalFile }.getOrNull()?.takeIf { it.isDirectory } ?: return CleanupPlan(emptyList(), 0, emptyList())
        val rawC = raw?.let { runCatching { it.canonicalFile }.getOrNull() }
        val items = mutableListOf<File>(); val keeps = mutableListOf<String>()
        for (sc in SCOPES) {
            val dir = if (sc.isEmpty()) root else File(root, sc)
            if (!dir.isDirectory || Files.isSymbolicLink(dir.toPath())) continue
            for (f in dir.listFiles().orEmpty()) {
                val c = runCatching { f.canonicalFile }.getOrNull() ?: continue
                if (Files.isSymbolicLink(f.toPath())) continue                              // symlink nahi chhoona
                if (!c.path.startsWith(root.path + File.separator)) continue                // project ke bahar nahi
                if (rawC != null && (c == rawC || c.path.startsWith(rawC.path + File.separator) || rawC.path.startsWith(c.path + File.separator))) continue // raw kabhi nahi
                when {
                    isFinal(f.name) && f.isFile -> keeps += root.toPath().relativize(c.toPath()).toString()
                    f.name in TEMP_NAMES || (f.name.startsWith(".t") && f.name.endsWith(".jpg")) || (f.name.startsWith(".k") && f.name.endsWith(".jpg")) -> items += f
                }
            }
        }
        return CleanupPlan(items, items.sumOf { sizeOf(it) }, keeps)
    }

    /** Plan ke hisaab se hatao. Kitni cheezein hati, wo lautata hai. */
    fun run(project: File, raw: File?): Int {
        var n = 0
        for (f in plan(project, raw).items) {
            if (Files.isSymbolicLink(f.toPath())) continue
            if (runCatching { if (f.isDirectory) f.deleteRecursively() else f.delete() }.getOrDefault(false)) n++
        }
        return n
    }

    private fun sizeOf(f: File): Long =
        if (f.isFile) f.length() else f.walkTopDown().onEnter { !Files.isSymbolicLink(it.toPath()) }.filter { it.isFile && !Files.isSymbolicLink(it.toPath()) }.sumOf { it.length() }
}
