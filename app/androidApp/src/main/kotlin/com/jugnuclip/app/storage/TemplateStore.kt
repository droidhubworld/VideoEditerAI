package com.jugnuclip.app.storage

import com.jugnuclip.app.engine.SavedTemplate
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.Molds
import java.io.File

/**
 * User ke template: `templates/<id>/` me `template.json`, badalne wali cheezon ki chhoti tasveerein (`slot-0.jpg`..) aur `files/` me wo files jo wahi rehti hain,
 * project wali jagah ke saath. Reel me project ke folder ki jagah `ROOT` likha hota hai, isliye asli project hat jaye to bhi template chalta hai.
 */
class TemplateStore(private val paths: AppPaths, private val now: () -> Long = System::currentTimeMillis) {
    private val home get() = File(paths.home, "templates")
    private fun folder(id: String) = File(home, id).takeIf { ID.matches(id) }

    fun list(): List<SavedTemplate> = home.listFiles { f -> File(f, FILE).isFile }.orEmpty().mapNotNull { runCatching { read(it) }.getOrNull() }.sortedByDescending { it.createdAt }

    private fun read(dir: File): SavedTemplate {
        val o = Json.parseToJsonElement(File(dir, FILE).readText()).jsonObject; fun JsonObject.num(k: String) = this[k]!!.jsonPrimitive.double
        val slots = o["slots"]!!.jsonArray.mapIndexed { i, e -> e.jsonObject.let { s -> val video = s["video"]!!.jsonPrimitive.boolean; Molds.Slot(Molds.name(i, video), s.num("seconds"), s.num("shape"), video) } }
        return SavedTemplate(dir.name, o["name"]!!.jsonPrimitive.content, o.num("seconds"), slots, slots.indices.map { File(dir, "slot-$it.jpg").path }, o["createdAt"]!!.jsonPrimitive.long)
    }

    /** `picture(slot)` = us cheez ki chhoti JPEG. Beech me ruke to adhoora folder hata dete hain. */
    suspend fun save(project: File, name: String, reel: String, seconds: Double, slots: List<Molds.Slot>, picture: suspend (Molds.Slot) -> ByteArray): Boolean {
        val dir = File(home, java.util.UUID.randomUUID().toString().take(8)); val root = project.path.trimEnd('/')
        try {
            dir.mkdirs(); slots.forEachIndexed { i, s -> File(dir, "slot-$i.jpg").writeBytes(picture(s)) }
            val used = File(project, "input").walkTopDown().onEnter { !it.name.startsWith(".") }.filter { it.isFile && it.path in reel }.toList() + File(project, "inputs").listFiles().orEmpty().filter { it.isFile && it.path in reel }
            used.flatMap(::together).distinct().forEach { it.copyTo(File(dir, "files/" + it.relativeTo(project).path), overwrite = true) }
            val taken = list().map { it.name.lowercase() }; val plain = name.trim().ifEmpty { "Template" }
            File(dir, FILE).writeText(buildJsonObject {
                put("name", (sequenceOf(plain) + generateSequence(2) { it + 1 }.map { "$plain ($it)" }).first { it.lowercase() !in taken }); put("seconds", seconds); put("createdAt", now())
                put("slots", JsonArray(slots.map { s -> buildJsonObject { put("seconds", s.seconds); put("shape", s.shape); put("video", s.video) } })); put("reel", reel.replace("$root/", ROOT))
            }.toString())
            return true
        } catch (e: Exception) { dir.deleteRecursively(); if (e is kotlinx.coroutines.CancellationException) throw e; return false }
    }

    /** File ke saath rehne wali: drawing ka kram aur nishaan, haath se / apne aap bane mask. */
    private fun together(f: File): List<File> = listOf(f) + (if (f.name.startsWith("draw-")) f.parentFile.listFiles { x -> x.isFile && x.name.startsWith(f.nameWithoutExtension) }.orEmpty().toList() else emptyList()) +
        File(f.parentFile, ".cutout8").listFiles { d -> d.name == f.name || d.name.startsWith(f.name + "@") }.orEmpty().flatMap { d -> d.walkTopDown().filter { it.isFile } }

    fun use(id: String, project: File): String? {
        val dir = folder(id)?.takeIf { File(it, FILE).isFile } ?: return null
        File(dir, "files").takeIf { it.isDirectory }?.copyRecursively(project, overwrite = true)
        return Json.parseToJsonElement(File(dir, FILE).readText()).jsonObject["reel"]!!.jsonPrimitive.content.replace(ROOT, project.path.trimEnd('/') + "/")
    }

    fun delete(id: String) { folder(id)?.deleteRecursively() }

    private companion object { const val FILE = "template.json"; const val ROOT = "@project@/"; val ID = Regex("[0-9a-f]{8}") }
}
