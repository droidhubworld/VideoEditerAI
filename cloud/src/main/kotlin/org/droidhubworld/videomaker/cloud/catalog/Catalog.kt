package org.droidhubworld.videomaker.cloud.catalog

import kotlinx.serialization.json.*
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * App jo download karta hai wo teen jagah se aata hai (sab `<data>/` ke andar):
 *   tools/          sab platforms ke liye ek jaisi files
 *   tools-<arch>/   us chip ke liye compile kiye modules (arm64 ya x86_64); same naam ho to ye jeetta hai
 *   models/         Whisper/CLIP jaise bade model; app me `models/...` ke naam se rakhe jate hain
 * Naya version dena ho to bas files badlo; manifest apne aap naya ban jata hai.
 */
class Catalog(private val dataDir: File, private val upstream: Map<String, String> = emptyMap()) {
    data class Entry(val path: String, val size: Long, val sha256: String, val group: String, val file: File)

    companion object { val ARCHS = setOf("arm64", "x86_64") }

    private val hashes = ConcurrentHashMap<String, Pair<String, String>>() // path -> ("size:mtime", sha)

    fun sha256(f: File): String {
        val key = "${f.length()}:${f.lastModified()}"
        hashes[f.canonicalPath]?.let { if (it.first == key) return it.second }
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins -> val buf = ByteArray(256 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }.also { hashes[f.canonicalPath] = key to it }
    }

    private fun scan(dir: File, prefix: String, group: String, out: MutableMap<String, Entry>) {
        if (!dir.isDirectory) return
        val base = dir.canonicalFile
        base.walkTopDown().filter { it.isFile && it.relativeTo(base).path.split(File.separatorChar).none { p -> p.startsWith(".") } }
            .forEach {
                val rel = prefix + it.relativeTo(base).invariantSeparatorsPath
                out[rel] = Entry(rel, it.length(), sha256(it), group, it)
            }
    }

    private fun layers(arch: String?): Map<String, Entry> {
        val m = linkedMapOf<String, Entry>()
        scan(File(dataDir, "tools"), "", "tools", m)
        if (arch != null && arch in ARCHS) scan(File(dataDir, "tools-$arch"), "", "tools", m)
        scan(File(dataDir, "models"), "models/", "models", m)
        m.replaceAll { k, e -> if (k.startsWith("models/clip/")) e.copy(group = "clip") else if (k.startsWith("models/android/")) e.copy(group = "android") else e }   // android ke models desktop ko nahi jaate
        return m
    }

    fun entries(arch: String?): List<Entry> = layers(arch).values.sortedBy { it.path }

    fun version(e: List<Entry>): String =
        MessageDigest.getInstance("SHA-256").digest(e.joinToString("\n") { "${it.path}:${it.sha256}" }.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(12)

    private val issued = ConcurrentHashMap<String, Pair<String, Long>>() // arch -> (version, issuedAt)

    /** Roll-back roka jaye isliye `issuedAt` badhta hi hai: file badle tabhi naya samay. */
    private fun issuedAt(arch: String?, version: String): Long =
        issued.compute(arch ?: "-") { _, old -> if (old != null && old.first == version) old else version to System.currentTimeMillis() }!!.second

    /** Wahi bytes jin par hastakshar hota hai aur jo ऐप ko jaate hain. */
    fun manifestBody(arch: String?): String = manifest(arch).toString()

    fun manifest(arch: String?): JsonObject {
        val e = entries(arch)
        return buildJsonObject {
            put("version", version(e)); put("arch", arch); put("issuedAt", issuedAt(arch, version(e)))
            put("files", JsonArray(e.map { buildJsonObject { put("path", it.path); put("size", it.size); put("sha256", it.sha256); put("group", it.group); upstream[it.path]?.let { u -> put("upstream", u) } } }))
        }
    }

    /** Request ka path data folder ke bahar na jaye; arch wali file pehle. */
    fun resolve(rel: String, arch: String? = null): File? {
        if (rel.split("/").any { it.isEmpty() || it.startsWith(".") }) return null
        return layers(arch)[rel]?.file
    }
}
