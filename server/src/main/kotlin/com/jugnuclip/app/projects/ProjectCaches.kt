package com.jugnuclip.app.projects

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

/**
 * Project hatane par uske liye bani cache hatao: thumbnail (`<appHome>/thumbs`), halki copy (`light`) aur video ke paas bane cut out mask /
 * frames. Ye sab dobara ban sakte hain; user ke video, photo, gaane aur bani hui video kabhi nahi chhoote.
 */
object ProjectCaches {
    private val MEDIA = setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp", "jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")
    private val MADE_FOLDERS = setOf(".cutout8", ".cutout", ".frames")
    private const val DEPTH = 4

    private fun hash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun owner(f: File) = hash(f.canonicalPath).take(16)

    /** Thumbnail ka naam: aage file ki pehchaan, taaki project hatane par mil jaye. */
    fun thumbName(f: File, t: Double, width: Int = 360) = cacheName(f, if (width == 360) "$t" else "$t@$width", "jpg")
    fun cacheName(f: File, what: String, ext: String) = "${owner(f)}-${hash("${f.canonicalPath}|${f.lastModified()}|${f.length()}|$what").take(32)}.$ext"

    /** `gone` suchi se hatne wala hai; `others` bache hue. Project ki json padhni hoti hai, isliye file-safai se pehle bulao. */
    fun forget(appHome: File, gone: AppProject, others: List<AppProject>) {
        val kept = others.flatMap { listOf(it.path, it.raw) }.filter { it.isNotBlank() }.mapNotNull { runCatching { File(it).canonicalPath }.getOrNull() }.toSet()
        val folders = listOf(gone.path, gone.raw).filter { it.isNotBlank() }.map(::File).filter { it.isDirectory }.map { it.canonicalFile }.distinct()
        val inside = folders.flatMap { walk(it) }
        // json me likhi files (folder ke bahar rakhi video bhi)
        val named = inside.filter { it.isFile && it.extension == "json" && it.length() < 5_000_000 }
            .flatMap { f -> PATH.findAll(runCatching { f.readText() }.getOrDefault("")).map { File(it.groupValues[1].replace("\\/", "/")) }.toList() }
        val owners = (inside + named).filter { it.isFile && it.extension.lowercase() in MEDIA }.map(::owner).toSet()
        listOf("thumbs", "light").flatMap { File(appHome, it).listFiles().orEmpty().toList() }.forEach { thumb ->
            // bina pehchaan wale (purane version ke) kisi ke ho sakte hain: cache hai, hata do
            if (others.isEmpty() || '-' !in thumb.name || thumb.name.substringBefore('-') in owners) thumb.delete()
        }
        // jo folder kisi aur project ka bhi hai uske andar kuchh nahi
        folders.filter { it.path !in kept }.forEach { root ->
            walk(root).filter { it.isDirectory && it.name in MADE_FOLDERS }.forEach { it.deleteRecursively() }
        }
    }

    private val PATH = Regex("\"(/[^\"]+)\"")

    private fun walk(root: File) = root.walkTopDown().maxDepth(DEPTH).onEnter { !Files.isSymbolicLink(it.toPath()) }
        .filter { !Files.isSymbolicLink(it.toPath()) }.toList()
}
