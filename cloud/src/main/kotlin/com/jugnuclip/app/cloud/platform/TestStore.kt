package com.jugnuclip.app.cloud.platform

import kotlinx.serialization.json.*
import java.io.File
import java.util.UUID

/**
 * Editor ke test ka nateeja (owner -> Test docs): `<CLOUD_DATA>/editor-tests/<test>.json` me sthiti aur likhi baat, `<test>.<ank>.<jpg|png|webp>` me tasveerein.
 * Kisi test se alag bug / sujhaav: `my-<ank>.json`, tasveerein usi tarah.
 * Test ki suchi jar me hai (`resources/guide/tests.json`, `scripts/editor_tests.py` banata hai).
 */
class TestStore(private val dir: File) {
    data class Result(val id: String, val status: String, val note: String, val device: String, val at: Long, val pics: List<String>)

    private fun pics(id: String) = dir.listFiles().orEmpty().filter { NAME.matches(it.name) && it.name.substringBefore('.') == id }.sortedBy { it.lastModified() }
    private fun read(id: String): Result {
        val o = runCatching { Json.parseToJsonElement(File(dir, "$id.json").readText()).jsonObject }.getOrNull()
        fun s(k: String) = o?.get(k)?.jsonPrimitive?.contentOrNull.orEmpty()
        return Result(id, s("status"), s("note"), s("device"), o?.get("at")?.jsonPrimitive?.longOrNull ?: 0L, pics(id).map { it.name })
    }

    /** Bug ya sujhaav, jo kisi test se juda nahi. `group` = editor ka hissa ya khali. */
    data class Report(val id: String, val kind: String, val name: String, val group: String, val status: String, val note: String, val device: String, val at: Long, val made: Long, val pics: List<String>)

    private fun write(id: String, o: JsonObject) {
        dir.mkdirs(); val part = File(dir, ".$id.part"); part.writeText(o.toString())
        java.nio.file.Files.move(part.toPath(), File(dir, "$id.json").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
    private fun report(id: String): Report? {
        val o = if (!MINE.matches(id)) null else runCatching { Json.parseToJsonElement(File(dir, "$id.json").readText()).jsonObject }.getOrNull()
        fun s(k: String) = o!![k]?.jsonPrimitive?.contentOrNull.orEmpty()
        return o?.let { Report(id, s("kind"), s("name"), s("group"), s("status"), s("note"), s("device"), s("at").toLongOrNull() ?: 0L, s("made").toLongOrNull() ?: 0L, pics(id).map { p -> p.name }) }
    }
    @Synchronized fun reports(): List<Report> = dir.listFiles().orEmpty().filter { it.name.endsWith(".json") }.mapNotNull { report(it.name.removeSuffix(".json")) }.sortedByDescending { it.made }

    /** `id` null = naya. Khali naam, galat kism / haal ya anjaan id ho to null. */
    @Synchronized fun saveReport(id: String?, kind: String, name: String, group: String, status: String, note: String, device: String): Report? {
        val old = id?.let { report(it) ?: return null }
        if (kind !in KINDS || name.isBlank() || status !in REPORT_STATUSES || (group.isNotEmpty() && group !in groups) || (old == null && reports().size >= MAX_REPORTS)) return null
        val at = System.currentTimeMillis(); val key = old?.id ?: ("my-" + UUID.randomUUID().toString().take(8))
        write(key, buildJsonObject { put("kind", kind); put("name", name.trim().take(160)); put("group", group); put("status", status); put("note", note.take(4000)); put("device", device.take(120)); put("at", at); put("made", old?.made ?: at) })
        return report(key)
    }
    @Synchronized fun deleteReport(id: String): Boolean { report(id) ?: return false; pics(id).forEach { it.delete() }; return File(dir, "$id.json").delete() }
    private fun known(id: String) = id in ids || report(id) != null

    @Synchronized fun list(): List<Result> = dir.listFiles().orEmpty().map { it.name.substringBefore('.') }.filter { it in ids }.distinct().map(::read)

    /** Galat test ya sthiti ho to null. */
    @Synchronized fun save(id: String, status: String, note: String, device: String): Result? {
        if (id !in ids || status !in STATUSES) return null
        // sirf baat badli to nateeje ka samay wahi: user ke baad ke nateeje se tulna isi se hoti hai
        val old = read(id); val at = if (old.status == status && old.at > 0) old.at else System.currentTimeMillis()
        write(id, buildJsonObject { put("status", status); put("note", note.take(4000)); put("device", device.take(120)); put("at", at) })
        return read(id)
    }

    // ---- App se jaanchne wale: har khate ke nateeje alag, `users/<khata>.json` me { test: { status, device, at } } ----
    data class Mark(val user: String, val id: String, val status: String, val device: String, val at: Long)
    private val people = File(dir, "users")
    private fun book(user: String): JsonObject = if (!USER.matches(user)) JsonObject(emptyMap()) else runCatching { Json.parseToJsonElement(File(people, "$user.json").readText()).jsonObject }.getOrDefault(JsonObject(emptyMap()))
    @Synchronized fun marks(): List<Mark> = people.listFiles().orEmpty().filter { it.extension == "json" }.flatMap { marksOf(it.nameWithoutExtension) }
    @Synchronized fun marksOf(user: String): List<Mark> = book(user).filterKeys { it in ids }.map { (id, v) -> val o = v.jsonObject; Mark(user, id, o["status"]!!.jsonPrimitive.content, o["device"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["at"]?.jsonPrimitive?.longOrNull ?: 0L) }

    /** `at` = phone par kab diya; isi khate ka naya nateeja pehle se ho to wahi rahe. */
    @Synchronized fun mark(user: String, id: String, status: String, device: String, at: Long): Boolean {
        if (!USER.matches(user) || id !in ids || status !in setOf("ok", "bad", "change")) return false
        val b = book(user); if ((b[id]?.jsonObject?.get("at")?.jsonPrimitive?.longOrNull ?: 0L) > at) return true
        people.mkdirs(); val part = File(people, ".$user.part"); part.writeText(JsonObject(b + (id to buildJsonObject { put("status", status); put("device", device.take(120)); put("at", at) })).toString())
        java.nio.file.Files.move(part.toPath(), File(people, "$user.json").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); return true
    }
    /** App me is khate ko dikhne wala haal: uska apna; maalik ne uske baad "dobara jaanchein" kaha ho to wo. */
    fun seenBy(user: String): Map<String, String> { val own = marksOf(user).associateBy { it.id }
        return own.mapValues { it.value.status } + list().filter { it.status == "retest" && it.at > (own[it.id]?.at ?: 0L) }.associate { it.id to "retest" } }
    @Synchronized fun deleteOwner(user: String) { if (USER.matches(user)) File(people, "$user.json").delete() }

    fun full(id: String) = pics(id).size >= MAX_PICS
    /** Kism file ke pehle bytes se; tasveer na ho to null. */
    @Synchronized fun addPic(id: String, bytes: ByteArray): String? {
        val ext = GuideStore.sniff(bytes)?.takeIf { it in GuideStore.Kind.PHOTO.types } ?: return null
        if (!known(id) || full(id)) return null
        dir.mkdirs(); return "$id.${UUID.randomUUID().toString().take(8)}.$ext".also { File(dir, it).writeBytes(bytes) }
    }
    fun pic(name: String): Pair<File, String>? = if (!NAME.matches(name)) null else File(dir, name).takeIf { it.isFile }?.let { it to GuideStore.Kind.PHOTO.types.getValue(it.extension) }
    @Synchronized fun deletePic(name: String) = pic(name)?.first?.delete() == true

    companion object {
        /** ok = theek, bad = gadbad, change = UI badlaav, retest = theek kiya, dobara parkho, "" = baaki. */
        val STATUSES = setOf("", "ok", "bad", "change", "retest")
        /** Bug / sujhaav: open = naya, doing = chal raha, retest = dobara jaanchen, ok = ho gaya, no = nahi karna. */
        val REPORT_STATUSES = setOf("open", "doing", "retest", "ok", "no")
        val KINDS = setOf("bug", "idea")
        const val MAX_PICS = 12
        const val MAX_REPORTS = 1000
        private val USER = Regex("[A-Za-z0-9_-]{1,64}")
        private val MINE = Regex("my-[0-9a-f]{8}")
        private val NAME = Regex("[a-z0-9][a-z0-9-]{0,40}\\.[0-9a-f]{8}\\.(jpg|png|webp)")
        fun text(): String? = TestStore::class.java.getResource("/guide/tests.json")?.readText()
        private val groups: Set<String> by lazy { text()?.let { t -> Json.parseToJsonElement(t).jsonObject["groups"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }.toSet() }.orEmpty() }
        private val ids: Set<String> by lazy { text()?.let { t -> Json.parseToJsonElement(t).jsonObject["groups"]!!.jsonArray.flatMap { it.jsonObject["cases"]!!.jsonArray }.map { it.jsonObject["id"]!!.jsonPrimitive.content }.toSet() }.orEmpty() }
    }
}
