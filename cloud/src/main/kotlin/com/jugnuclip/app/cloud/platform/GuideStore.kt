package com.jugnuclip.app.cloud.platform

import java.io.File

/**
 * App guide me maalik ke apne video / photo: `<CLOUD_DATA>/guide-media/<option>.<ext>`. Har option ka ek video aur ek photo; naya daalo to purana hat jata hai.
 * Guide ki likhai aur app ki screens jar me hain (`resources/guide`), kabhi khule `web` folder me nahi: bina login koi nahi dekh sakta.
 */
class GuideStore(private val dir: File) {
    enum class Kind(val types: Map<String, String>) {
        VIDEO(mapOf("mp4" to "video/mp4", "webm" to "video/webm", "mov" to "video/quicktime")), PHOTO(mapOf("jpg" to "image/jpeg", "png" to "image/png", "webp" to "image/webp"));
        companion object { fun of(name: String) = entries.firstOrNull { it.name.equals(name, true) } }
    }
    data class Item(val id: String, val kind: Kind, val file: File, val type: String)

    fun list(): List<Item> = dir.listFiles().orEmpty().filter { it.isFile }.mapNotNull { f -> Kind.entries.firstOrNull { f.extension in it.types }?.let { Item(f.nameWithoutExtension, it, f, it.types.getValue(f.extension)) } }.sortedBy { it.file.name }
    fun find(id: String, kind: Kind): Item? = if (!ID.matches(id)) null else list().firstOrNull { it.id == id && it.kind == kind }

    /** Kism file ke pehle bytes se, naam ya browser ke kahe se nahi. Galat ho to null. */
    @Synchronized fun put(id: String, kind: Kind, bytes: ByteArray): Item? {
        val ext = sniff(bytes)?.takeIf { it in kind.types && ID.matches(id) } ?: return null
        dir.mkdirs(); val part = File(dir, ".$id.part").apply { writeBytes(bytes) }
        find(id, kind)?.file?.delete(); val out = File(dir, "$id.$ext")
        if (!part.renameTo(out)) { part.copyTo(out, overwrite = true); part.delete() }
        return find(id, kind)
    }
    @Synchronized fun delete(id: String, kind: Kind) = find(id, kind)?.file?.delete() == true

    companion object {
        /** Cloud Run ek request me 32 MB tak hi leta hai. */
        const val MAX = 30_000_000
        private val ID = Regex("[a-z0-9][a-z0-9-]{0,40}"); private val SHOT = Regex("[a-z0-9-]{1,40}")
        internal fun sniff(b: ByteArray): String? {
            fun at(i: Int, s: String) = b.size > i + s.length && s.indices.all { b[i + it] == s[it].code.toByte() }
            return when {
                at(4, "ftyp") -> if (at(8, "qt")) "mov" else "mp4"
                b.size > 4 && b[0] == 0x1A.toByte() && b[1] == 0x45.toByte() && b[2] == 0xDF.toByte() && b[3] == 0xA3.toByte() -> "webm"
                b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() -> "jpg"; at(1, "PNG") -> "png"; at(0, "RIFF") && at(8, "WEBP") -> "webp"; else -> null
            }
        }
        fun text(): String? = GuideStore::class.java.getResource("/guide/guide.json")?.readText()
        /** Owner ka "Scripts" page (`scripts/scripts_page.py` banata hai). */
        fun scripts(): String? = GuideStore::class.java.getResource("/guide/scripts.json")?.readText()
        fun shot(name: String): ByteArray? = if (!SHOT.matches(name)) null else GuideStore::class.java.getResourceAsStream("/guide/shots/$name.webp")?.use { it.readBytes() }
    }
}
