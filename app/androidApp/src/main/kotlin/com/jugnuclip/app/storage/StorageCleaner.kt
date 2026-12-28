package com.jugnuclip.app.storage

import java.io.File

/**
 * Jagah saaf karna. Sirf wahi hatta hai jo app ne khud banaya aur jo dobara ban sakta hai ya kahin istemal nahi:
 * asthayi files, aur bani hui files (reverse, saaf aawaz, gif → video, cut out mask) jinka naam kisi project ki
 * json me nahi. User ki chuni hui files kabhi nahi.
 */
internal class StorageCleaner(private val home: File, private val cache: File, private val now: Long = System.currentTimeMillis()) {
    private val media get() = listOf("projects", "inputs").map { File(home, it) }
    private fun files() = media.asSequence().flatMap { it.walkTopDown() }.filter { it.isFile }

    fun temp(): List<File> = CACHE.flatMap { File(cache, it).walkTopDown().filter { f -> f.isFile }.toList() } +
        files().filter { it.name.endsWith(".part") || it.parentFile?.name == ".frames" || it.parentFile?.parentFile?.name == ".frames" }.toList()

    fun unused(): List<File> {
        // har project / form ki json: jis naam ka zikr hai wo istemal me hai
        val used = home.walkTopDown().onEnter { it.name != "models" }.filter { it.isFile && it.extension == "json" }
            .joinToString("\n") { runCatching { it.readText() }.getOrDefault("") }
        return files().filter { f ->
            val folder = f.parentFile ?: return@filter false
            // brush se bane mask dobara apne aap nahi bante: undo ke liye ek din ruko
            val brush = folder.name.substringAfterLast('@', "")
            if (folder.parentFile?.name == ".cutout8") (if (brush.length == 9 && brush[0] == 'c') "cut:$brush" !in used && now - f.lastModified() > DAY else folder.name !in used)
            // undo se wapas aa sakta hai: ek din baad
            else if (folder.parentFile?.name == "compound") folder.name !in used && now - f.lastModified() > DAY
            else now - f.lastModified() > DAY && made(f) && f.name !in used
        }.toList()
    }

    /** Kya ye file app ne kisi doosri file se banayi thi (aur wo asli file paas hi hai)? */
    private fun made(f: File): Boolean {
        val beside = f.parentFile?.listFiles().orEmpty().filter { it != f && it.isFile }
        REVERSED.matchEntire(f.name)?.let { m -> return beside.any { it.nameWithoutExtension == m.groupValues[1] } }
        GIF.matchEntire(f.name)?.let { m -> return beside.any { it.name.equals(m.groupValues[1] + ".gif", true) } }
        // aawaz badli hui file (`AudioCleaner.target`): <asli naam>_<effects>_<asli size>
        return f.extension in setOf("m4a", "mp4") && beside.any { f.nameWithoutExtension.startsWith(it.nameWithoutExtension + "_") && f.nameWithoutExtension.endsWith("_${it.length()}") }
    }

    fun clean(): Long {
        var freed = 0L
        (temp() + unused()).distinct().forEach { val size = it.length(); if (it.delete()) freed += size }
        media.forEach { root -> root.walkBottomUp().filter { it.isDirectory && (it.name == ".frames" || it.parentFile?.name == ".cutout8") }.forEach { it.delete() } }
        return freed
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        val CACHE = listOf("timeline-preview", "share", "gif", "reverse")
        val REVERSED = Regex("(.+)_rev_\\d{10,}\\.mp4")
        val GIF = Regex("(.+)_gif\\.mp4")
    }
}
