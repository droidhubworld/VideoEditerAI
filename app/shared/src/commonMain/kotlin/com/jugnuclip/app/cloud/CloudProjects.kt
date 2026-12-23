package com.jugnuclip.app.cloud

import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.hash.Sha256
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.*
import kotlin.coroutines.coroutineContext

class CloudProject(val id: String, val name: String, val size: Long, val updatedAt: Long, val rev: Long)
class CloudSpace(val used: Long, val quota: Long, val items: List<CloudProject>)

/** Ek file: `rel` = project folder ke andar kahan rahegi. */
internal class CloudFile(val rel: String, val path: String, val size: Long)

/**
 * Project (reel.json + usme lagi har file) cloud par aur wapas. Files 4 MB ke tukdon me, apne sha256 ke naam se:
 * jo tukda cloud par pehle se hai wo dobara nahi jaata, isliye doosri baar sirf badla hua hissa bhejta hai aur toota upload wahin se chalta hai.
 */
class CloudProjects(private val engine: Engine) {
    private suspend fun call(method: String, path: String, body: ByteArray? = null) = engine.cloudProjects(method, path, body)
    private suspend fun json(method: String, path: String, body: JsonElement? = null) = Json.parseToJsonElement(call(method, path, body?.toString()?.encodeToByteArray()).decodeToString()).jsonObject

    suspend fun space(): CloudSpace = json("GET", "").let { o ->
        CloudSpace(o.long("used"), o.long("quota"), o["items"]!!.jsonArray.map { it.jsonObject }.map { CloudProject(it.text("id"), it.text("name"), it.long("size"), it.long("updatedAt"), it.long("rev")) })
    }

    suspend fun delete(id: String) { call("DELETE", "/$id") }

    /**
     * `seen` = is device ko yaad (cloud id, rev); null = nayi copy. `force` = doosre device ka badlav bhi badal do.
     * Lautata: nayi (id, rev). EngineException.code: login, cloudFull, changed, offline ...
     */
    suspend fun save(name: String, folder: String, seen: Pair<String, Long>?, force: Boolean = false, onProgress: (Int) -> Unit): Pair<String, Long> = withContext(Dispatchers.Default) {
        val pack = CloudPack.collect(folder)
        val total = pack.files.sumOf { it.size }.coerceAtLeast(1)
        var done = 0L
        fun tick(bytes: Long, from: Int, span: Int) { done += bytes; onProgress((from + done * span / total).toInt().coerceIn(0, 99)) }
        // 1. har file ke tukdon ki pehchaan
        val parts = pack.files.map { f -> mutableListOf<Pair<String, Long>>().also { list -> chunks(f) { b, n -> list += Sha256.hex(b, n) to n.toLong(); tick(n.toLong(), 0, 15) } } }
        // 2. jo cloud par nahi hain wahi bhejo
        val need = json("POST", "/missing", buildJsonObject { putJsonObject("parts") { parts.flatten().forEach { (sha, size) -> put(sha, size) } } })["missing"]!!.jsonArray.map { it.jsonPrimitive.content }.toMutableSet()
        done = 0
        pack.files.forEachIndexed { i, f ->
            if (parts[i].none { it.first in need }) { tick(f.size, 15, 84); return@forEachIndexed }
            var k = 0
            chunks(f) { b, n ->
                val sha = parts[i].getOrNull(k++)?.first ?: throw EngineException("file", "fileChanged")
                if (need.remove(sha)) {
                    val part = if (n == b.size) b else b.copyOf(n)
                    if (Sha256.hex(part) != sha) throw EngineException("file", "fileChanged")   // bhejte waqt file badal gayi
                    call("PUT", "/parts/$sha", part)
                }
                tick(n.toLong(), 15, 84)
            }
        }
        // 3. project
        val doc = buildJsonObject {
            put("name", name); put("reel", pack.reel)
            putJsonObject("docs") { pack.docs.forEach { (rel, o) -> put(rel, o) } }
            putJsonArray("files") { pack.files.forEachIndexed { i, f -> addJsonObject { put("rel", f.rel); put("size", f.size); putJsonArray("parts") { parts[i].forEach { (sha, size) -> addJsonObject { put("sha", sha); put("size", size) } } } } } }
            if (!force) seen?.let { put("base", it.second) }
        }
        val made = try { if (seen == null) json("POST", "", doc) else json("PUT", "/${seen.first}", doc) }
        catch (e: EngineException) { if (e.code == "notFound" && seen != null) json("POST", "", doc) else throw e }   // cloud se hata diya tha: nayi copy
        made.text("id") to made.long("rev")
    }

    /** Cloud wala project `folder` (naya, khali) me utaro. Lautata: (id, rev). Galti par jo files bani thi hat jaati hain. */
    suspend fun open(id: String, folder: String, onProgress: (Int) -> Unit): Pair<String, Long> = withContext(Dispatchers.Default) {
        val doc = json("GET", "/$id")
        val files = doc["files"]?.jsonArray.orEmpty().map { it.jsonObject }
        val total = files.sumOf { it.long("size") }.coerceAtLeast(1)
        var done = 0L
        val made = mutableListOf<Path>()
        try {
            for (f in files) {
                val dest = Path("$folder/${CloudPack.safe(f.text("rel"))}")
                dest.parent?.let { SystemFileSystem.createDirectories(it) }
                if (SystemFileSystem.exists(dest)) throw EngineException("file", "exists")
                made += dest
                SystemFileSystem.sink(dest).buffered().use { out ->
                    for (p in f["parts"]!!.jsonArray) {
                        coroutineContext.ensureActive()
                        val sha = p.jsonObject.text("sha"); val bytes = call("GET", "/parts/$sha")
                        if (Sha256.hex(bytes) != sha) throw EngineException("part", "server")
                        out.write(bytes); done += bytes.size; onProgress((done * 99 / total).toInt())
                    }
                }
            }
            for ((rel, o) in doc["docs"]?.jsonObject.orEmpty()) Path("$folder/${CloudPack.safe(rel)}").let { p -> p.parent?.let { SystemFileSystem.createDirectories(it) }; made += p; write(p, CloudPack.placed(o, folder)) }
            engine.writeText("$folder/reel.json", CloudPack.placed(doc["reel"]!!, folder).toString())
        } catch (e: Throwable) { made.forEach { runCatching { SystemFileSystem.delete(it, mustExist = false) } }; throw e }
        id to doc.long("rev")
    }

    private fun write(p: Path, o: JsonElement) = SystemFileSystem.sink(p).buffered().use { it.writeString(o.toString()) }

    private suspend fun chunks(f: CloudFile, each: suspend (ByteArray, Int) -> Unit) {
        val b = ByteArray(PART)
        SystemFileSystem.source(Path(f.path)).buffered().use { s: Source ->
            while (true) {
                coroutineContext.ensureActive()
                var n = 0
                while (n < b.size) { val k = s.readAtMostTo(b, n, b.size); if (k < 0) break; n += k }
                if (n > 0) each(b, n)
                if (n < b.size) break
            }
        }
    }

    private companion object { const val PART = 4 * 1024 * 1024 }
}

/** Reel ke andar likhe file ke path: bhejte waqt "@project/input/raw/a.mp4", kholte waqt naye folder ka poora path. */
internal class CloudPack(val reel: JsonObject, val docs: Map<String, JsonObject>, val files: List<CloudFile>) {
    companion object {
        private const val HERE = "@project/"
        /** `follow` me file ka naam pehchaan hai, path nahi. */
        private val PLAIN = setOf("follow", "text", "topic", "search", "bg_hint", "name")
        /** Kisi bhi system (Windows bhi) par file ke naam me na chalne wale. */
        private const val BAD = "\\:*?\"<>|"
        private val SPLIT = Regex("[|\\n]")

        fun collect(folder: String): CloudPack {
            val files = linkedMapOf<String, CloudFile>(); val docs = linkedMapOf<String, JsonObject>(); val names = mutableSetOf<String>()
            fun file(path: String): String? {
                files[path]?.let { return it.rel }
                val info = runCatching { SystemFileSystem.metadataOrNull(Path(path)) }.getOrNull()?.takeIf { it.isRegularFile } ?: return null
                val last = path.substringAfterLast('/').substringAfterLast('\\')
                val name = last.map { if (it in BAD || it.code < 32) '_' else it }.joinToString("")
                val box = path.replace('\\', '/').split('/').takeLast(3)
                // compound clip apne chhote project ke saath hi khulta hai
                val inside = box.size == 3 && box[0] == "compound"
                val rel = if (inside) box.joinToString("/") else generateSequence(1) { it + 1 }.map { if (it == 1) "input/raw/$name" else "input/raw/$it/$name" }.first { it.lowercase() !in names }
                names += rel.lowercase(); files[path] = CloudFile(rel, path, info.size)
                if (inside) { val doc = path.dropLast(last.length) + "reel.json"; docs.getOrPut(rel.substringBeforeLast('/') + "/reel.json") { JsonObject(emptyMap()) }.let { if (it.isEmpty()) read(doc)?.let { o -> docs[rel.substringBeforeLast('/') + "/reel.json"] = walk(o, raw(o), ::file) } } }
                return rel
            }
            val reel = read("$folder/reel.json") ?: throw EngineException("reel", "empty")
            val sent = walk(reel, raw(reel), ::file)
            return CloudPack(sent, docs.filterValues { it.isNotEmpty() }, files.values.toList())
        }

        private fun raw(o: JsonObject) = (o["raw"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        private fun read(path: String): JsonObject? = runCatching { Json.parseToJsonElement(SystemFileSystem.source(Path(path)).buffered().use { it.readString() }).jsonObject }.getOrNull()

        private fun walk(o: JsonObject, raw: String, file: (String) -> String?): JsonObject {
            fun word(w: String): String {
                val head = if (w.startsWith("off:img:")) "off:img:" else if (w.startsWith("img:")) "img:" else ""
                val v = w.removePrefix(head)
                if ('.' !in v || v.length > 1000 || v.startsWith("http")) return w
                val full = if (v.startsWith("/") || v.getOrNull(1) == ':') v else if (raw.isNotEmpty()) raw.trimEnd('/') + "/" + v else return w
                return file(full)?.let { head + HERE + it } ?: w
            }
            fun text(v: String): String = SPLIT.findAll(v).map { it.value }.toList().let { marks -> SPLIT.split(v).map(::word).reduceIndexed { i, a, b -> a + marks[i - 1] + b } }
            fun any(e: JsonElement, key: String): JsonElement = when (e) {
                is JsonObject -> JsonObject(e.entries.associate { (k, v) -> text(k) to any(v, k) })
                is JsonArray -> JsonArray(e.map { any(it, key) })
                is JsonPrimitive -> if (e.isString && key !in PLAIN) JsonPrimitive(text(e.content)) else e
            }
            return JsonObject((any(o, "") as JsonObject) + ("raw" to JsonPrimitive(HERE + "input/raw")))
        }

        /** Cloud se aaye JSON me "@project/..." ki jagah is device ka folder. */
        fun placed(e: JsonElement, folder: String): JsonElement = when (e) {
            is JsonObject -> JsonObject(e.entries.associate { (k, v) -> here(k, folder) to placed(v, folder) })
            is JsonArray -> JsonArray(e.map { placed(it, folder) })
            is JsonPrimitive -> if (e.isString) JsonPrimitive(here(e.content, folder)) else e
        }
        private val MARK = Regex("(^|[|\\n]|img:)@project/")
        private fun here(v: String, folder: String) = if (HERE !in v) v else MARK.replace(v) { it.groupValues[1] + folder.trimEnd('/') + "/" }

        /** Cloud se aaya naam sirf project folder ke andar ja sakta hai. */
        fun safe(rel: String): String {
            val p = rel.split('/')
            val ok = (p.size in 3..4 && p[0] == "input" && p[1] == "raw" || p.size == 3 && p[0] == "compound") && p.all { it.isNotBlank() && it != "." && it != ".." && it.none { c -> c in BAD || c.code < 32 } }
            return if (ok) rel else throw EngineException("name", "server")
        }
    }
}

private fun JsonObject.text(k: String) = this[k]?.jsonPrimitive?.contentOrNull ?: throw EngineException(k, "server")
private fun JsonObject.long(k: String) = this[k]?.jsonPrimitive?.longOrNull ?: 0L
