package com.jugnuclip.app.cloud.platform

import kotlinx.serialization.json.*
import java.io.File
import java.util.Base64

/**
 * Debug build ke editor REC-log (+ mic ki aawaz) jo developer ke phone se aati hain, admin web-app par dekhne ke liye.
 * File-based (`<CLOUD_DATA>/editor-logs/<id>.txt|.m4a|.json`): users ka koi data nahi, sirf developer ki test logs.
 */
class EditorLogStore(private val dir: File, private val keep: Int = 300) {
    data class Meta(
        val id: String, val createdAt: Long, val owner: String, val installId: String, val appVersion: String, val device: String,
        val hasAudio: Boolean, val status: String, val note: String, val edits: Int, val problems: Int, val seconds: Int, val title: String,
    )

    companion object {
        val STATUSES = setOf("open", "fixing", "fixed", "wontfix")
        const val MAX_TEXT = 1_500_000
        const val MAX_AUDIO = 8_000_000
        private val ID = Regex("[a-z0-9]{6,24}")
    }

    init { dir.mkdirs() }

    private fun f(id: String, ext: String): File? = if (ID.matches(id)) File(dir, "$id.$ext") else null

    @Synchronized
    fun add(owner: String, installId: String, appVersion: String, text: String, audio: ByteArray?, /** Record kab hua (bina internet wala baad me aata hai). */ at: Long = System.currentTimeMillis()): Meta {
        val id = java.lang.Long.toString(System.currentTimeMillis(), 36) + java.lang.Long.toString((Math.random() * 46656).toLong(), 36).padStart(3, '0')
        val device = text.lineSequence().firstOrNull { it.startsWith("Device:") }?.removePrefix("Device:")?.trim().orEmpty()
        val edits = Regex("""edits: (\d+)""").find(text)?.groupValues?.get(1)?.toInt() ?: 0
        val problems = Regex("""Problems found automatically[^:\n]*: (\d+)""").find(text)?.groupValues?.get(1)?.toInt() ?: 0
        val seconds = Regex("""(?m)^\+([\d.]+)s\s+REC\s+recording stopped""").find(text)?.groupValues?.get(1)?.toDoubleOrNull()?.toInt() ?: 0
        val m = Meta(id, at, owner, installId.take(64), appVersion.take(32), device.take(120), audio != null && audio.isNotEmpty(), "open", "", edits, problems, seconds,
            "$edits edit(s), $problems problem(s), ${seconds}s")
        f(id, "txt")!!.writeText(text)
        if (m.hasAudio) f(id, "m4a")!!.writeBytes(audio!!)
        save(m)
        prune()
        return m
    }

    private fun save(m: Meta) {
        f(m.id, "json")!!.writeText(buildJsonObject {
            put("id", m.id); put("createdAt", m.createdAt); put("owner", m.owner); put("installId", m.installId); put("appVersion", m.appVersion); put("device", m.device)
            put("hasAudio", m.hasAudio); put("status", m.status); put("note", m.note); put("edits", m.edits); put("problems", m.problems); put("seconds", m.seconds); put("title", m.title)
        }.toString())
    }

    private fun read(file: File): Meta? = runCatching {
        val o = Json.parseToJsonElement(file.readText()).jsonObject
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        fun n(k: String) = o[k]?.jsonPrimitive?.longOrNull ?: 0L
        Meta(s("id"), n("createdAt"), s("owner"), s("installId"), s("appVersion"), s("device"), o["hasAudio"]?.jsonPrimitive?.booleanOrNull ?: false,
            s("status").ifEmpty { "open" }, s("note"), n("edits").toInt(), n("problems").toInt(), n("seconds").toInt(), s("title"))
    }.getOrNull()

    @Synchronized fun list(): List<Meta> = (dir.listFiles { x -> x.name.endsWith(".json") } ?: emptyArray()).mapNotNull(::read).sortedByDescending { it.createdAt }
    @Synchronized fun meta(id: String): Meta? = f(id, "json")?.takeIf { it.isFile }?.let(::read)
    fun text(id: String): String? = f(id, "txt")?.takeIf { it.isFile }?.readText()
    fun audio(id: String): File? = f(id, "m4a")?.takeIf { it.isFile }

    @Synchronized
    fun update(id: String, status: String, note: String): Boolean {
        val m = meta(id) ?: return false
        if (status !in STATUSES) return false
        save(m.copy(status = status, note = note.take(2000)))
        return true
    }

    @Synchronized
    fun delete(id: String): Boolean {
        val j = f(id, "json")?.takeIf { it.isFile } ?: return false
        listOf("txt", "m4a", "json").forEach { f(id, it)?.delete() }
        return !j.exists()
    }

    private fun prune() { list().drop(keep).forEach { delete(it.id) } }

    fun decodeAudio(b64: String?): ByteArray? = b64?.takeIf { it.isNotBlank() }?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
}
