package com.jugnuclip.app.cloud.projects

import kotlinx.serialization.json.*
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

class VaultException(val code: String) : Exception(code)

/**
 * "Cloud projects": user ke project aur unki files. `<CLOUD_DATA>/projects/<maalik ka hash>/`:
 *  `<id>.json` = project (reel, kaun si file kin tukdon se), `parts/<sha256>` = 4 MB tak ke tukde.
 * Tukda apne sha256 ke naam se: wahi video do project me ho to ek hi baar rakhi jaati hai, toota upload wahin se aage badhta hai.
 */
class ProjectVault(private val root: File, val quota: Long, private val clock: () -> Long = System::currentTimeMillis) {
    val on get() = quota > 0

    companion object {
        const val PART = 4 * 1024 * 1024
        const val MAX_DOC = 3_000_000
        const val MAX_PROJECTS = 200
        private const val HOUR = 3_600_000L
        private val SHA = Regex("[0-9a-f]{64}")
        private val ID = Regex("[0-9a-f]{12}")
        private fun hash(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
    }

    private val locks = Array(32) { Any() }
    private fun <T> locked(owner: String, body: (File) -> T): T = synchronized(locks[(owner.hashCode() and 0x7fffffff) % locks.size]) { body(File(root, hash(owner.toByteArray()).take(32))) }
    private fun docs(dir: File) = dir.listFiles { f -> f.name.endsWith(".json") && ID.matches(f.name.removeSuffix(".json")) }.orEmpty().toList()
    private fun parts(dir: File) = File(dir, "parts").listFiles().orEmpty().filter { SHA.matches(it.name) }
    private fun read(f: File) = Json.parseToJsonElement(f.readText()).jsonObject
    /** Is project me kaun se tukde: sha -> bytes. */
    private fun used(doc: JsonObject): Map<String, Long> = doc["files"]?.jsonArray.orEmpty().flatMap { it.jsonObject["parts"]!!.jsonArray }.associate { p -> p.jsonObject.let { it["sha"]!!.jsonPrimitive.content to it["size"]!!.jsonPrimitive.long } }
    private fun save(f: File, text: String) { val tmp = File(f.path + ".tmp"); tmp.writeText(text); java.nio.file.Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE) }

    fun list(owner: String): JsonObject = locked(owner) { dir ->
        buildJsonObject {
            put("quota", quota); put("used", parts(dir).sumOf { it.length() })
            put("items", JsonArray(docs(dir).mapNotNull { f -> runCatching {
                val d = read(f)
                buildJsonObject { put("id", f.name.removeSuffix(".json")); put("name", d["name"]!!); put("rev", d["rev"]!!); put("updatedAt", d["updatedAt"]!!); put("size", used(d).values.sum()) }
            }.getOrNull() }.sortedByDescending { it["updatedAt"]!!.jsonPrimitive.long }))
        }
    }

    fun get(owner: String, id: String): String? = if (!ID.matches(id)) null else locked(owner) { dir -> File(dir, "$id.json").takeIf { it.isFile }?.readText() }

    /** In me se kaun se tukde nahi hain; jagah kam ho to pehle hi mana. */
    fun missing(owner: String, want: Map<String, Long>): List<String> = locked(owner) { dir ->
        if (want.any { (sha, size) -> !SHA.matches(sha) || size !in 1..PART }) throw VaultException("bad")
        val have = parts(dir)
        // jo hain unhe naya samjho, taaki upload ke beech safai na le jaye
        val names = have.onEach { if (it.name in want) it.setLastModified(clock()) }.map { it.name }.toSet()
        val need = want.filterKeys { it !in names }
        if (have.sumOf { it.length() } + need.values.sum() > quota) { sweep(dir, HOUR); if (parts(dir).sumOf { it.length() } + need.values.sum() > quota) throw VaultException("cloudFull") }
        need.keys.toList()
    }

    fun putPart(owner: String, sha: String, bytes: ByteArray) {
        if (!SHA.matches(sha) || bytes.isEmpty() || bytes.size > PART || hash(bytes) != sha) throw VaultException("bad")
        locked(owner) { dir ->
            val f = File(dir, "parts/$sha")
            if (f.isFile) return@locked
            if (parts(dir).sumOf { it.length() } + bytes.size > quota) throw VaultException("cloudFull")
            f.parentFile.mkdirs()
            val tmp = File(dir, "parts/$sha.tmp"); tmp.writeBytes(bytes)
            if (!tmp.renameTo(f)) { tmp.delete(); throw VaultException("disk") }
        }
    }

    fun part(owner: String, sha: String): File? = if (!SHA.matches(sha)) null else locked(owner) { dir -> File(dir, "parts/$sha").takeIf { it.isFile } }

    /**
     * Project rakho. `id` null = naya. `base` = app ne aakhri baar kaun sa roop dekha tha; beech me doosre device se badla ho to "changed"
     * (null = phir bhi badal do). Saare tukde pehle se hone chahiye.
     */
    fun put(owner: String, id: String?, doc: JsonObject, base: Long?): JsonObject = locked(owner) { dir ->
        val name = (doc["name"] as? JsonPrimitive)?.contentOrNull?.trim()?.take(60)?.filterNot { it.isISOControl() }.orEmpty().ifEmpty { throw VaultException("bad") }
        if (doc["reel"] !is JsonObject) throw VaultException("bad")
        val used = runCatching { used(doc) }.getOrElse { throw VaultException("bad") }
        if (id == null && docs(dir).size >= MAX_PROJECTS) throw VaultException("cloudFull")
        if (id != null && !ID.matches(id)) throw VaultException("bad")
        val old = id?.let { File(dir, "$it.json") }?.takeIf { it.isFile }?.let(::read) ?: if (id != null) throw VaultException("notFound") else null
        val rev = old?.get("rev")?.jsonPrimitive?.long ?: 0L
        if (old != null && base != null && base != rev) throw VaultException("changed")
        if (used.any { (sha, size) -> !SHA.matches(sha) || File(dir, "parts/$sha").length() != size }) throw VaultException("partsMissing")
        val key = id ?: ByteArray(6).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
        dir.mkdirs()
        save(File(dir, "$key.json"), JsonObject(doc.filterKeys { it in setOf("reel", "files", "docs") } + mapOf("name" to JsonPrimitive(name), "rev" to JsonPrimitive(rev + 1), "updatedAt" to JsonPrimitive(clock()))).toString())
        sweep(dir, HOUR)
        buildJsonObject { put("id", key); put("rev", rev + 1) }
    }

    fun delete(owner: String, id: String): Boolean = if (!ID.matches(id)) false else locked(owner) { dir ->
        val f = File(dir, "$id.json")
        if (!f.isFile) return@locked false
        val gone = runCatching { used(read(f)).keys }.getOrDefault(emptySet())
        f.delete(); sweep(dir, HOUR, gone); true
    }

    fun deleteOwner(owner: String) { locked(owner) { it.deleteRecursively() } }

    /** Jo tukde kisi project me nahi: `gone` wale abhi, baaki `age` se purane (naya upload chal raha ho sakta hai). */
    private fun sweep(dir: File, age: Long, gone: Set<String> = emptySet()) {
        val kept = docs(dir).flatMap { runCatching { used(read(it)).keys }.getOrElse { return } }.toSet()   // koi project na padha ja sake to kuchh mat hatao
        File(dir, "parts").listFiles().orEmpty().filter { it.name !in kept && (it.name in gone || clock() - it.lastModified() > age) }.forEach { it.delete() }
    }
}
