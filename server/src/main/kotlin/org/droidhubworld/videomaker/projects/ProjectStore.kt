package org.droidhubworld.videomaker.projects

import kotlinx.serialization.json.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom

/** Ek project: user ne jo naam diya. `folder` is project ka apna folder hai (baad ke kaam ki files yahin jayengi). */
/** `path` = is project ka folder (user ne project banate waqt chuna; Text2Reel ka output, Editor/MakeReel yahin). `raw` = kachche videos ka folder. */
data class AppProject(val id: String, val name: String, val path: String, val raw: String, val createdAt: Long, val updatedAt: Long)

class ProjectException(val code: String, message: String) : Exception(message)

/**
 * Local projects ki suchi, user ke apne computer par (`projects.json`, ऐप ke private folder me). Koi nayi library nahi chahiye:
 * likhna atomic hai (pehle temp file, phir badal do), isliye beech me band hone par bhi suchi kharab nahi hoti.
 * Interface ek jagah band rakha hai, taaki baad me SQLite lagana ho to sirf yahi file badle.
 */
class ProjectStore(private val dir: File, private val legacyBase: File? = null, private val clock: () -> Long = System::currentTimeMillis) {
    private val file = File(dir, "projects.json")
    private val lock = Any()

    /** Naya se purana. */
    fun list(): List<AppProject> = synchronized(lock) { read().sortedByDescending { it.updatedAt } }

    /** `path` pehle se jaancha hua, asli folder hona chahiye (routes jaanchte hain). Ek folder ek hi project ka. */
    fun create(rawName: String, path: String, raw: String = ""): AppProject = synchronized(lock) {
        val name = clean(rawName)
        if (path.isBlank()) throw ProjectException("pathEmpty", "project ka folder (path) chuno")
        val all = read()
        if (all.any { it.name.equals(name, ignoreCase = true) }) throw ProjectException("nameTaken", "is naam ka project pehle se hai")
        if (all.any { sameFile(it.path, path) }) throw ProjectException("pathTaken", "is folder me pehle se ek project hai")
        val now = clock()
        val p = AppProject(newId(all), name, path, raw, now, now)
        write(all + p); p
    }

    /** Kachche videos ka folder yaad rakho ("" = hatao). */
    fun setRaw(id: String, raw: String): AppProject = synchronized(lock) {
        val all = read(); val cur = all.firstOrNull { it.id == id } ?: throw ProjectException("notFound", "project nahi mila")
        val p = cur.copy(raw = raw, updatedAt = clock()); write(all.map { if (it.id == id) p else it }); p
    }

    private fun sameFile(a: String, b: String) = runCatching { File(a).canonicalPath == File(b).canonicalPath }.getOrDefault(a == b)

    fun rename(id: String, rawName: String): AppProject = synchronized(lock) {
        val name = clean(rawName)
        val all = read(); val cur = all.firstOrNull { it.id == id } ?: throw ProjectException("notFound", "project nahi mila")
        if (all.any { it.id != id && it.name.equals(name, ignoreCase = true) }) throw ProjectException("nameTaken", "is naam ka project pehle se hai")
        val p = cur.copy(name = name, updatedAt = clock()); write(all.map { if (it.id == id) p else it }); p
    }

    /** Sirf suchi se hatata hai. User ka folder aur uske andar ki files kabhi nahi mitti. true = tha. */
    fun delete(id: String): Boolean = synchronized(lock) {
        val all = read(); if (all.none { it.id == id }) return false
        write(all.filter { it.id != id })
        // Purane version ka apna andar ka khali folder (agar tha) saaf: sirf ऐप ke private projects/<id> ke andar
        File(dir, "projects/$id").takeIf { it.isDirectory && it.canonicalFile.parentFile == File(dir, "projects").canonicalFile }?.deleteRecursively()
        true
    }

    private fun clean(raw: String): String {
        val n = raw.trim().replace(Regex("\\s+"), " ")
        if (n.isEmpty()) throw ProjectException("nameEmpty", "project ka naam likho")
        if (n.length > MAX_NAME) throw ProjectException("nameLong", "naam $MAX_NAME akshar se chhota rakho")
        if (n.any { it.isISOControl() }) throw ProjectException("nameBad", "naam me ajeeb akshar hain")
        return n
    }

    private fun newId(existing: List<AppProject>): String {
        val r = SecureRandom(); val ids = existing.map { it.id }.toSet()
        while (true) { val id = ByteArray(5).also(r::nextBytes).joinToString("") { "%02x".format(it) }; if (id !in ids) return id }
    }

    private fun read(): List<AppProject> {
        if (!file.isFile) return emptyList()
        // Kharab file par ऐप band nahi hona chahiye: khali suchi, aur kharab file side me rakh lo
        return runCatching {
            Json.parseToJsonElement(file.readText()).jsonArray.map {
                val o = it.jsonObject
                val nm = o["name"]!!.jsonPrimitive.content
                // Purane projects (jinme path nahi tha) ko ek default folder de do
                val pth = o["path"]?.jsonPrimitive?.contentOrNull ?: legacyBase?.let { File(it, nm).path }.orEmpty()
                AppProject(o["id"]!!.jsonPrimitive.content, nm, pth, o["raw"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["createdAt"]!!.jsonPrimitive.long, o["updatedAt"]!!.jsonPrimitive.long)
            }
        }.getOrElse { runCatching { file.copyTo(File(dir, "projects.json.broken"), overwrite = true) }; emptyList() }
    }

    private fun write(all: List<AppProject>) {
        dir.mkdirs()
        val json = JsonArray(all.map { buildJsonObject { put("id", it.id); put("name", it.name); put("path", it.path); put("raw", it.raw); put("createdAt", it.createdAt); put("updatedAt", it.updatedAt) } })
        val tmp = File(dir, "projects.json.tmp"); tmp.writeText(json.toString())
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    companion object { const val MAX_NAME = 60 }
}
